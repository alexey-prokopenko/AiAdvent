package com.example.aiadvent_1

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * Сервис для загрузки и парсинга данных
 */
class DataLoader(private val context: Context) {
    
    companion object {
        private const val MAX_FILE_SIZE_MB = 50
        private const val MAX_FILE_SIZE_BYTES = MAX_FILE_SIZE_MB * 1024 * 1024
        private const val MAX_LOG_LINES = 1000
    }
    
    /**
     * Загружает и парсит файл по URI
     */
    suspend fun loadFile(uri: Uri, fileName: String): DataContext? = withContext(Dispatchers.IO) {
        try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: throw Exception("Не удалось открыть файл")
            
            // Проверяем размер файла
            val sizeBytes = getFileSize(uri)
            if (sizeBytes > MAX_FILE_SIZE_BYTES) {
                throw Exception("Файл слишком большой (${sizeBytes / 1024 / 1024}MB). Максимальный размер: ${MAX_FILE_SIZE_MB}MB")
            }
            
            // Определяем тип файла и парсер
            val parser = getParserForFile(fileName)
                ?: throw Exception("Неподдерживаемый формат файла")
            
            val dataContext = parser.parse(inputStream, fileName)
            inputStream.close()
            
            dataContext
        } catch (e: Exception) {
            Log.e("DataLoader", "Ошибка загрузки файла: ${e.message}", e)
            null
        }
    }
    
    /**
     * Читает логи приложения через logcat
     */
    suspend fun loadAppLogs(): DataContext? = withContext(Dispatchers.IO) {
        try {
            val process = Runtime.getRuntime().exec("logcat -d -v time")
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            
            val logs = mutableListOf<String>()
            var line: String?
            var lineCount = 0
            
            // Читаем последние MAX_LOG_LINES строк
            val allLines = reader.readLines()
            val recentLogs = if (allLines.size > MAX_LOG_LINES) {
                allLines.takeLast(MAX_LOG_LINES)
            } else {
                allLines
            }
            
            process.waitFor(5, TimeUnit.SECONDS)
            reader.close()
            
            if (recentLogs.isEmpty()) {
                Log.w("DataLoader", "Логи пусты")
                return@withContext null
            }
            
            val rawData = recentLogs.joinToString("\n")
            val sizeBytes = rawData.toByteArray(Charsets.UTF_8).size.toLong()
            
            // Определяем временной диапазон
            val timeRange = extractTimeRange(recentLogs)
            
            DataContext(
                type = DataType.LOGS,
                name = "app_logs_${System.currentTimeMillis()}.txt",
                rawData = rawData,
                structuredData = StructuredData.LogsData(
                    logs = recentLogs,
                    timeRange = timeRange
                ),
                metadata = DataMetadata(
                    sizeBytes = sizeBytes,
                    rowCount = recentLogs.size
                )
            )
        } catch (e: Exception) {
            Log.e("DataLoader", "Ошибка чтения логов: ${e.message}", e)
            null
        }
    }
    
    /**
     * Определяет парсер для файла по расширению
     */
    private fun getParserForFile(fileName: String): DataParser? {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        return when (extension) {
            "csv" -> CSVParser()
            "json" -> JSONParser()
            "txt", "log" -> LogcatParser() // Для текстовых файлов с логами
            else -> null
        }
    }
    
    /**
     * Получает размер файла
     */
    private fun getFileSize(uri: Uri): Long {
        return try {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            val sizeIndex = cursor?.getColumnIndex(android.provider.OpenableColumns.SIZE)
            cursor?.moveToFirst()
            val size = cursor?.getLong(sizeIndex ?: 0) ?: 0L
            cursor?.close()
            size
        } catch (e: Exception) {
            Log.w("DataLoader", "Не удалось определить размер файла: ${e.message}")
            0L
        }
    }
    
    /**
     * Извлекает временной диапазон из логов
     */
    private fun extractTimeRange(logs: List<String>): String {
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
