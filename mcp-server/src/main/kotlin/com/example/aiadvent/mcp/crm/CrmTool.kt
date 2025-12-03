package com.example.aiadvent.mcp.crm

import com.example.aiadvent.mcp.core.Tool
import com.example.aiadvent.mcp.core.ToolContext
import com.example.aiadvent.mcp.core.ToolResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

class CrmTool(
    private val crmRepository: CrmRepository
) : Tool {
    override val name = "crm_query"
    override val description = "Query CRM data: users, tickets, search tickets by query or user ID"
    override val parameters = mapOf(
        "action" to "string (get_user, get_ticket, search_tickets, get_user_tickets, get_tickets_by_status, list_all)",
        "userId" to "string (optional, for get_user, get_user_tickets)",
        "ticketId" to "string (optional, for get_ticket)",
        "query" to "string (optional, for search_tickets)",
        "status" to "string (optional, for get_tickets_by_status)"
    )
    
    private val json = Json { 
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }
    
    override suspend fun execute(ctx: ToolContext): ToolResult = withContext(Dispatchers.IO) {
        try {
            val action = ctx.args["action"] as? String
                ?: return@withContext ToolResult.Error("Missing required parameter: action")
            
            when (action) {
                "get_user" -> {
                    val userId = ctx.args["userId"] as? String
                        ?: return@withContext ToolResult.Error("Missing required parameter: userId for get_user")
                    val user = crmRepository.getUser(userId)
                    if (user != null) {
                        ToolResult.Success(json.encodeToString(user))
                    } else {
                        ToolResult.Success("User not found: $userId")
                    }
                }
                
                "get_ticket" -> {
                    val ticketId = ctx.args["ticketId"] as? String
                        ?: return@withContext ToolResult.Error("Missing required parameter: ticketId for get_ticket")
                    val ticket = crmRepository.getTicket(ticketId)
                    if (ticket != null) {
                        ToolResult.Success(json.encodeToString(ticket))
                    } else {
                        ToolResult.Success("Ticket not found: $ticketId")
                    }
                }
                
                "search_tickets" -> {
                    val query = ctx.args["query"] as? String
                        ?: return@withContext ToolResult.Error("Missing required parameter: query for search_tickets")
                    val tickets = crmRepository.searchTickets(query)
                    if (tickets.isEmpty()) {
                        ToolResult.Success("No tickets found matching query: $query")
                    } else {
                        ToolResult.Success(json.encodeToString(tickets))
                    }
                }
                
                "get_user_tickets" -> {
                    val userId = ctx.args["userId"] as? String
                        ?: return@withContext ToolResult.Error("Missing required parameter: userId for get_user_tickets")
                    val tickets = crmRepository.getTicketsByUser(userId)
                    if (tickets.isEmpty()) {
                        ToolResult.Success("No tickets found for user: $userId")
                    } else {
                        ToolResult.Success(json.encodeToString(tickets))
                    }
                }
                
                "get_tickets_by_status" -> {
                    val status = ctx.args["status"] as? String
                        ?: return@withContext ToolResult.Error("Missing required parameter: status for get_tickets_by_status")
                    val tickets = crmRepository.getTicketsByStatus(status)
                    if (tickets.isEmpty()) {
                        ToolResult.Success("No tickets found with status: $status")
                    } else {
                        ToolResult.Success(json.encodeToString(tickets))
                    }
                }
                
                "list_all" -> {
                    val data = crmRepository.getData()
                    ToolResult.Success(json.encodeToString(data))
                }
                
                else -> {
                    ToolResult.Error("Unknown action: $action. Available actions: get_user, get_ticket, search_tickets, get_user_tickets, get_tickets_by_status, list_all")
                }
            }
        } catch (e: Exception) {
            ToolResult.Error("CRM query failed: ${e.message}")
        }
    }
}

