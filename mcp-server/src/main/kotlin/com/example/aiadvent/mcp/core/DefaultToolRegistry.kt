package com.example.aiadvent.mcp.core

class DefaultToolRegistry : ToolRegistry {
    private val tools = mutableMapOf<String, Tool>()
    
    override fun register(tool: Tool) {
        tools[tool.name] = tool
    }
    
    override fun find(name: String): Tool? = tools[name]
    
    override fun all(): List<Tool> = tools.values.toList()
}

