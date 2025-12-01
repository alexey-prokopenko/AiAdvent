package com.example.aiadvent.mcp.core

interface Tool {
    val name: String
    val description: String
    val parameters: Map<String, String>
    suspend fun execute(ctx: ToolContext): ToolResult
}

