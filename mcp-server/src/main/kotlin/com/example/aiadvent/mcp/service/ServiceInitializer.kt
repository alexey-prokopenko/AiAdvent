package com.example.aiadvent.mcp.service

import com.example.aiadvent.mcp.core.*
import com.example.aiadvent.mcp.llm.LlmClient
import com.example.aiadvent.mcp.mcp.GitBranchTool
import com.example.aiadvent.mcp.mcp.GitHubTool
import com.example.aiadvent.mcp.mcp.GitHubPrDiffTool
import com.example.aiadvent.mcp.mcp.GitHubPrFilesTool
import com.example.aiadvent.mcp.rag.*

data class InitializedServices(
    val ollamaClient: OllamaClient,
    val vectorDb: VectorDb,
    val documentIndexer: DocumentIndexer,
    val registry: ToolRegistry,
    val toolExecutor: ToolExecutor,
    val llmClient: LlmClient
) {
    fun close() {
        ollamaClient.close()
        llmClient.close()
    }
}

object ServiceInitializer {
    fun initialize(apiKey: String): InitializedServices {
        // 1. Инициализация компонентов
        val ollamaClient = OllamaClient()
        val vectorDb: VectorDb = SimpleVectorDb()
        val documentIndexer = DocumentIndexer(ollamaClient, vectorDb)
        
        // 2. Регистрация инструментов
        val registry: ToolRegistry = DefaultToolRegistry()
        val ragTool = RagSearchTool(vectorDb, ollamaClient)
        val gitBranchTool = GitBranchTool()
        val githubTool = GitHubTool()
        val githubPrDiffTool = GitHubPrDiffTool()
        val githubPrFilesTool = GitHubPrFilesTool()
        
        registry.register(ragTool)
        registry.register(gitBranchTool)
        registry.register(githubTool)
        registry.register(githubPrDiffTool)
        registry.register(githubPrFilesTool)
        
        // 3. Инициализация исполнителей
        val toolExecutor = ToolExecutor(registry)
        val llmClient = LlmClient(apiKey)
        
        return InitializedServices(
            ollamaClient = ollamaClient,
            vectorDb = vectorDb,
            documentIndexer = documentIndexer,
            registry = registry,
            toolExecutor = toolExecutor,
            llmClient = llmClient
        )
    }
}

