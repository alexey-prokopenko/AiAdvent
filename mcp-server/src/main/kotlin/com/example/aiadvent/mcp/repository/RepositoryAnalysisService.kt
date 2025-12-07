package com.example.aiadvent.mcp.repository

import com.example.aiadvent.mcp.config.GitHubRepoDetector
import com.example.aiadvent.mcp.core.SessionContext
import com.example.aiadvent.mcp.core.ToolExecutor
import com.example.aiadvent.mcp.llm.ChatMessageRequest
import com.example.aiadvent.mcp.llm.LlmClient
import com.example.aiadvent.mcp.service.GitHubProjectResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Сервис для анализа GitHub репозиториев и генерации рекомендаций по улучшению
 */
class RepositoryAnalysisService(
    private val toolExecutor: ToolExecutor,
    private val llmClient: LlmClient
) {
    
    /**
     * Анализирует репозиторий и возвращает рекомендации по улучшению
     */
    suspend fun analyzeRepository(
        repoUrl: String,
        session: SessionContext
    ): String = withContext(Dispatchers.IO) {
        try {
            println("\nНачало анализа репозитория: $repoUrl")
            
            // Нормализация URL репозитория
            val normalizedRepo = normalizeRepoUrl(repoUrl)
            println("Нормализованный репозиторий: $normalizedRepo")
            
            // Клонирование/обновление репозитория
            println("Клонирование репозитория...")
            val projectRoot = GitHubProjectResolver.resolveGitHubProject(normalizedRepo, toolExecutor)
            println("✓ Репозиторий готов: ${projectRoot.absolutePath}")
            
            // Сбор информации о структуре кода
            println("Сбор информации о структуре кода...")
            val codeStructure = CodeStructureCollector.collectCodeStructure(projectRoot)
            println("✓ Структура собрана: ${codeStructure.totalCodeFiles} файлов кода, основной язык: ${codeStructure.primaryLanguage ?: "не определен"}")
            
            // Генерация рекомендаций через LLM
            println("Генерация рекомендаций через LLM...")
            val recommendations = generateRecommendations(codeStructure, normalizedRepo)
            
            recommendations
        } catch (e: Exception) {
            println("[ERROR] Ошибка при анализе репозитория: ${e.message}")
            e.printStackTrace()
            "Произошла ошибка при анализе репозитория: ${e.message}"
        }
    }
    
    /**
     * Нормализует URL репозитория
     */
    private fun normalizeRepoUrl(repoUrl: String): String {
        return GitHubRepoDetector.normalizeRepo(repoUrl.trim())
    }
    
    /**
     * Генерирует рекомендации по улучшению на основе структуры кода
     */
    private suspend fun generateRecommendations(
        structure: CodeStructure,
        repoName: String
    ): String {
        // Формируем описание структуры для LLM
        val structureDescription = formatStructureDescription(structure)
        
        // Системный промпт
        val systemPrompt = """
            |Ты - эксперт по архитектуре программного обеспечения и best practices в разработке.
            |Твоя задача - проанализировать структуру кода репозитория и дать конкретные рекомендации по улучшению.
            |
            |Фокус анализа:
            |- Архитектурные решения и паттерны
            |- Организация кода и структура проекта
            |- Best practices для используемых технологий
            |- Паттерны проектирования
            |
            |Формат ответа:
            |1. Краткое резюме (2-3 предложения о структуре проекта)
            |2. Основные рекомендации по улучшению (список с приоритетами: Высокий, Средний, Низкий)
            |3. Конкретные предложения по улучшению архитектуры
            |4. Best practices для организации кода
            |
            |Отвечай на русском языке, структурированно и конкретно.
        """.trimMargin()
        
        // Пользовательское сообщение
        val userMessage = """
            |Проанализируй структуру репозитория "$repoName" и дай рекомендации по улучшению.
            |
            |Информация о структуре:
            |
            |$structureDescription
            |
            |Предоставь детальный анализ и рекомендации по улучшению архитектуры и организации кода.
        """.trimIndent()
        
        val messages = listOf(
            ChatMessageRequest("system", systemPrompt),
            ChatMessageRequest("user", userMessage)
        )
        
        val response = llmClient.send(messages)
        return response.choices.firstOrNull()?.message?.content
            ?: "Не удалось получить рекомендации от LLM."
    }
    
    /**
     * Форматирует описание структуры для отправки в LLM
     */
    private fun formatStructureDescription(structure: CodeStructure): String {
        val sb = StringBuilder()
        
        sb.appendLine("=== ОРГАНИЗАЦИЯ ПРОЕКТА ===")
        sb.appendLine(structure.projectOrganization)
        sb.appendLine()
        
        sb.appendLine("=== СТАТИСТИКА ПО ЯЗЫКАМ ПРОГРАММИРОВАНИЯ ===")
        if (structure.languageStats.isNotEmpty()) {
            structure.languageStats.toList()
                .sortedByDescending { it.second }
                .forEach { (lang, count) ->
                    sb.appendLine("  - $lang: $count файлов")
                }
        } else {
            sb.appendLine("  Файлы исходного кода не найдены")
        }
        sb.appendLine()
        
        sb.appendLine("=== ОСНОВНЫЕ МОДУЛИ ===")
        if (structure.mainModules.isNotEmpty()) {
            structure.mainModules.forEach { module ->
                sb.appendLine("  - $module")
            }
        } else {
            sb.appendLine("  Основные модули не определены")
        }
        sb.appendLine()
        
        sb.appendLine("=== СТРУКТУРА ДИРЕКТОРИЙ ===")
        sb.appendLine("(показаны первые несколько уровней)")
        sb.appendLine()
        
        // Показываем структуру, ограничивая количество записей
        val limitedStructure = structure.directoryStructure.toList()
            .sortedBy { it.first }
            .take(30) // Ограничиваем до 30 директорий
        
        limitedStructure.forEach { (path, children) ->
            val indent = "  ".repeat(path.split("/").size - 1)
            sb.appendLine("$indent$path/")
            
            // Показываем первые 10 элементов в каждой директории
            children.take(10).forEach { child ->
                val childIndent = "  ".repeat(path.split("/").size)
                sb.appendLine("$childIndent$child")
            }
            
            if (children.size > 10) {
                val childIndent = "  ".repeat(path.split("/").size)
                sb.appendLine("$childIndent... и еще ${children.size - 10} элементов")
            }
        }
        
        if (structure.directoryStructure.size > 30) {
            sb.appendLine()
            sb.appendLine("  ... и еще ${structure.directoryStructure.size - 30} директорий")
        }
        
        sb.appendLine()
        sb.appendLine("=== ОБЩАЯ СТАТИСТИКА ===")
        sb.appendLine("  Всего файлов исходного кода: ${structure.totalCodeFiles}")
        sb.appendLine("  Глубина сканирования: ${structure.scanDepth} уровней")
        
        return sb.toString()
    }
}
