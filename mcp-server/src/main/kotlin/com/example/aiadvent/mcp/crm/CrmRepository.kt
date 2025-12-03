package com.example.aiadvent.mcp.crm

import kotlinx.serialization.json.Json
import java.io.File

class CrmRepository(private val dataFile: File) {
    private val json = Json { 
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    
    private var data: CrmData = CrmData()
    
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
}

