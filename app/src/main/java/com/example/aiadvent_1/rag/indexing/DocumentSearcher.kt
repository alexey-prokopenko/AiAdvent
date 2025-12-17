package com.example.aiadvent_1.rag.indexing

import android.content.Context
import android.util.Log
import com.example.aiadvent_1.rag.embeddings.OllamaEmbeddingClient
import com.example.aiadvent_1.llm.OllamaService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

class DocumentSearcher(
    private val context: Context,
    ollamaService: OllamaService? = null
) {
    
    private val ollamaClient = OllamaEmbeddingClient(ollamaService ?: OllamaService())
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
        topK: Int = 5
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
            Log.e("DocumentSearcher", "Ошибка при поиске", e)
            emptyList()
        }
    }
    
    suspend fun searchSimilarDocuments(
        query: String,
        topK: Int = 5
    ): List<DocumentSearchResult> = withContext(Dispatchers.IO) {
        val chunkResults = searchSimilarChunks(query, topK * 3)
        val documentMap = mutableMapOf<String, MutableList<SearchResult>>()
        
        chunkResults.forEach { result ->
            documentMap.getOrPut(result.documentId) { mutableListOf() }.add(result)
        }
        
        val documentResults = documentMap.mapNotNull { (docId, chunks) ->
            val document = dao.getDocumentById(docId)
            if (document != null) {
                val maxSimilarity = chunks.maxOfOrNull { it.similarity } ?: 0f
                DocumentSearchResult(
                    document,
                    chunks.sortedByDescending { it.similarity }.take(3),
                    maxSimilarity
                )
            } else {
                null
            }
        }
        
        documentResults.sortedByDescending { it.maxSimilarity }.take(topK)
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
