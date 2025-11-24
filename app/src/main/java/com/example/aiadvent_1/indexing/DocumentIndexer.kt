package com.example.aiadvent_1.indexing

import android.content.Context
import android.util.Log
import com.example.aiadvent_1.embeddings.OllamaClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.UUID

class DocumentIndexer(
    private val context: Context,
    private val ollamaClient: OllamaClient = OllamaClient(),
    private val chunkSize: Int = 1000,
    private val chunkOverlap: Int = 200
) {
    
    private val database = DocumentDatabase.getDatabase(context)
    private val dao = database.documentDao()
    
    suspend fun indexDocument(
        title: String,
        content: String,
        source: String,
        metadata: Map<String, String>? = null
    ): String = withContext(Dispatchers.IO) {
        val documentId = UUID.randomUUID().toString()
        
        try {
            Log.d(TAG, "Начинаю индексацию документа: $title")
            
            val metadataJson = metadata?.let { JSONObject(it).toString() }
            val document = DocumentEntity(documentId, title, source, content, metadata = metadataJson)
            dao.insertDocument(document)
            
            val chunks = TextChunker.chunkText(content, chunkSize, chunkOverlap)
            Log.d(TAG, "Документ разбит на ${chunks.size} чанков")
            
            val chunkEntities = mutableListOf<DocumentChunkEntity>()
            var charOffset = 0
            
            chunks.forEachIndexed { index, chunkText ->
                try {
                    Log.d(TAG, "Генерирую эмбеддинг для чанка ${index + 1}/${chunks.size}")
                    val embedding = ollamaClient.embed(chunkText)
                    
                    Log.d(TAG, "📊 Эмбеддинг чанка ${index + 1}: размер=${embedding.size}, первые 10=${embedding.take(10).joinToString(", ") { String.format("%.6f", it) }}, min=${embedding.minOrNull()?.let { String.format("%.6f", it) }}, max=${embedding.maxOrNull()?.let { String.format("%.6f", it) }}")
                    
                    val chunkId = "${documentId}_chunk_$index"
                    val startChar = content.indexOf(chunkText, charOffset).takeIf { it >= 0 } ?: charOffset
                    val endChar = startChar + chunkText.length
                    
                    val chunkEntity = DocumentChunkEntity(
                        id = chunkId,
                        documentId = documentId,
                        chunkIndex = index,
                        text = chunkText,
                        embedding = embedding,
                        startChar = startChar,
                        endChar = endChar
                    )
                    
                    chunkEntities.add(chunkEntity)
                    charOffset = endChar
                    
                } catch (e: Exception) {
                    Log.e(TAG, "Ошибка при генерации эмбеддинга для чанка $index", e)
                }
            }
            
            if (chunkEntities.isNotEmpty()) {
                dao.insertChunks(chunkEntities)
                Log.d(TAG, "Сохранено ${chunkEntities.size} чанков в базу данных")
            }
            
            Log.d(TAG, "Индексация документа завершена: $documentId")
            documentId
            
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка при индексации документа", e)
            throw e
        }
    }
    
    suspend fun indexFile(file: File): String = withContext(Dispatchers.IO) {
        val content = file.readText(Charsets.UTF_8)
        indexDocument(
            title = file.nameWithoutExtension,
            content = content,
            source = file.absolutePath
        )
    }
    
    suspend fun indexDirectory(directory: File): List<String> = withContext(Dispatchers.IO) {
        val supportedExtensions = listOf("txt", "md", "kt", "java", "xml")
        val documentIds = mutableListOf<String>()
        
        directory.walkTopDown().forEach { file ->
            if (file.isFile && file.extension.lowercase() in supportedExtensions) {
                try {
                    val docId = indexFile(file)
                    documentIds.add(docId)
                } catch (e: Exception) {
                    Log.e(TAG, "Ошибка при индексации файла ${file.absolutePath}", e)
                }
            }
        }
        
        documentIds
    }
    
    suspend fun getIndexStats(): IndexStats {
        val documentCount = dao.getDocumentCount()
        val chunkCount = dao.getChunkCount()
        return IndexStats(documentCount, chunkCount)
    }
    
    suspend fun deleteDocument(documentId: String) {
        dao.deleteDocumentWithChunks(documentId)
    }
    
    companion object {
        private const val TAG = "DocumentIndexer"
    }
}

data class IndexStats(
    val documentCount: Int,
    val chunkCount: Int
)

