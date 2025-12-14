package com.example.aiadvent_1

/**
 * Модель для хранения контекста загруженных данных
 */
data class DataContext(
    val type: DataType,
    val name: String,
    val rawData: String,
    val structuredData: StructuredData,
    val metadata: DataMetadata
) {
    /**
     * Формирует текстовое представление данных для отправки в LLM
     */
    fun formatForLLM(maxRows: Int = 2000): String {
        return when (type) {
            DataType.CSV -> formatCSVForLLM(maxRows)
            DataType.JSON -> formatJSONForLLM()
            DataType.LOGS -> formatLogsForLLM(maxRows)
        }
    }
    
    private fun formatCSVForLLM(maxRows: Int): String {
        val csvData = structuredData as? StructuredData.CSVData ?: return rawData
        val rows = csvData.rows
        val totalRows = rows.size
        
        return buildString {
            appendLine("CSV данные: $name")
            appendLine("Всего строк: $totalRows")
            appendLine("Колонки: ${csvData.headers.joinToString(", ")}")
            appendLine()
            appendLine("Данные:")
            
            if (totalRows <= maxRows) {
                // Показываем все данные
                appendLine(csvData.headers.joinToString(" | "))
                appendLine("-".repeat(50))
                rows.forEach { row ->
                    appendLine(row.joinToString(" | "))
                }
            } else {
                // Sampling: первые N строк + последние M строк
                val firstRows = maxRows / 2
                val lastRows = maxRows - firstRows
                
                appendLine(csvData.headers.joinToString(" | "))
                appendLine("-".repeat(50))
                
                // Первые строки
                rows.take(firstRows).forEach { row ->
                    appendLine(row.joinToString(" | "))
                }
                
                appendLine("... (пропущено ${totalRows - maxRows} строк) ...")
                
                // Последние строки
                rows.takeLast(lastRows).forEach { row ->
                    appendLine(row.joinToString(" | "))
                }
            }
        }
    }
    
    private fun formatJSONForLLM(): String {
        val jsonData = structuredData as? StructuredData.JSONData ?: return rawData
        
        return buildString {
            appendLine("JSON данные: $name")
            appendLine("Тип: ${jsonData.type}")
            appendLine()
            
            when (jsonData.type) {
                JSONType.OBJECT -> {
                    appendLine("Структура объекта:")
                    jsonData.structure.forEach { (key, type) ->
                        appendLine("  - $key: $type")
                    }
                    appendLine()
                    appendLine("Пример данных:")
                    appendLine(jsonData.example)
                }
                JSONType.ARRAY -> {
                    appendLine("Массив из ${jsonData.arraySize} элементов")
                    if (jsonData.structure.isNotEmpty()) {
                        appendLine("Структура элементов:")
                        jsonData.structure.forEach { (key, type) ->
                            appendLine("  - $key: $type")
                        }
                    }
                    appendLine()
                    appendLine("Пример данных (первые элементы):")
                    appendLine(jsonData.example)
                }
                JSONType.SIMPLE -> {
                    appendLine("Простые данные:")
                    appendLine(jsonData.example)
                }
            }
        }
    }
    
    private fun formatLogsForLLM(maxRows: Int): String {
        val logsData = structuredData as? StructuredData.LogsData ?: return rawData
        val logs = logsData.logs
        val totalLogs = logs.size
        
        return buildString {
            appendLine("Логи приложения: $name")
            appendLine("Всего записей: $totalLogs")
            appendLine("Период: ${logsData.timeRange}")
            appendLine()
            appendLine("Логи:")
            
            if (totalLogs <= maxRows) {
                logs.forEach { log ->
                    appendLine(log)
                }
            } else {
                // Показываем последние N строк
                logs.takeLast(maxRows).forEach { log ->
                    appendLine(log)
                }
            }
        }
    }
}

enum class DataType {
    CSV,
    JSON,
    LOGS
}

sealed class StructuredData {
    data class CSVData(
        val headers: List<String>,
        val rows: List<List<String>>
    ) : StructuredData()
    
    data class JSONData(
        val type: JSONType,
        val structure: Map<String, String>, // ключ -> тип значения
        val example: String,
        val arraySize: Int = 0
    ) : StructuredData()
    
    data class LogsData(
        val logs: List<String>,
        val timeRange: String
    ) : StructuredData()
}

enum class JSONType {
    OBJECT,
    ARRAY,
    SIMPLE
}

data class DataMetadata(
    val sizeBytes: Long,
    val rowCount: Int? = null,
    val columnCount: Int? = null,
    val loadedAt: Long = System.currentTimeMillis()
)
