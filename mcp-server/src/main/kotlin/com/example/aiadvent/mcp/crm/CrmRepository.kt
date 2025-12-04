package com.example.aiadvent.mcp.crm

import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.util.UUID

class CrmRepository(private val dataFile: File) {
    private val json = Json { 
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }
    
    @Volatile
    private var data: CrmData = CrmData()
    
    private val lock = Any()
    
    init {
        loadData()
    }
    
    fun loadData() {
        if (dataFile.exists() && dataFile.isFile) {
            try {
                val content = dataFile.readText(Charsets.UTF_8)
                data = json.decodeFromString<CrmData>(content)
            } catch (e: Exception) {
                System.err.println("Ошибка загрузки CRM данных: ${e.message}")
                data = CrmData()
            }
        }
    }
    
    fun getUser(userId: String): User? {
        return data.users.find { it.id == userId }
    }
    
    fun getUserByEmail(email: String): User? {
        return data.users.find { it.email.equals(email, ignoreCase = true) }
    }
    
    fun getTicket(ticketId: String): Ticket? {
        return data.tickets.find { it.id == ticketId }
    }
    
    fun getTicketsByUser(userId: String): List<Ticket> {
        return data.tickets.filter { it.userId == userId }
    }
    
    fun searchTickets(query: String): List<Ticket> {
        val lowerQuery = query.lowercase()
        return data.tickets.filter { ticket ->
            ticket.title.lowercase().contains(lowerQuery) ||
            ticket.description.lowercase().contains(lowerQuery) ||
            ticket.tags.any { it.lowercase().contains(lowerQuery) }
        }
    }
    
    fun getTicketsByStatus(status: String): List<Ticket> {
        return data.tickets.filter { it.status.equals(status, ignoreCase = true) }
    }
    
    fun getAllTickets(): List<Ticket> {
        return data.tickets
    }
    
    fun getAllUsers(): List<User> {
        return data.users
    }
    
    fun getData(): CrmData {
        return data
    }
    
    /**
     * Создает новую задачу (тикет)
     * @param title Заголовок задачи
     * @param description Описание задачи
     * @param priority Приоритет (low, medium, high, urgent)
     * @param userId ID пользователя
     * @param tags Список тегов (опционально)
     * @return Созданная задача
     */
    fun createTicket(
        title: String,
        description: String,
        priority: String = "medium",
        userId: String,
        tags: List<String> = emptyList()
    ): Ticket {
        synchronized(lock) {
            val now = Instant.now().toString()
            val ticketId = generateTicketId()
            
            val ticket = Ticket(
                id = ticketId,
                userId = userId,
                title = title,
                description = description,
                status = "open",
                priority = priority.lowercase(),
                createdAt = now,
                updatedAt = now,
                tags = tags,
                comments = emptyList()
            )
            
            data = data.copy(
                tickets = data.tickets + ticket
            )
            
            saveData()
            return ticket
        }
    }
    
    /**
     * Сохраняет данные в JSON файл
     */
    fun saveData() {
        synchronized(lock) {
            try {
                // Создаем директорию, если её нет
                dataFile.parentFile?.mkdirs()
                
                // Записываем данные в файл
                val jsonString = json.encodeToString(
                    kotlinx.serialization.serializer<CrmData>(),
                    data
                )
                dataFile.writeText(jsonString, Charsets.UTF_8)
            } catch (e: Exception) {
                System.err.println("Ошибка сохранения CRM данных: ${e.message}")
                throw RuntimeException("Не удалось сохранить данные: ${e.message}", e)
            }
        }
    }
    
    /**
     * Генерирует уникальный ID для задачи
     */
    private fun generateTicketId(): String {
        // Используем UUID для генерации уникального ID
        // Формат: ticket-{uuid}
        return "ticket-${UUID.randomUUID().toString().take(8)}"
    }
    
    /**
     * Получает задачи по приоритету
     */
    fun getTicketsByPriority(priority: String): List<Ticket> {
        return data.tickets.filter { 
            it.priority.equals(priority, ignoreCase = true) 
        }
    }
}

