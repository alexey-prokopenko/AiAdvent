package com.example.aiadvent.mcp.mcp

import com.example.aiadvent.mcp.core.Tool
import com.example.aiadvent.mcp.core.ToolType

abstract class McpTool : Tool {
    override val name: String
        get() = javaClass.simpleName.replace("Tool", "").lowercase()
}

