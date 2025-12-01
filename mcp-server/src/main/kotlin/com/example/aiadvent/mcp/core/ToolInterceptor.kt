package com.example.aiadvent.mcp.core

typealias ToolChain = suspend (ToolContext) -> ToolResult

interface ToolInterceptor {
    suspend fun intercept(ctx: ToolContext, chain: ToolChain): ToolResult
}

