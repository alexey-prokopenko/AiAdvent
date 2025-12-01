package com.example.aiadvent.mcp.rag

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class DocumentIndexer(
    private val ollamaClient: OllamaClient,
    private val vectorDb: VectorDb
) {
    companion object {
        private const val CHUNK_SIZE = 800
        private const val CHUNK_OVERLAP = 200
    }
    
    suspend fun indexFile(file: File, documentId: String) {
        withContext(Dispatchers.IO) {
            if (!file.exists() || !file.isFile) {
                throw IllegalArgumentException("Файл не существует: ${file.absolutePath}")
            }
            
            val content = file.readText(Charsets.UTF_8)
            val chunks = splitIntoChunks(content)
            
            chunks.forEachIndexed { index, chunk ->
                try {
                    val embedding = ollamaClient.embed(chunk)
                    val embeddingObj = Embedding(
                        text = chunk,
                        vector = embedding,
                        documentId = documentId,
                        chunkIndex = index
                    )
                    vectorDb.add(embeddingObj)
                } catch (e: Exception) {
                    System.err.println("Ошибка при индексации чанка $index файла $documentId: ${e.message}")
                }
            }
        }
    }
    
    suspend fun indexDirectory(directory: File, baseDocumentId: String = "") {
        withContext(Dispatchers.IO) {
            if (!directory.exists() || !directory.isDirectory) {
                throw IllegalArgumentException("Директория не существует: ${directory.absolutePath}")
            }
            
            val files = directory.listFiles { file ->
                file.isFile && (file.extension == "md" || file.extension == "txt")
            } ?: emptyArray()
            
            files.forEach { file ->
                val documentId = if (baseDocumentId.isNotEmpty()) {
                    "$baseDocumentId/${file.name}"
                } else {
                    file.name
                }
                
                try {
                    indexFile(file, documentId)
                    println("Индексирован файл: ${file.name}")
                } catch (e: Exception) {
                    System.err.println("Ошибка при индексации файла ${file.name}: ${e.message}")
                }
            }
        }
    }
    
    private fun splitIntoChunks(text: String): List<String> {
        if (text.length <= CHUNK_SIZE) {
            return listOf(text.trim())
        }
        
        val chunks = mutableListOf<String>()
        var start = 0
        val textLength = text.length
        
        while (start < textLength) {
            var end = (start + CHUNK_SIZE).coerceAtMost(textLength)
            
            // Попытка разбить по параграфам или предложениям
            if (end < textLength && end > start) {
                // Ищем последний перенос строки в диапазоне [start, end)
                // lastIndexOf ищет с указанного индекса назад
                val searchStart = (end - 1).coerceAtLeast(start)
                var lastNewline = -1
                for (i in searchStart downTo start) {
                    if (text[i] == '\n') {
                        lastNewline = i
                        break
                    }
                }
                
                if (lastNewline >= start) {
                    end = lastNewline + 1
                } else {
                    // Если нет переноса строки, ищем точку
                    var lastPeriod = -1
                    val periodSearchStart = (end - 1).coerceAtLeast(start + CHUNK_SIZE / 2)
                    for (i in periodSearchStart downTo start) {
                        if (text[i] == '.') {
                            lastPeriod = i
                            break
                        }
                    }
                    if (lastPeriod >= start + CHUNK_SIZE / 2) {
                        end = lastPeriod + 1
                    }
                }
            }
            
            // Извлекаем чанк
            val chunk = text.substring(start, end).trim()
            
            if (chunk.isNotEmpty()) {
                chunks.add(chunk)
            }
            
            // Следующий старт с учетом overlap
            start = (end - CHUNK_OVERLAP).coerceAtLeast(start + 1)
            if (start >= textLength) break
        }
        
        return chunks
    }
}

