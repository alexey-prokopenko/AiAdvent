package com.example.aiadvent_1

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

/**
 * Интерфейс для парсеров данных
 */
interface DataParser {
    fun parse(inputStream: InputStream, fileName: String): DataContext?
}

/**
 * Парсер CSV файлов
 */
class CSVParser : DataParser {
    override fun parse(inputStream: InputStream, fileName: String): DataContext? {
        return try {
            val reader = BufferedReader(InputStreamReader(inputStream, "UTF-8"))
            val lines = reader.readLines()
            
            if (lines.isEmpty()) {
                Log.e("CSVParser", "Пустой CSV файл")
                return null
            }
            
            // Определяем разделитель
            val delimiter = detectDelimiter(lines.first())
            
            // Парсим заголовки
            val headers = lines.first().split(delimiter).map { it.trim().removeSurrounding("\"") }
            
            // Парсим строки данных
            val rows = lines.drop(1)
                .filter { it.isNotBlank() }
                .map { line ->
                    line.split(delimiter).map { it.trim().removeSurrounding("\"") }
                }
            
            val rawData = lines.joinToString("\n")
            val sizeBytes = rawData.toByteArray(Charsets.UTF_8).size.toLong()
            
            DataContext(
                type = DataType.CSV,
                name = fileName,
                rawData = rawData,
                structuredData = StructuredData.CSVData(
                    headers = headers,
                    rows = rows
                ),
                metadata = DataMetadata(
                    sizeBytes = sizeBytes,
                    rowCount = rows.size,
                    columnCount = headers.size
                )
            )
        } catch (e: Exception) {
            Log.e("CSVParser", "Ошибка парсинга CSV: ${e.message}", e)
            null
        }
    }
    
    private fun detectDelimiter(firstLine: String): String {
        val delimiters = listOf(",", ";", "\t", "|")
        val counts = delimiters.associateWith { delimiter ->
            firstLine.count { it.toString() == delimiter }
        }
        return counts.maxByOrNull { it.value }?.key ?: ","
    }
}

/**
 * Парсер JSON файлов
 */
class JSONParser : DataParser {
    override fun parse(inputStream: InputStream, fileName: String): DataContext? {
        return try {
            val content = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONTokener(content).nextValue()
            
            val sizeBytes = content.toByteArray(Charsets.UTF_8).size.toLong()
            
            when (json) {
                is JSONObject -> {
                    parseJSONObject(json, fileName, content, sizeBytes)
                }
                is JSONArray -> {
                    parseJSONArray(json, fileName, content, sizeBytes)
                }
                else -> {
                    // Простое значение
                    DataContext(
                        type = DataType.JSON,
                        name = fileName,
                        rawData = content,
                        structuredData = StructuredData.JSONData(
                            type = JSONType.SIMPLE,
                            structure = emptyMap(),
                            example = json.toString()
                        ),
                        metadata = DataMetadata(sizeBytes = sizeBytes)
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("JSONParser", "Ошибка парсинга JSON: ${e.message}", e)
            null
        }
    }
    
    private fun parseJSONObject(
        json: JSONObject,
        fileName: String,
        rawContent: String,
        sizeBytes: Long
    ): DataContext {
        val structure = mutableMapOf<String, String>()
        val exampleObj = JSONObject()
        
        json.keys().forEach { key ->
            val value = json.get(key)
            val type = when (value) {
                is JSONObject -> "object"
                is JSONArray -> "array"
                is String -> "string"
                is Number -> "number"
                is Boolean -> "boolean"
                JSONObject.NULL -> "null"
                else -> "unknown"
            }
            structure[key] = type
            
            // Добавляем пример (только первые 5 полей)
            if (exampleObj.length() < 5) {
                exampleObj.put(key, value)
            }
        }
        
        return DataContext(
            type = DataType.JSON,
            name = fileName,
            rawData = rawContent,
            structuredData = StructuredData.JSONData(
                type = JSONType.OBJECT,
                structure = structure,
                example = exampleObj.toString(2)
            ),
            metadata = DataMetadata(sizeBytes = sizeBytes)
        )
    }
    
    private fun parseJSONArray(
        json: JSONArray,
        fileName: String,
        rawContent: String,
        sizeBytes: Long
    ): DataContext {
        val structure = mutableMapOf<String, String>()
        val exampleArray = JSONArray()
        
        if (json.length() > 0) {
            val firstItem = json.get(0)
            when (firstItem) {
                is JSONObject -> {
                    // Анализируем структуру первого объекта
                    firstItem.keys().forEach { key ->
                        val value = firstItem.get(key)
                        val type = when (value) {
                            is JSONObject -> "object"
                            is JSONArray -> "array"
                            is String -> "string"
                            is Number -> "number"
                            is Boolean -> "boolean"
                            JSONObject.NULL -> "null"
                            else -> "unknown"
                        }
                        structure[key] = type
                    }
                    
                    // Добавляем примеры (первые 3 элемента)
                    for (i in 0 until minOf(3, json.length())) {
                        exampleArray.put(json.get(i))
                    }
                }
                else -> {
                    // Массив простых значений
                    for (i in 0 until minOf(5, json.length())) {
                        exampleArray.put(json.get(i))
                    }
                }
            }
        }
        
        return DataContext(
            type = DataType.JSON,
            name = fileName,
            rawData = rawContent,
            structuredData = StructuredData.JSONData(
                type = JSONType.ARRAY,
                structure = structure,
                example = exampleArray.toString(2),
                arraySize = json.length()
            ),
            metadata = DataMetadata(
                sizeBytes = sizeBytes,
                rowCount = json.length()
            )
        )
    }
}

/**
 * Парсер логов Android приложения
 */
class LogcatParser : DataParser {
    override fun parse(inputStream: InputStream, fileName: String): DataContext? {
        return try {
            val reader = BufferedReader(InputStreamReader(inputStream, "UTF-8"))
            val logs = reader.readLines().filter { it.isNotBlank() }
            
            if (logs.isEmpty()) {
                Log.e("LogcatParser", "Пустые логи")
                return null
            }
            
            val rawData = logs.joinToString("\n")
            val sizeBytes = rawData.toByteArray(Charsets.UTF_8).size.toLong()
            
            // Определяем временной диапазон (если есть временные метки)
            val timeRange = extractTimeRange(logs)
            
            DataContext(
                type = DataType.LOGS,
                name = fileName,
                rawData = rawData,
                structuredData = StructuredData.LogsData(
                    logs = logs,
                    timeRange = timeRange
                ),
                metadata = DataMetadata(
                    sizeBytes = sizeBytes,
                    rowCount = logs.size
                )
            )
        } catch (e: Exception) {
            Log.e("LogcatParser", "Ошибка парсинга логов: ${e.message}", e)
            null
        }
    }
    
    private fun extractTimeRange(logs: List<String>): String {
        // Пытаемся извлечь временные метки из логов
        // Формат логов: MM-DD HH:MM:SS.mmm
        val timePattern = Regex("""(\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2})""")
        
        val times = logs.mapNotNull { log ->
            timePattern.find(log)?.value
        }
        
        return if (times.size >= 2) {
            "${times.first()} - ${times.last()}"
        } else {
            "Последние ${logs.size} записей"
        }
    }
}
