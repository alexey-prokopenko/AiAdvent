package com.example.aiadvent.mcp.service

import com.example.aiadvent.mcp.core.SessionContext
import com.example.aiadvent.mcp.core.ToolCall
import com.example.aiadvent.mcp.core.ToolExecutor
import com.example.aiadvent.mcp.core.ToolResult
import com.example.aiadvent.mcp.llm.ChatMessageRequest
import com.example.aiadvent.mcp.llm.LlmClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PrReviewService(
    private val toolExecutor: ToolExecutor,
    private val llmClient: LlmClient
) {
    suspend fun reviewPullRequest(
        owner: String,
        repo: String,
        prNumber: String,
        githubToken: String,
        session: SessionContext
    ): String = withContext(Dispatchers.IO) {
        try {
            val diffResult = toolExecutor.execute(
                ToolCall(
                    "github_pr_diff",
                    mapOf(
                        "owner" to owner,
                        "repo" to repo,
                        "prNumber" to prNumber,
                        "githubToken" to githubToken
                    )
                ),
                session
            )
            
            val diff = when (diffResult) {
                is ToolResult.Success -> diffResult.data
                is ToolResult.Error -> return@withContext "Ошибка при получении diff: ${diffResult.message}"
            }
            
            val filesResult = toolExecutor.execute(
                ToolCall(
                    "github_pr_files",
                    mapOf(
                        "owner" to owner,
                        "repo" to repo,
                        "prNumber" to prNumber,
                        "githubToken" to githubToken
                    )
                ),
                session
            )
            
            val filesList = when (filesResult) {
                is ToolResult.Success -> filesResult.data
                is ToolResult.Error -> "Не удалось получить список файлов: ${filesResult.message}"
            }
            
            val architectureContext = getRelevantDocumentation(
                "архитектура проекта, архитектурные принципы, структура проекта",
                session
            )
            
            val styleContext = getRelevantDocumentation(
                "стиль кода, конвенции кодирования, правила форматирования",
                session
            )
            
            val apiContext = getRelevantDocumentation(
                "API документация, интерфейсы, методы",
                session
            )
            
            val review = generateReview(diff, filesList, architectureContext, styleContext, apiContext)
            review
        } catch (e: Exception) {
            "Ошибка при генерации ревью: ${e.message}"
        }
    }
    
    private suspend fun getRelevantDocumentation(query: String, session: SessionContext): String {
        val ragResult = toolExecutor.execute(
            ToolCall("semantic_search", mapOf("query" to query)),
            session
        )
        
        return when (ragResult) {
            is ToolResult.Success -> ragResult.data
            is ToolResult.Error -> "Не удалось найти релевантную документацию: ${ragResult.message}"
        }
    }
    
    private suspend fun generateReview(
        diff: String,
        filesList: String,
        architectureContext: String,
        styleContext: String,
        apiContext: String
    ): String {
        val systemPrompt = """
            Ты - опытный code reviewer, который анализирует Pull Request и предоставляет конструктивную обратную связь.
            
            Твоя задача - проанализировать изменения в PR и предоставить структурированное ревью со следующими разделами:
            
            1. **Общая оценка** - краткое резюме изменений (2-3 предложения)
            2. **Найденные проблемы** - критические и важные замечания, которые нужно исправить
            3. **Потенциальные баги** - возможные ошибки в коде, edge cases, которые могут привести к проблемам
            4. **Советы по улучшению** - рекомендации по стилю кода, архитектуре, производительности, читаемости
            5. **Позитивные моменты** - что сделано хорошо, что стоит отметить
            
            Будь конкретным: указывай номера строк или названия файлов, где это возможно.
            Будь конструктивным: предлагай решения, а не только указывай на проблемы.
            Будь объективным: отмечай как проблемы, так и хорошие решения.
            
            Используй предоставленный контекст из документации проекта для проверки соответствия архитектуре и стилю.
        """.trimIndent()
        
        val userMessage = """
            Проанализируй следующий Pull Request и предоставь ревью:
            
            === ИЗМЕНЕННЫЕ ФАЙЛЫ ===
            $filesList
            
            === DIFF ИЗМЕНЕНИЙ ===
            $diff
            
            === КОНТЕКСТ ПРОЕКТА ===
            
            Архитектура и структура:
            $architectureContext
            
            Стиль кода и конвенции:
            $styleContext
            
            API документация:
            $apiContext
            
            === ЗАДАЧА ===
            Проанализируй изменения с учетом контекста проекта и предоставь структурированное ревью в указанном формате.
        """.trimIndent()
        
        val messages = listOf(
            ChatMessageRequest("system", systemPrompt),
            ChatMessageRequest("user", userMessage)
        )
        
        val response = llmClient.send(messages)
        
        return response.choices.firstOrNull()?.message?.content
            ?: "Не удалось сгенерировать ревью."
    }
}
