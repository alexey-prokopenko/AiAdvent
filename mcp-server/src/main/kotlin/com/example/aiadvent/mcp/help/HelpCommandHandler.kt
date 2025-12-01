package com.example.aiadvent.mcp.help

import com.example.aiadvent.mcp.core.ToolCall
import com.example.aiadvent.mcp.core.ToolExecutor
import com.example.aiadvent.mcp.core.ToolResult
import com.example.aiadvent.mcp.core.SessionContext
import com.example.aiadvent.mcp.llm.ChatMessageRequest
import com.example.aiadvent.mcp.llm.LlmClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class HelpCommandHandler(
    private val toolExecutor: ToolExecutor,
    private val llmClient: LlmClient
) {
    companion object {
        private const val DEFAULT_QUESTION = "Что вы хотели бы узнать о проекте?"
        private const val GITHUB_REPO_METADATA_KEY = "githubRepo"
        private const val PROJECT_PATH_METADATA_KEY = "projectPath"
        private const val MCP_GITHUB_PREFIX = "mcp-github-"
    }
    suspend fun handleHelpCommand(question: String, session: SessionContext): String = withContext(Dispatchers.IO) {
        try {
            val branchInfo = getBranchInfo(session)
            val documentation = getRelevantDocumentation(question, session)
            val projectName = extractProjectName(session)
            
            val messages = buildMessages(question, projectName, branchInfo, documentation)
            val response = llmClient.send(messages)
            
            response.choices.firstOrNull()?.message?.content
                ?: "Извините, не удалось получить ответ."
        } catch (e: Exception) {
            "Произошла ошибка при обработке команды /help: ${e.message}"
        }
    }
    
    private suspend fun getBranchInfo(session: SessionContext): String {
        val branchResult = toolExecutor.execute(
            ToolCall("git_branch", emptyMap()),
            session
        )
        
        return when (branchResult) {
            is ToolResult.Success -> "\n**Текущая git ветка:** ${branchResult.data.trim()}\n"
            is ToolResult.Error -> {
                val errorMsg = branchResult.message ?: "неизвестная ошибка"
                "\n**Информация о ветке:** недоступна ($errorMsg)\n"
            }
        }
    }
    
    private suspend fun getRelevantDocumentation(question: String, session: SessionContext): String {
        val ragResult = toolExecutor.execute(
            ToolCall("semantic_search", mapOf("query" to question)),
            session
        )
        
        return when (ragResult) {
            is ToolResult.Success -> ragResult.data
            is ToolResult.Error -> "Не удалось найти релевантную документацию: ${ragResult.message}"
        }
    }
    
    private fun extractProjectName(session: SessionContext): String {
        val projectPath = session.metadata[PROJECT_PATH_METADATA_KEY] as? String ?: ""
        val projectDir = File(projectPath)
        
        return when {
            session.metadata.containsKey(GITHUB_REPO_METADATA_KEY) -> {
                session.metadata[GITHUB_REPO_METADATA_KEY] as String
            }
            projectDir.name.startsWith(MCP_GITHUB_PREFIX) -> {
                projectDir.name.removePrefix(MCP_GITHUB_PREFIX).replace("-", "/")
            }
            else -> projectDir.name
        }
    }
    
    private fun buildMessages(
        question: String,
        projectName: String,
        branchInfo: String,
        documentation: String
    ): List<ChatMessageRequest> {
        val systemPrompt = """
            Ты - помощник по проекту "$projectName". Отвечай на вопросы о структуре проекта, архитектуре, API, стиле кода и текущей git ветке.
            Используй предоставленную документацию для точных ответов.
            Если вопрос касается текущей ветки, используй информацию о ней из контекста.
            Если вопрос касается конкретных файлов или кода, укажи источники из документации.
            ВАЖНО: Отвечай только про проект "$projectName", не упоминай другие проекты.
        """.trimIndent()
        
        val userMessage = """
            Вопрос о проекте "$projectName": $question
            
            Контекст проекта "$projectName":
            $branchInfo
            
            Релевантная документация из проекта "$projectName":
            $documentation
            
            Ответь на вопрос, используя информацию из документации проекта "$projectName" и контекста. 
            НЕ упоминай другие проекты (например, AiAdvent). Отвечай только про проект "$projectName".
        """.trimIndent()
        
        return listOf(
            ChatMessageRequest("system", systemPrompt),
            ChatMessageRequest("user", userMessage)
        )
    }
    
    fun parseHelpCommand(input: String): String? {
        // Убираем приглашение терминала (> ) и пробелы
        var trimmed = input.trim()
        
        // Убираем > в начале, если есть
        if (trimmed.startsWith(">")) {
            trimmed = trimmed.removePrefix(">").trim()
        }
        
        // Поддержка различных форматов: /help, help, /help вопрос, help вопрос
        val normalized = trimmed.removePrefix("/").trim()
        
        if (!normalized.startsWith("help", ignoreCase = true)) {
            return null
        }
        
        val question = normalized.removePrefix("help").trim().removeSurrounding("\"", "\"")
        
        return if (question.isEmpty()) {
            DEFAULT_QUESTION
        } else {
            question
        }
    }
}

