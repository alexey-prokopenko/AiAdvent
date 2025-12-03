package com.example.aiadvent.mcp

import com.example.aiadvent.mcp.crm.CrmRepository
import com.example.aiadvent.mcp.support.ProductSupportService
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.BeforeEach
import java.io.File
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Простые тесты для проверки работы мини-сервиса поддержки
 * 
 * Для запуска:
 * ./gradlew :mcp-server:test --tests "com.example.aiadvent.mcp.ProductSupportTest"
 */
class ProductSupportTest {
    
    private lateinit var crmRepository: CrmRepository
    
    @BeforeEach
    fun setup() {
        // Используем тестовые данные из data/crm_data.json
        val crmDataFile = File("mcp-server/data/crm_data.json")
        if (!crmDataFile.exists()) {
            throw IllegalStateException("CRM data file not found: ${crmDataFile.absolutePath}")
        }
        crmRepository = CrmRepository(crmDataFile)
    }
    
    @Test
    fun `test CRM repository loads data`() {
        val data = crmRepository.getData()
        assertNotNull(data, "CRM data should be loaded")
        assertTrue(data.users.isNotEmpty(), "Should have users")
        assertTrue(data.tickets.isNotEmpty(), "Should have tickets")
        
        println("✓ CRM data loaded: ${data.users.size} users, ${data.tickets.size} tickets")
    }
    
    @Test
    fun `test CRM repository can find user`() {
        val user = crmRepository.getUser("user1")
        assertNotNull(user, "Should find user1")
        assertTrue(user.email.contains("@"), "User should have email")
        
        println("✓ Found user: ${user.name} (${user.email})")
    }
    
    @Test
    fun `test CRM repository can find ticket`() {
        val ticket = crmRepository.getTicket("ticket1")
        assertNotNull(ticket, "Should find ticket1")
        assertTrue(ticket.title.isNotEmpty(), "Ticket should have title")
        
        println("✓ Found ticket: ${ticket.title} (${ticket.status})")
    }
    
    @Test
    fun `test CRM repository can search tickets`() {
        val tickets = crmRepository.searchTickets("авторизация")
        assertTrue(tickets.isNotEmpty(), "Should find tickets about авторизация")
        
        println("✓ Found ${tickets.size} tickets about авторизация:")
        tickets.forEach { ticket ->
            println("  - ${ticket.title} (${ticket.id})")
        }
    }
    
    @Test
    fun `test CRM repository can get user tickets`() {
        val tickets = crmRepository.getTicketsByUser("user1")
        assertTrue(tickets.isNotEmpty(), "User1 should have tickets")
        
        println("✓ User1 has ${tickets.size} tickets:")
        tickets.forEach { ticket ->
            println("  - ${ticket.title} (${ticket.status})")
        }
    }
}

