package com.example.aiadvent_1.rag

import android.util.Log
import com.example.aiadvent_1.indexing.SearchResult

/**
 * Фильтр релевантности для результатов поиска
 * Отсекает результаты с низким коэффициентом похожести
 */
class RelevanceFilter(
    /**
     * Порог отсечения (0.0 - 1.0)
     * Результаты с similarity ниже этого порога будут отфильтрованы
     */
    private var similarityThreshold: Float = 0.3f
) {
    
    companion object {
        private const val TAG = "RAGTEST"
        
        // Рекомендуемые пороги для разных сценариев
        const val STRICT_THRESHOLD = 0.5f      // Строгий фильтр - только очень релевантные
        const val MODERATE_THRESHOLD = 0.3f    // Умеренный фильтр (по умолчанию)
        const val LENIENT_THRESHOLD = 0.2f     // Мягкий фильтр - больше результатов
    }
    
    /**
     * Фильтрует результаты поиска по порогу релевантности
     * @param results Результаты поиска
     * @return Отфильтрованные результаты, отсортированные по убыванию релевантности
     */
    fun filterResults(results: List<SearchResult>): List<SearchResult> {
        if (results.isEmpty()) return emptyList()
        
        // Сначала фильтруем по порогу
        var filtered = results.filter { it.similarity >= similarityThreshold }
            .sortedByDescending { it.similarity }
        
        // Дополнительная агрессивная фильтрация: оставляем только результаты,
        // которые значительно выше среднего значения similarity всех результатов
        if (filtered.size > 2 && results.isNotEmpty()) {
            val allAvgSimilarity = results.map { it.similarity }.average()
            val topSimilarity = results.maxOfOrNull { it.similarity } ?: 0f
            
            // Если есть явные лидеры (similarity > 0.7 от максимального), оставляем только их
            if (topSimilarity > 0.5f) {
                val topThreshold = topSimilarity * 0.7f
                filtered = filtered.filter { it.similarity >= topThreshold }
            }
            
            // Дополнительно: если средняя релевантность отфильтрованных результатов
            // близка к средней всех результатов, применяем более строгий фильтр
            // Но не применяем, если нужно сохранить больше результатов (например, для topK=2)
            if (filtered.isNotEmpty()) {
                val filteredAvg = filtered.map { it.similarity }.average()
                // Ослабляем условие: применяем только если разница очень мала И результатов больше 5
                if (filteredAvg - allAvgSimilarity < 0.05f && filtered.size > 5) {
                    // Оставляем только топ-5 самых релевантных (вместо топ-3)
                    filtered = filtered.take(5)
                }
            }
        }
        
        val removedCount = results.size - filtered.size
        if (removedCount > 0) {
            Log.d(TAG, "🔍 Фильтр: отсечено $removedCount из ${results.size} результатов (порог: $similarityThreshold)")
            Log.d(TAG, "📊 Оставлено ${filtered.size} релевантных результатов")
        }
        
        // Логируем статистику по similarity
        if (filtered.isNotEmpty()) {
            val minSim = filtered.minOfOrNull { it.similarity } ?: 0f
            val maxSim = filtered.maxOfOrNull { it.similarity } ?: 0f
            val avgSim = filtered.map { it.similarity }.average().toFloat()
            val allAvgSim = results.map { it.similarity }.average().toFloat()
            Log.d(TAG, "📈 Статистика similarity: min=$minSim, max=$maxSim, avg=$avgSim (было: $allAvgSim)")
        }
        
        return filtered
    }
    
    /**
     * Устанавливает новый порог отсечения
     */
    fun setThreshold(threshold: Float) {
        require(threshold in 0.0f..1.0f) { "Порог должен быть в диапазоне [0.0, 1.0]" }
        similarityThreshold = threshold
        Log.d(TAG, "⚙️ Порог отсечения установлен: $similarityThreshold")
    }
    
    /**
     * Получает текущий порог отсечения
     */
    fun getThreshold(): Float = similarityThreshold
    
    /**
     * Применяет дополнительный реранкинг на основе дополнительных критериев
     * (например, длина текста, позиция в документе и т.д.)
     */
    fun rerankResults(results: List<SearchResult>): List<SearchResult> {
        return results.map { result ->
            // Простой реранкинг: учитываем длину чанка (слишком короткие или длинные хуже)
            val chunkLength = result.chunk.text.length
            val lengthScore = when {
                chunkLength < 50 -> 0.9f  // Слишком короткие - немного штрафуем
                chunkLength > 2000 -> 0.9f // Слишком длинные - немного штрафуем
                else -> 1.0f
            }
            
            // Комбинированный score (можно расширить другими факторами)
            val rerankedSimilarity = result.similarity * lengthScore
            
            SearchResult(
                chunk = result.chunk,
                similarity = rerankedSimilarity,
                documentId = result.documentId
            )
        }.sortedByDescending { it.similarity }
    }
    
    /**
     * Применяет фильтрацию и реранкинг
     */
    fun filterAndRerank(results: List<SearchResult>): List<SearchResult> {
        val filtered = filterResults(results)
        return rerankResults(filtered)
    }
}

