package com.example.aiadvent.mcp.crm

import kotlinx.serialization.Serializable

@Serializable
data class User(
    val id: String,
    val email: String,
    val name: String,
    val plan: String? = null,
    val status: String = "active" // active, inactive, suspended
)

@Serializable
data class Ticket(
    val id: String,
    val userId: String,
    val title: String,
    val description: String,
    val status: String = "open", // open, in_progress, resolved, closed
    val priority: String = "medium", // low, medium, high, urgent
    val createdAt: String,
    val updatedAt: String,
    val tags: List<String> = emptyList(),
    val comments: List<TicketComment> = emptyList()
)

@Serializable
data class TicketComment(
    val id: String,
    val userId: String,
    val text: String,
    val createdAt: String
)

@Serializable
data class CrmData(
    val users: List<User> = emptyList(),
    val tickets: List<Ticket> = emptyList()
)

