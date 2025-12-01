package com.example.aiadvent.mcp.core

class ToolExecutor(
    private val registry: ToolRegistry,
    private val interceptors: List<ToolInterceptor> = emptyList()
) {
    suspend fun execute(call: ToolCall, session: SessionContext): ToolResult {
        val tool = registry.find(call.name)
            ?: return ToolResult.Error("Unknown tool: ${call.name}")

        val baseContext = ToolContext(call.args, session)

        // -> Пайплайн как в Ktor
        val chain: suspend (ToolContext) -> ToolResult = interceptors.foldRight(
            { ctx: ToolContext -> tool.execute(ctx) }
        ) { interceptor, next ->
            { ctx -> interceptor.intercept(ctx, next) }
        }

        return chain(baseContext)
    }
}

