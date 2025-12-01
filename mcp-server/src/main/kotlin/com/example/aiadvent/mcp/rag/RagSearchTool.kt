package com.example.aiadvent.mcp.rag

import com.example.aiadvent.mcp.core.Tool
import com.example.aiadvent.mcp.core.ToolContext
import com.example.aiadvent.mcp.core.ToolResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RagSearchTool(
    private val db: VectorDb,
    private val ollamaClient: OllamaClient
) : Tool {
    override val name = "semantic_search"
    override val description = "Semantic vector search in project documentation"
    override val parameters = mapOf("query" to "string")
    
    override suspend fun execute(ctx: ToolContext): ToolResult = withContext(Dispatchers.IO) {
        try {
            val query = ctx.args["query"] as? String
                ?: return@withContext ToolResult.Error("Missing required parameter: query")
            
            val queryEmbedding = ollamaClient.embed(query)
            val results = db.search(queryEmbedding, topK = 5)
            
            if (results.isEmpty()) {
                return@withContext ToolResult.Success("No relevant documents found")
            }
            
            val response = results.joinToString("\n\n---\n\n") { result ->
                val source = result.embedding.documentId ?: "unknown"
                "[Source: $source, Similarity: ${String.format("%.3f", result.similarity)}]\n${result.embedding.text}"
            }
            
            ToolResult.Success(response)
        } catch (e: Exception) {
            ToolResult.Error("Search failed: ${e.message}")
        }
    }
}

