package com.example.aiadvent.mcp.core

sealed class ToolResult {
    data class Success(val data: String) : ToolResult()
    data class Error(val message: String) : ToolResult()
    
    fun isSuccess(): Boolean = this is Success
    fun isError(): Boolean = this is Error
}

