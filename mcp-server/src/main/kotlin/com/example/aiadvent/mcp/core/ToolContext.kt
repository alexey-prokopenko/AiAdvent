package com.example.aiadvent.mcp.core

data class ToolContext(
    val args: Map<String, Any>,
    val session: SessionContext
)

data class SessionContext(
    val sessionId: String = "default",
    val metadata: Map<String, Any> = emptyMap()
)

