package com.example.aiadvent_1.indexing

import android.content.Context
import android.util.Log
import com.example.aiadvent_1.embeddings.OllamaClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

class DocumentSearcher(
    private val context: Context,
    private val ollamaClient: OllamaClient = OllamaClient()
) {
    
    companion object {
        private const val TAG = "DocumentSearcher"
        private const val DEFAULT_TOP_K = 5
        private const val EXTENDED_SEARCH_MULTIPLIER = 3
    }
    
    private val database = DocumentDatabase.getDatabase(context)
    private val dao = database.documentDao()
    
    private fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        require(a.size == b.size) { "Векторы должны иметь одинаковую размерность" }
        
        var dotProduct = 0f
        var normA = 0f
        var normB = 0f
        
        for (i in a.indices) {
            dotProduct += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        
        val denominator = sqrt(normA) * sqrt(normB)
        return if (denominator == 0f) 0f else dotProduct / denominator
    }
    
    suspend fun searchSimilarChunks(
        query: String,
        topK: Int = DEFAULT_TOP_K
    ): List<SearchResult> = withContext(Dispatchers.IO) {
        try {
            val queryEmbedding = ollamaClient.embed(query)
            val allChunks = dao.getAllChunks()
            
            val results = allChunks.map { chunk ->
                val similarity = cosineSimilarity(queryEmbedding, chunk.embedding)
                SearchResult(chunk, similarity, chunk.documentId)
            }
            
            results.sortedByDescending { it.similarity }.take(topK)
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка при поиске", e)
            emptyList()
        }
    }
    
    suspend fun searchSimilarDocuments(
        query: String,
        topK: Int = DEFAULT_TOP_K
    ): List<DocumentSearchResult> = withContext(Dispatchers.IO) {
        val chunkResults = searchSimilarChunks(query, topK * EXTENDED_SEARCH_MULTIPLIER)
        val documentMap = chunkResults.groupBy { it.documentId }
        
        documentMap.mapNotNull { (docId, chunks) ->
            val document = dao.getDocumentById(docId) ?: return@mapNotNull null
            val maxSimilarity = chunks.maxOfOrNull { it.similarity } ?: 0f
            
            DocumentSearchResult(
                document = document,
                topChunks = chunks.sortedByDescending { it.similarity }.take(3),
                maxSimilarity = maxSimilarity
            )
        }
        .sortedByDescending { it.maxSimilarity }
        .take(topK)
    }
    
    /**
     * Поиск чанков с гарантией разнообразия документов
     * Старается найти чанки из разных документов, даже если они менее релевантны
     */
    suspend fun searchSimilarChunksWithDiversity(
        query: String,
        topK: Int = DEFAULT_TOP_K,
        minDocuments: Int = 2
    ): List<SearchResult> = withContext(Dispatchers.IO) {
        try {
            val queryEmbedding = ollamaClient.embed(query)
            val allChunks = dao.getAllChunks()
            
            // Вычисляем similarity для всех чанков
            val allResults = allChunks.map { chunk ->
                val similarity = cosineSimilarity(queryEmbedding, chunk.embedding)
                SearchResult(chunk, similarity, chunk.documentId)
            }.sortedByDescending { it.similarity }
            
            // Группируем по документам
            val resultsByDocument = allResults.groupBy { it.documentId }
            val documents = resultsByDocument.keys.toList()
            
            logDocumentDiversity(documents, resultsByDocument)
            
            // Если документов меньше, чем нужно, расширяем поиск
            if (documents.size < minDocuments) {
                val extendedResults = allResults.take(topK * EXTENDED_SEARCH_MULTIPLIER)
                val extendedByDocument = extendedResults.groupBy { it.documentId }
                
                if (extendedByDocument.keys.size >= minDocuments) {
                    Log.d(TAG, "✅ В расширенном поиске найдено ${extendedByDocument.keys.size} документов")
                    return@withContext diversifyResults(extendedResults, topK, minDocuments)
                } else {
                    Log.d(TAG, "⚠️ Найдено только ${extendedByDocument.keys.size} документов")
                    return@withContext allResults.take(topK)
                }
            }
            
            return@withContext diversifyResults(allResults, topK, minDocuments)
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка при поиске с разнообразием", e)
            emptyList()
        }
    }
    
    private suspend fun logDocumentDiversity(
        documents: List<String>,
        resultsByDocument: Map<String, List<SearchResult>>
    ) {
        val documentTitles = documents.mapNotNull { docId ->
            dao.getDocumentById(docId)?.title
        }
        Log.d(TAG, "📚 Найдено ${documents.size} уникальных документов: ${documentTitles.joinToString(", ")}")
    }
    
    /**
     * Диверсифицирует результаты, выбирая лучшие чанки из разных документов
     */
    private suspend fun diversifyResults(
        allResults: List<SearchResult>,
        topK: Int,
        minDocuments: Int
    ): List<SearchResult> {
        val resultsByDocument = allResults.groupBy { it.documentId }
        val documents = resultsByDocument.keys.toList()
        
        val diversified = mutableListOf<SearchResult>()
        val usedChunkIds = mutableSetOf<String>()
        
        // Сортируем документы по максимальной релевантности
        val documentsByMaxSimilarity = documents.sortedByDescending { docId ->
            resultsByDocument[docId]?.maxOfOrNull { it.similarity } ?: 0f
        }
        
        // Берем по одному лучшему чанку из каждого документа
        var remainingSlots = topK
        for (docId in documentsByMaxSimilarity) {
            if (remainingSlots <= 0) break
            
            val bestChunk = resultsByDocument[docId]
                ?.filter { it.chunk.id !in usedChunkIds }
                ?.maxByOrNull { it.similarity }
                ?: continue
            
            diversified.add(bestChunk)
            usedChunkIds.add(bestChunk.chunk.id)
            remainingSlots--
        }
        
        // Если остались слоты, добавляем следующие лучшие чанки
        if (remainingSlots > 0) {
            val remainingResults = allResults
                .filter { it.chunk.id !in usedChunkIds }
                .sortedByDescending { it.similarity }
                .take(remainingSlots)
            diversified.addAll(remainingResults)
        }
        
        val finalResults = diversified.sortedByDescending { it.similarity }
        logFinalResults(finalResults)
        
        return finalResults
    }
    
    private suspend fun logFinalResults(results: List<SearchResult>) {
        val finalDocs = results.map { it.documentId }.distinct()
        val finalDocTitles = finalDocs.mapNotNull { docId ->
            dao.getDocumentById(docId)?.title
        }
        Log.d(TAG, "✅ Финальные результаты: ${results.size} чанков из ${finalDocs.size} документов: ${finalDocTitles.joinToString(", ")}")
    }
}

data class SearchResult(
    val chunk: DocumentChunkEntity,
    val similarity: Float,
    val documentId: String
)

data class DocumentSearchResult(
    val document: DocumentEntity,
    val topChunks: List<SearchResult>,
    val maxSimilarity: Float
)
