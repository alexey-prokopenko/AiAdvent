package com.example.aiadvent.mcp.tasks

import com.example.aiadvent.mcp.core.SessionContext
import com.example.aiadvent.mcp.core.ToolCall
import com.example.aiadvent.mcp.core.ToolExecutor
import com.example.aiadvent.mcp.core.ToolResult
import com.example.aiadvent.mcp.crm.Ticket
import com.example.aiadvent.mcp.llm.ChatMessageRequest
import com.example.aiadvent.mcp.llm.LlmClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.decodeFromString

/**
 * Сервис для работы с задачами через естественный язык
 * Объединяет RAG (контекст проекта), CRM (задачи) и LLM (рекомендации)
 */
class TaskAssistantService(
    private val toolExecutor: ToolExecutor,
    private val llmClient: LlmClient
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    
    /**
     * Обрабатывает запрос пользователя о задачах на естественном языке
     */
    suspend fun handleTaskRequest(question: String, session: SessionContext): String = withContext(Dispatchers.IO) {
        try {
            // 1. Анализируем запрос через LLM для определения намерения
            val intent = analyzeIntent(question)
            
            when (intent.type) {
                IntentType.SHOW_TASKS -> {
                    val priority = intent.priority
                    val tasks = getTasksByPriority(priority, session)
                    if (intent.needRecommendations) {
                        val projectContext = getProjectContext(question, session)
                        val recommendations = getRecommendations(tasks, projectContext, question)
                        formatTasksWithRecommendations(tasks, priority, recommendations)
                    } else {
                        formatTasks(tasks, priority)
                    }
                }
                
                IntentType.CREATE_TASK -> {
                    val task = createTask(
                        title = intent.title ?: "Новая задача",
                        description = intent.description ?: "",
                        priority = intent.priority ?: "medium",
                        userId = intent.userId ?: getDefaultUserId(session),
                        session = session
                    )
                    "Задача успешно создана:\n\n${formatTask(task)}"
                }
                
                IntentType.GET_RECOMMENDATIONS -> {
                    val priority = intent.priority
                    val tasks = if (priority != null) {
                        getTasksByPriority(priority, session)
                    } else {
                        getAllTasks(session)
                    }
                    val projectContext = getProjectContext(question, session)
                    val recommendations = getRecommendations(tasks, projectContext, question)
                    formatTasksWithRecommendations(tasks, priority, recommendations)
                }
                
                IntentType.UNKNOWN -> {
                    // Пробуем показать все задачи и дать рекомендации
                    val tasks = getAllTasks(session)
                    val projectContext = getProjectContext(question, session)
                    val recommendations = getRecommendations(tasks, projectContext, question)
                    formatTasksWithRecommendations(tasks, null, recommendations)
                }
            }
        } catch (e: Exception) {
            println("[ERROR] Ошибка при обработке запроса о задачах: ${e.message}")
            e.printStackTrace()
            "Произошла ошибка при обработке запроса: ${e.message}"
        }
    }
    
    /**
     * Анализирует намерение пользователя из запроса
     */
    private suspend fun analyzeIntent(question: String): TaskIntent {
        val systemPrompt = """
            |Ты - помощник для анализа запросов о задачах. Определи намерение пользователя из запроса.
            |Типы намерений:
            |1. SHOW_TASKS - показать задачи (например: "покажи задачи", "задачи с приоритетом high")
            |2. CREATE_TASK - создать задачу (например: "создай задачу", "добавь задачу")
            |3. GET_RECOMMENDATIONS - получить рекомендации (например: "что делать первым", "предложи приоритеты")
            |
            |Извлеки из запроса:
            |- Тип намерения
            |- Приоритет (low, medium, high, urgent) если упомянут
            |- Заголовок задачи (если создание)
            |- Описание задачи (если создание)
            |- Нужны ли рекомендации (если упомянуто "предложи", "что делать первым", "рекомендации")
            |
            |Ответь в формате JSON:
            |{
            |  "type": "SHOW_TASKS|CREATE_TASK|GET_RECOMMENDATIONS|UNKNOWN",
            |  "priority": "low|medium|high|urgent|null",
            |  "title": "заголовок или null",
            |  "description": "описание или null",
            |  "userId": "user1 или null",
            |  "needRecommendations": true|false
            |}
        """.trimMargin()
        
        val userMessage = "Запрос пользователя: $question\n\nОпредели намерение и извлеки параметры."
        
        val messages = listOf(
            ChatMessageRequest("system", systemPrompt),
            ChatMessageRequest("user", userMessage)
        )
        
        val response = llmClient.send(messages)
        val content = response.choices.firstOrNull()?.message?.content
            ?: return TaskIntent(IntentType.UNKNOWN)
        
        // Парсим JSON ответ
        return try {
            val jsonContent = extractJsonFromResponse(content)
            val jsonElement = json.parseToJsonElement(jsonContent)
            val intentObj = jsonElement.jsonObject
            
            val needRec = intentObj["needRecommendations"]?.jsonPrimitive?.let { 
                it.content == "true" || it.content == "1"
            } ?: false
            
            TaskIntent(
                type = IntentType.valueOf(intentObj["type"]?.jsonPrimitive?.content ?: "UNKNOWN"),
                priority = intentObj["priority"]?.jsonPrimitive?.content,
                title = intentObj["title"]?.jsonPrimitive?.content?.takeIf { it != "null" && it.isNotBlank() },
                description = intentObj["description"]?.jsonPrimitive?.content?.takeIf { it != "null" && it.isNotBlank() },
                userId = intentObj["userId"]?.jsonPrimitive?.content?.takeIf { it != "null" && it.isNotBlank() },
                needRecommendations = needRec
            )
        } catch (e: Exception) {
            println("[WARN] Не удалось распарсить намерение, используем эвристику: ${e.message}")
            parseIntentHeuristic(question)
        }
    }
    
    /**
     * Эвристический парсинг намерения, если LLM не смог
     */
    private fun parseIntentHeuristic(question: String): TaskIntent {
        val lower = question.lowercase()
        val needRecommendations = lower.contains("предложи") || 
                                  lower.contains("рекомендац") || 
                                  lower.contains("что делать") ||
                                  lower.contains("первым")
        
        val priority = when {
            lower.contains("urgent") || lower.contains("срочн") -> "urgent"
            lower.contains("high") || lower.contains("высок") -> "high"
            lower.contains("low") || lower.contains("низк") -> "low"
            lower.contains("medium") || lower.contains("средн") -> "medium"
            else -> null
        }
        
        val type = when {
            lower.contains("создай") || lower.contains("добавь") || lower.contains("новая задача") -> IntentType.CREATE_TASK
            lower.contains("покажи") || lower.contains("задачи") || lower.contains("список") -> IntentType.SHOW_TASKS
            needRecommendations -> IntentType.GET_RECOMMENDATIONS
            else -> IntentType.UNKNOWN
        }
        
        // Извлечение заголовка и описания для создания задачи
        var title: String? = null
        var description: String? = null
        
        if (type == IntentType.CREATE_TASK) {
            // Паттерны: "Создай задачу: заголовок, приоритет X" или "Создай задачу: заголовок"
            val colonIndex = question.indexOf(':')
            if (colonIndex > 0) {
                val afterColon = question.substring(colonIndex + 1).trim()
                // Ищем приоритет в конце строки
                val priorityPattern = Regex("(?:,|\\s+)(?:приоритет|priority)\\s+(low|medium|high|urgent|низк|средн|высок|срочн)", RegexOption.IGNORE_CASE)
                val priorityMatch = priorityPattern.find(afterColon)
                
                if (priorityMatch != null) {
                    // Есть приоритет - извлекаем заголовок до приоритета
                    val beforePriority = afterColon.substring(0, priorityMatch.range.first).trim()
                    title = beforePriority.split(",").firstOrNull()?.trim()?.takeIf { it.isNotBlank() }
                    // Описание - это всё между заголовком и приоритетом
                    val afterTitle = beforePriority.split(",", limit = 2)
                    if (afterTitle.size > 1) {
                        description = afterTitle[1].trim().takeIf { it.isNotBlank() }
                    }
                } else {
                    // Нет явного приоритета - всё после двоеточия это заголовок/описание
                    val parts = afterColon.split(",", limit = 2)
                    title = parts[0].trim().takeIf { it.isNotBlank() }
                    if (parts.size > 1) {
                        description = parts[1].trim().takeIf { it.isNotBlank() }
                    }
                }
            } else {
                // Нет двоеточия - удаляем команду и берём остальное как заголовок
                title = question.replace(Regex("(создай|добавь|новая задача|задачу)", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("(?:приоритет|priority)\\s+(low|medium|high|urgent|низк|средн|высок|срочн)", RegexOption.IGNORE_CASE), "")
                    .trim()
                    .takeIf { it.isNotBlank() }
            }
            
            // Если заголовок пустой, используем дефолтное значение
            if (title.isNullOrBlank()) {
                title = "Новая задача"
            }
        }
        
        return TaskIntent(
            type = type,
            priority = priority,
            title = title,
            description = description,
            needRecommendations = needRecommendations
        )
    }
    
    /**
     * Извлекает JSON из ответа LLM (может быть обернут в markdown)
     */
    private fun extractJsonFromResponse(content: String): String {
        // Убираем markdown code blocks если есть
        var json = content.trim()
        if (json.startsWith("```")) {
            json = json.substringAfter("```")
            if (json.contains("\n")) {
                json = json.substringAfter("\n")
            }
            json = json.substringBeforeLast("```").trim()
        }
        
        // Ищем JSON объект
        val start = json.indexOf('{')
        val end = json.lastIndexOf('}')
        if (start >= 0 && end > start) {
            return json.substring(start, end + 1)
        }
        
        return json
    }
    
    /**
     * Получает задачи по приоритету
     */
    private suspend fun getTasksByPriority(priority: String?, session: SessionContext = SessionContext()): List<Ticket> {
        if (priority == null) return getAllTasks(session)
        
        val result = toolExecutor.execute(
            ToolCall("crm_query", mapOf(
                "action" to "get_tickets_by_priority",
                "priority" to priority
            )),
            session
        )
        
        return when (result) {
            is ToolResult.Success -> {
                if (result.data.contains("No tickets found")) {
                    emptyList()
                } else {
                    try {
                        json.decodeFromString<List<Ticket>>(result.data)
                    } catch (e: Exception) {
                        println("[WARN] Не удалось распарсить задачи: ${e.message}")
                        emptyList()
                    }
                }
            }
            is ToolResult.Error -> {
                println("[ERROR] Ошибка получения задач: ${result.message}")
                emptyList()
            }
        }
    }
    
    /**
     * Получает все задачи
     */
    private suspend fun getAllTasks(session: SessionContext = SessionContext()): List<Ticket> {
        val result = toolExecutor.execute(
            ToolCall("crm_query", mapOf("action" to "list_all")),
            session
        )
        
        return when (result) {
            is ToolResult.Success -> {
                try {
                    val jsonElement = json.parseToJsonElement(result.data)
                    val ticketsArray = jsonElement.jsonObject["tickets"]?.jsonArray
                    if (ticketsArray != null) {
                        ticketsArray.mapNotNull { ticketElement ->
                            try {
                                json.decodeFromString<Ticket>(ticketElement.toString())
                            } catch (e: Exception) {
                                println("[WARN] Не удалось распарсить задачу: ${e.message}")
                                null
                            }
                        }
                    } else {
                        emptyList()
                    }
                } catch (e: Exception) {
                    println("[WARN] Не удалось распарсить все задачи: ${e.message}")
                    emptyList()
                }
            }
            is ToolResult.Error -> {
                println("[ERROR] Ошибка получения всех задач: ${result.message}")
                emptyList()
            }
        }
    }
    
    /**
     * Создает новую задачу
     */
    private suspend fun createTask(
        title: String,
        description: String,
        priority: String,
        userId: String,
        session: SessionContext = SessionContext()
    ): Ticket {
        val result = toolExecutor.execute(
            ToolCall("crm_query", mapOf(
                "action" to "create_task",
                "title" to title,
                "description" to description,
                "priority" to priority,
                "userId" to userId
            )),
            session
        )
        
        return when (result) {
            is ToolResult.Success -> {
                try {
                    json.decodeFromString<Ticket>(result.data)
                } catch (e: Exception) {
                    throw RuntimeException("Не удалось распарсить созданную задачу: ${e.message}", e)
                }
            }
            is ToolResult.Error -> {
                throw RuntimeException("Ошибка создания задачи: ${result.message}")
            }
        }
    }
    
    /**
     * Получает контекст проекта через RAG
     */
    private suspend fun getProjectContext(question: String, session: SessionContext): String {
        val result = toolExecutor.execute(
            ToolCall("semantic_search", mapOf("query" to question)),
            session
        )
        
        return when (result) {
            is ToolResult.Success -> {
                if (result.data.contains("No relevant documents found", ignoreCase = true)) {
                    ""
                } else {
                    result.data
                }
            }
            is ToolResult.Error -> ""
        }
    }
    
    /**
     * Получает рекомендации по приоритетам на основе анализа задач и контекста проекта
     */
    private suspend fun getRecommendations(
        tasks: List<Ticket>,
        projectContext: String,
        originalQuestion: String
    ): String {
        if (tasks.isEmpty()) {
            return "Нет задач для анализа."
        }
        
        val tasksInfo = tasks.joinToString("\n") { task ->
            "- [${task.status}] ${task.title} (приоритет: ${task.priority}, создана: ${task.createdAt})"
        }
        
        val systemPrompt = """
            |Ты - помощник по управлению задачами проекта. Проанализируй список задач и контекст проекта,
            |чтобы дать рекомендации по приоритетам и порядку выполнения.
            |
            |Учитывай:
            |1. Приоритет задач (urgent > high > medium > low)
            |2. Статус задач (open > in_progress > resolved)
            |3. Дату создания (более старые задачи могут быть важнее)
            |4. Контекст проекта (актуальные проблемы, архитектура)
            |5. Зависимости между задачами (если видны в описаниях)
            |
            |Дай структурированные рекомендации с обоснованием.
        """.trimMargin()
        
        val userMessage = buildString {
            append("Оригинальный запрос: $originalQuestion\n\n")
            append("Список задач:\n$tasksInfo\n\n")
            if (projectContext.isNotBlank()) {
                append("Контекст проекта:\n$projectContext\n\n")
            }
            append("Проанализируй задачи и дай рекомендации: что делать в первую очередь и почему.")
        }
        
        val messages = listOf(
            ChatMessageRequest("system", systemPrompt),
            ChatMessageRequest("user", userMessage)
        )
        
        val response = llmClient.send(messages)
        return response.choices.firstOrNull()?.message?.content
            ?: "Не удалось получить рекомендации."
    }
    
    /**
     * Форматирует список задач
     */
    private fun formatTasks(tasks: List<Ticket>, priority: String?): String {
        if (tasks.isEmpty()) {
            val priorityText = priority?.let { " с приоритетом $it" } ?: ""
            return "Задачи$priorityText не найдены."
        }
        
        val priorityText = priority?.let { " (приоритет: $it)" } ?: ""
        val header = "Найдено задач: ${tasks.size}$priorityText\n\n"
        
        val tasksText = tasks.joinToString("\n\n") { task ->
            formatTask(task)
        }
        
        return header + tasksText
    }
    
    /**
     * Форматирует список задач с рекомендациями
     */
    private fun formatTasksWithRecommendations(
        tasks: List<Ticket>,
        priority: String?,
        recommendations: String
    ): String {
        val tasksText = formatTasks(tasks, priority)
        return "$tasksText\n\n---\n\n**Рекомендации:**\n\n$recommendations"
    }
    
    /**
     * Форматирует одну задачу
     */
    private fun formatTask(task: Ticket): String {
        return buildString {
            append("**${task.title}**\n")
            append("ID: ${task.id}\n")
            append("Статус: ${task.status}\n")
            append("Приоритет: ${task.priority}\n")
            append("Описание: ${task.description}\n")
            if (task.tags.isNotEmpty()) {
                append("Теги: ${task.tags.joinToString(", ")}\n")
            }
            append("Создана: ${task.createdAt}")
        }
    }
    
    /**
     * Получает ID пользователя по умолчанию
     */
    private suspend fun getDefaultUserId(session: SessionContext = SessionContext()): String {
        val result = toolExecutor.execute(
            ToolCall("crm_query", mapOf("action" to "list_all")),
            session
        )
        
        return when (result) {
            is ToolResult.Success -> {
                try {
                    val jsonElement = json.parseToJsonElement(result.data)
                    val usersArray = jsonElement.jsonObject["users"]?.jsonArray
                    if (usersArray != null && usersArray.isNotEmpty()) {
                        val firstUser = usersArray.first().jsonObject
                        firstUser["id"]?.toString()?.trim('"') ?: "user1"
                    } else {
                        "user1"
                    }
                } catch (e: Exception) {
                    "user1"
                }
            }
            is ToolResult.Error -> "user1"
        }
    }
}

/**
 * Тип намерения пользователя
 */
enum class IntentType {
    SHOW_TASKS,
    CREATE_TASK,
    GET_RECOMMENDATIONS,
    UNKNOWN
}

/**
 * Намерение пользователя, извлеченное из запроса
 */
data class TaskIntent(
    val type: IntentType,
    val priority: String? = null,
    val title: String? = null,
    val description: String? = null,
    val userId: String? = null,
    val needRecommendations: Boolean = false
)

