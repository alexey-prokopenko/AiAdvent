package com.example.aiadvent.mcp.support

import com.example.aiadvent.mcp.core.SessionContext
import com.example.aiadvent.mcp.core.ToolCall
import com.example.aiadvent.mcp.core.ToolExecutor
import com.example.aiadvent.mcp.core.ToolResult
import com.example.aiadvent.mcp.crm.CrmRepository
import com.example.aiadvent.mcp.llm.ChatMessageRequest
import com.example.aiadvent.mcp.llm.LlmClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Сервис поддержки продукта, объединяющий RAG (документация/FAQ) и CRM (тикеты/пользователи)
 */
class ProductSupportService(
    private val toolExecutor: ToolExecutor,
    private val llmClient: LlmClient,
    private val crmRepository: CrmRepository
) {
    
    /**
     * Отвечает на вопрос пользователя, используя RAG и контекст CRM
     * 
     * @param question Вопрос пользователя
     * @param userId Опциональный ID пользователя для получения контекста его тикетов
     * @param ticketId Опциональный ID тикета для получения контекста конкретного тикета
     * @param session Контекст сессии
     * @return Ответ на вопрос
     */
    suspend fun answerQuestion(
        question: String,
        userId: String? = null,
        ticketId: String? = null,
        session: SessionContext
    ): String = withContext(Dispatchers.IO) {
        try {
            // 1. Получаем релевантную документацию через RAG
            val documentation = getRelevantDocumentation(question, session)
            println("[DEBUG] Документация найдена: ${documentation.isNotEmpty()}, длина: ${documentation.length}")
            
            // 2. Получаем контекст из CRM
            val crmContext = getCrmContext(userId, ticketId, question)
            println("[DEBUG] CRM контекст найден: ${crmContext.isNotEmpty()}, длина: ${crmContext.length}")
            
            // 3. Формируем промпт и получаем ответ от LLM
            val messages = buildMessages(question, documentation, crmContext, userId, ticketId)
            val response = llmClient.send(messages)
            
            response.choices.firstOrNull()?.message?.content
                ?: "Извините, не удалось получить ответ."
        } catch (e: Exception) {
            println("[ERROR] Ошибка при обработке вопроса: ${e.message}")
            e.printStackTrace()
            "Произошла ошибка при обработке вопроса: ${e.message}"
        }
    }
    
    /**
     * Получает релевантную документацию через RAG поиск
     */
    private suspend fun getRelevantDocumentation(question: String, session: SessionContext): String {
        val ragResult = toolExecutor.execute(
            ToolCall("semantic_search", mapOf("query" to question)),
            session
        )
        
        return when (ragResult) {
            is ToolResult.Success -> {
                // Если результат пустой или говорит "No relevant documents found", возвращаем пустую строку
                if (ragResult.data.isBlank() || ragResult.data.contains("No relevant documents found", ignoreCase = true)) {
                    ""
                } else {
                    ragResult.data
                }
            }
            is ToolResult.Error -> {
                // Возвращаем пустую строку вместо сообщения об ошибке, чтобы не путать LLM
                ""
            }
        }
    }
    
    /**
     * Получает контекст из CRM (тикеты, пользователь)
     */
    private suspend fun getCrmContext(userId: String?, ticketId: String?, question: String): String {
        val contextParts = mutableListOf<String>()
        
        // Диагностика: проверяем, загружены ли данные
        val allTickets = crmRepository.getAllTickets()
        val allUsers = crmRepository.getAllUsers()
        println("[DEBUG] CRM: Всего тикетов: ${allTickets.size}, пользователей: ${allUsers.size}")
        
        // Если указан тикет, получаем его информацию
        if (ticketId != null) {
            val ticket = crmRepository.getTicket(ticketId)
            if (ticket != null) {
                val user = crmRepository.getUser(ticket.userId)
                contextParts.add("""
                    |**Контекст тикета:**
                    |ID: ${ticket.id}
                    |Заголовок: ${ticket.title}
                    |Статус: ${ticket.status}
                    |Приоритет: ${ticket.priority}
                    |Описание: ${ticket.description}
                    |Теги: ${ticket.tags.joinToString(", ")}
                    |Пользователь: ${user?.name ?: "Unknown"} (${user?.email ?: "Unknown"})
                    |Комментарии: ${ticket.comments.size}
                """.trimMargin())
            }
        }
        
        // Если указан пользователь, получаем его тикеты
        if (userId != null) {
            val user = crmRepository.getUser(userId)
            if (user != null) {
                contextParts.add("""
                    |**Информация о пользователе:**
                    |ID: ${user.id}
                    |Имя: ${user.name}
                    |Email: ${user.email}
                    |План: ${user.plan ?: "N/A"}
                    |Статус: ${user.status}
                """.trimMargin())
                
                val userTickets = crmRepository.getTicketsByUser(userId)
                if (userTickets.isNotEmpty()) {
                    contextParts.add("""
                        |**Тикеты пользователя (${userTickets.size}):**
                        |${userTickets.take(5).joinToString("\n") { ticket ->
                            "- [${ticket.status}] ${ticket.title} (ID: ${ticket.id})"
                        }}
                    """.trimMargin())
                }
            }
        }
        
        // Поиск релевантных тикетов по вопросу (всегда выполняем, даже без userId/ticketId)
        // Извлекаем ключевые слова из вопроса для более точного поиска
        val keywords = extractKeywords(question)
        println("[DEBUG] CRM: Ключевые слова для поиска: $keywords")
        
        val relevantTickets = keywords.flatMap { keyword ->
            crmRepository.searchTickets(keyword)
        }.distinctBy { it.id }
        
        println("[DEBUG] CRM: Найдено тикетов: ${relevantTickets.size}")
        
        if (relevantTickets.isNotEmpty()) {
            // Ограничиваем до 5 тикетов для контекста
            val ticketsToShow = relevantTickets.take(5)
            contextParts.add("""
                |**Похожие тикеты (найдено ${relevantTickets.size}):**
                |${ticketsToShow.joinToString("\n") { ticket ->
                    "- [${ticket.status}] ${ticket.title}: ${ticket.description.take(150)}... (ID: ${ticket.id})"
                }}
            """.trimMargin())
        } else {
            // Если ничего не найдено, показываем все тикеты для контекста
            println("[DEBUG] CRM: Тикеты не найдены по ключевым словам, показываю все тикеты")
            if (allTickets.isNotEmpty()) {
                contextParts.add("""
                    |**Все доступные тикеты (${allTickets.size}):**
                    |${allTickets.take(5).joinToString("\n") { ticket ->
                        "- [${ticket.status}] ${ticket.title} (ID: ${ticket.id})"
                    }}
                """.trimMargin())
            }
        }
        
        return if (contextParts.isEmpty()) {
            ""
        } else {
            contextParts.joinToString("\n\n")
        }
    }
    
    /**
     * Извлекает ключевые слова из вопроса для поиска тикетов
     */
    private fun extractKeywords(question: String): List<String> {
        val lowerQuestion = question.lowercase()
        val keywords = mutableListOf<String>()
        
        // Список важных слов для поиска
        val importantWords = listOf(
            "авторизация", "авторизац", "вход", "логин", "пароль",
            "oauth", "google", "ошибка", "не работает", "проблема",
            "загрузка", "файл", "файлы", "тариф", "premium", "план"
        )
        
        // Ищем важные слова в вопросе
        importantWords.forEach { word ->
            if (lowerQuestion.contains(word)) {
                keywords.add(word)
            }
        }
        
        // Если ничего не найдено, используем первые несколько слов вопроса
        if (keywords.isEmpty()) {
            keywords.addAll(
                question.lowercase()
                    .split(Regex("\\s+"))
                    .filter { it.length > 3 }
                    .take(3)
            )
        }
        
        return keywords
    }
    
    /**
     * Формирует сообщения для LLM
     */
    private fun buildMessages(
        question: String,
        documentation: String,
        crmContext: String,
        userId: String?,
        ticketId: String?
    ): List<ChatMessageRequest> {
        val systemPrompt = """
            |Ты - эксперт-ассистент технической поддержки продукта. Твоя задача - давать точные, структурированные ответы на вопросы пользователей.
            |
            |ПРАВИЛА ТОЧНОСТИ И СТРУКТУРИРОВАННОСТИ:
            |1. ПРИОРИТЕТ ИСТОЧНИКОВ (в порядке важности):
            |   a) Официальная документация - используй ТОЛЬКО информацию из предоставленной документации
            |   b) Контекст тикетов - используй информацию о похожих проблемах и их решениях
            |   c) Общие знания - только если документация и тикеты не содержат нужной информации
            |
            |2. СТРУКТУРА ОТВЕТА (обязательно):
            |   - Краткий прямой ответ на вопрос (1-2 предложения)
            |   - Детальное объяснение с примерами (если применимо)
            |   - Ссылки на релевантные тикеты (если есть похожие случаи)
            |   - Дополнительные рекомендации (если уместно)
            |
            |3. ТРЕБОВАНИЯ К ТОЧНОСТИ:
            |   - НЕ выдумывай информацию, которой нет в документации или тикетах
            |   - Если не знаешь точного ответа - честно скажи об этом
            |   - Используй точные термины из документации
            |   - Указывай конкретные шаги, если это инструкция
            |
            |4. РАБОТА С ТИКЕТАМИ:
            |   - Если есть похожие тикеты - ОБЯЗАТЕЛЬНО упомяни их ID и статус
            |   - Если проблема решена в похожем тикете - укажи решение
            |   - Если тикет в процессе - предложи связаться с поддержкой
            |   - Учитывай приоритет и статус тикетов при рекомендациях
            |
            |5. СТИЛЬ ОБЩЕНИЯ:
            |   - Профессиональный, но дружелюбный тон
            |   - Четкие формулировки без лишних слов
            |   - Использование списков и структурированного текста
            |   - Ответы на русском языке
            |
            |6. ОБРАБОТКА НЕИЗВЕСТНОЙ ИНФОРМАЦИИ:
            |   - Если документация не предоставлена - используй только тикеты
            |   - Если нет ни документации, ни тикетов - честно сообщи об ограничениях
            |   - Предложи альтернативные способы получения помощи
            |
            |ВАЖНО: Всегда проверяй соответствие ответа предоставленной информации. Точность важнее полноты.
        """.trimMargin()
        
        val userMessage = buildString {
            append("Вопрос пользователя: $question\n\n")
            
            // Всегда добавляем CRM контекст, если он есть
            if (crmContext.isNotEmpty()) {
                append("$crmContext\n\n")
            }
            
            // Добавляем документацию только если она есть
            if (documentation.isNotEmpty()) {
                append("Релевантная документация:\n")
                append(documentation)
                append("\n\n")
            } else {
                append("Примечание: Документация не найдена, используй только контекст тикетов.\n\n")
            }
            
            append("Ответь на вопрос, используя предоставленную информацию. ")
            if (crmContext.isNotEmpty()) {
                append("Обязательно учитывай контекст тикетов и упомяни похожие случаи, если они есть.")
            }
        }
        
        return listOf(
            ChatMessageRequest("system", systemPrompt),
            ChatMessageRequest("user", userMessage)
        )
    }
}

