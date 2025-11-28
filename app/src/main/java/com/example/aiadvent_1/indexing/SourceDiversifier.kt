package com.example.aiadvent_1.indexing

import android.util.Log

/**
 * Утилитный класс для диверсификации источников в результатах поиска
 * Гарантирует, что результаты будут из разных документов
 */
object SourceDiversifier {
    
    private const val TAG = "SourceDiversifier"
    
    /**
     * Диверсифицирует результаты, выбирая лучшие чанки из разных документов
     * 
     * @param results Список результатов поиска, отсортированный по убыванию релевантности
     * @param topK Максимальное количество результатов для возврата
     * @param minDocuments Минимальное количество документов для диверсификации
     * @return Диверсифицированный список результатов
     */
    fun diversifyResults(
        results: List<SearchResult>,
        topK: Int,
        minDocuments: Int = 2
    ): List<SearchResult> {
        if (results.isEmpty() || topK <= 1) {
            return results.take(topK)
        }
        
        val resultsByDocument = results.groupBy { it.documentId }
        val uniqueDocuments = resultsByDocument.keys.toList()
        
        // Если только один документ, возвращаем лучшие результаты из него
        if (uniqueDocuments.size == 1) {
            Log.d(TAG, "⚠️ Все результаты из одного документа, возвращаем лучшие ${minOf(topK, results.size)} чанков")
            return results.take(topK)
        }
        
        val diversified = mutableListOf<SearchResult>()
        val usedChunkIds = mutableSetOf<String>()
        
        // Сортируем документы по максимальной релевантности
        val documentsByMaxSimilarity = uniqueDocuments.sortedByDescending { docId ->
            resultsByDocument[docId]?.maxOfOrNull { it.similarity } ?: 0f
        }
        
        // Гарантируем минимум по одному чанку из каждого документа (если возможно)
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
        
        // Если остались слоты, распределяем их между документами по кругу для баланса
        if (remainingSlots > 0 && documentsByMaxSimilarity.size > 1) {
            distributeRemainingSlots(
                remainingSlots,
                documentsByMaxSimilarity,
                resultsByDocument,
                usedChunkIds,
                diversified
            )
        }
        
        // Если все еще остались слоты, добавляем любые оставшиеся результаты
        if (remainingSlots > 0) {
            val remainingResults = results
                .filter { it.chunk.id !in usedChunkIds }
                .sortedByDescending { it.similarity }
                .take(remainingSlots)
            diversified.addAll(remainingResults)
        }
        
        val finalResults = diversified.sortedByDescending { it.similarity }
        val finalDocsCount = finalResults.map { it.documentId }.distinct().size
        Log.d(TAG, "✅ Диверсификация завершена: ${finalResults.size} чанков из $finalDocsCount документов")
        
        return finalResults
    }
    
    private fun distributeRemainingSlots(
        remainingSlots: Int,
        documentsByMaxSimilarity: List<String>,
        resultsByDocument: Map<String, List<SearchResult>>,
        usedChunkIds: MutableSet<String>,
        diversified: MutableList<SearchResult>
    ) {
        var slots = remainingSlots
        var docIndex = 0
        val maxIterations = documentsByMaxSimilarity.size * 2
        
        while (slots > 0 && docIndex < maxIterations) {
            val docId = documentsByMaxSimilarity[docIndex % documentsByMaxSimilarity.size]
            val nextChunk = resultsByDocument[docId]
                ?.filter { it.chunk.id !in usedChunkIds }
                ?.sortedByDescending { it.similarity }
                ?.firstOrNull()
            
            if (nextChunk != null) {
                diversified.add(nextChunk)
                usedChunkIds.add(nextChunk.chunk.id)
                slots--
            }
            docIndex++
        }
    }
}

