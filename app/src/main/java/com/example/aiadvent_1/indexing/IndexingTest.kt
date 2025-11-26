package com.example.aiadvent_1.indexing

import android.content.Context
import android.util.Log
import com.example.aiadvent_1.rag.RAGService
import com.example.aiadvent_1.rag.RelevanceFilter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class IndexingTest(private val context: Context) {
    
    private val indexer = DocumentIndexer(context)
    private val searcher = DocumentSearcher(context)
    
    companion object {
        private const val TAG = "RAGTEST"
    }
    
    fun testRtfDocuments() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d(TAG, "========================================")
                Log.d(TAG, "НАЧАЛО ТЕСТИРОВАНИЯ ИНДЕКСАЦИИ ДОКУМЕНТОВ")
                Log.d(TAG, "========================================")
                
                val fileNames = listOf(
                    "Основы Kotlin.md",
                    "Android Architecture Components.md",
                    "Jetpack Compose.md",
                    "Coroutines и Асинхронность.md",
                    "Python Основы.md",
                    "Веб-разработка HTML CSS.md",
                    "Базы данных SQL.md",
                    "Camera API Legacy.md",
                    "CameraX API.md",
                    "SharedPreferences.md",
                    "DataStore.md",
                    "Navigation Component.md",
                    "Navigation Intent.md",
                    "Glide.md",
                    "Coil.md"
                )
                
                val internalDocsDir = File(context.filesDir, "test_docs")
                if (!internalDocsDir.exists()) {
                    internalDocsDir.mkdirs()
                }
                
                val assetManager = context.assets
                fileNames.forEach { fileName ->
                    try {
                        val assetPath = "test_docs/$fileName"
                        val outputFile = File(internalDocsDir, fileName)
                        
                        if (!outputFile.exists()) {
                            assetManager.open(assetPath).use { input ->
                                FileOutputStream(outputFile).use { output ->
                                    input.copyTo(output)
                                }
                            }
                            Log.d(TAG, "✅ Файл скопирован из assets: $fileName")
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "⚠️ Не удалось скопировать файл из assets: $fileName - ${e.message}")
                    }
                }
                
                val documentIds = mutableListOf<String>()
                
                val foundFiles = mutableListOf<Pair<File, Int>>()
                fileNames.forEachIndexed { fileIndex, fileName ->
                    val file = File(internalDocsDir, fileName)
                    if (file.exists() && file.canRead()) {
                        foundFiles.add(Pair(file, fileIndex))
                    } else {
                        Log.w(TAG, "⚠️ Файл не найден: $fileName")
                    }
                }
                
                if (foundFiles.isEmpty()) {
                    Log.e(TAG, "❌ Документы не найдены!")
                    return@launch
                }
                
                Log.d(TAG, "Найдено файлов для индексации: ${foundFiles.size}")
                
                foundFiles.forEach { (file, fileIndex) ->
                    Log.d(TAG, "----------------------------------------")
                    Log.d(TAG, "Файл ${fileIndex + 1}: ${file.name}")
                    Log.d(TAG, "Путь: ${file.absolutePath}")
                    
                    try {
                        val text = file.readText(Charsets.UTF_8)
                        val title = file.nameWithoutExtension
                        
                        Log.d(TAG, "Размер текста: ${text.length} символов")
                        
                        val documentId = indexer.indexDocument(
                            title = title,
                            content = text,
                            source = file.absolutePath,
                            metadata = mapOf(
                                "type" to file.extension,
                                "file_name" to file.name
                            )
                        )
                        
                        documentIds.add(documentId)
                        
                        val chunks = DocumentDatabase.getDatabase(context)
                            .documentDao()
                            .getChunksByDocumentId(documentId)
                        
                        Log.d(TAG, "✅ Документ проиндексирован: $title")
                        Log.d(TAG, "📊 Создано чанков с эмбеддингами: ${chunks.size}")
                        
                        chunks.forEachIndexed { chunkIdx, chunk ->
                            Log.d(TAG, "   Чанк ${chunkIdx + 1}:")
                            Log.d(TAG, "      Размерность эмбеддинга: ${chunk.embedding.size}")
                            Log.d(TAG, "      Первые 5 значений: ${chunk.embedding.take(5).joinToString(", ") { String.format("%.4f", it) }}")
                            Log.d(TAG, "      Последние 5 значений: ${chunk.embedding.takeLast(5).joinToString(", ") { String.format("%.4f", it) }}")
                            Log.d(TAG, "      Длина текста: ${chunk.text.length} символов")
                        }
                        
                    } catch (e: Exception) {
                        Log.e(TAG, "❌ Ошибка при индексации файла ${file.name}", e)
                    }
                }
                
                val stats = indexer.getIndexStats()
                Log.d(TAG, "----------------------------------------")
                Log.d(TAG, "СТАТИСТИКА: ${stats.documentCount} документов, ${stats.chunkCount} чанков")
                Log.d(TAG, "----------------------------------------")
                
                val testQueries = listOf(
                    "Kotlin переменные",
                    "ViewModel хранение данных",
                    "Composable функции"
                )
                
                testQueries.forEach { query ->
                    Log.d(TAG, "Поиск: \"$query\"")
                    try {
                        val results = searcher.searchSimilarChunks(query, topK = 3)
                        if (results.isNotEmpty()) {
                            results.forEachIndexed { idx, result ->
                                val document = DocumentDatabase.getDatabase(context)
                                    .documentDao()
                                    .getDocumentById(result.documentId)
                                Log.d(TAG, "  Результат ${idx + 1}: ${document?.title} (сходство: ${String.format("%.4f", result.similarity)})")
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Ошибка при поиске: ${e.message}")
                    }
                }
                
                val finalStats = indexer.getIndexStats()
                Log.d(TAG, "========================================")
                Log.d(TAG, "РЕЗУЛЬТАТ: ЛОКАЛЬНЫЙ ИНДЕКС ДОКУМЕНТОВ С ЭМБЕДДИНГАМИ")
                Log.d(TAG, "========================================")
                Log.d(TAG, "✅ Индекс создан: ${finalStats.documentCount} документов, ${finalStats.chunkCount} чанков")
                Log.d(TAG, "💾 Сохранено в SQLite")
                Log.d(TAG, "========================================")
                
            } catch (e: Exception) {
                Log.e(TAG, "❌ Критическая ошибка при тестировании", e)
            }
        }
    }
}


