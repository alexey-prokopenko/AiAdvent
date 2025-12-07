package com.example.aiadvent.mcp.service

import com.example.aiadvent.mcp.core.*
import com.example.aiadvent.mcp.crm.CrmRepository
import com.example.aiadvent.mcp.crm.CrmTool
import com.example.aiadvent.mcp.llm.LlmClient
import com.example.aiadvent.mcp.mcp.GitBranchTool
import com.example.aiadvent.mcp.mcp.GitHubTool
import com.example.aiadvent.mcp.rag.*
import com.example.aiadvent.mcp.repository.RepositoryAnalysisService
import com.example.aiadvent.mcp.support.ProductSupportService
import com.example.aiadvent.mcp.tasks.TaskAssistantService
import java.io.File

data class InitializedServices(
    val ollamaClient: OllamaClient,
    val vectorDb: VectorDb,
    val documentIndexer: DocumentIndexer,
    val registry: ToolRegistry,
    val toolExecutor: ToolExecutor,
    val llmClient: LlmClient,
    val crmRepository: CrmRepository,
    val supportService: ProductSupportService,
    val taskAssistantService: TaskAssistantService,
    val repositoryAnalysisService: RepositoryAnalysisService
) {
    fun close() {
        ollamaClient.close()
        llmClient.close()
    }
}

object ServiceInitializer {
    fun initialize(apiKey: String, crmDataPath: String? = null): InitializedServices {
        // 1. Инициализация компонентов
        val ollamaClient = OllamaClient()
        val vectorDb: VectorDb = SimpleVectorDb()
        val documentIndexer = DocumentIndexer(ollamaClient, vectorDb)
        
        // 2. Инициализация CRM
        val crmDataFile = if (crmDataPath != null) {
            File(crmDataPath)
        } else {
            // По умолчанию ищем в data/crm_data.json относительно текущей директории или mcp-server
            val currentDir = File(System.getProperty("user.dir"))
            val crmFile = if (currentDir.name == "mcp-server") {
                File(currentDir, "data/crm_data.json")
            } else {
                File(currentDir, "mcp-server/data/crm_data.json")
            }
            // Если не найден, пробуем относительно корня проекта
            if (!crmFile.exists() && currentDir.name != "mcp-server") {
                File(currentDir.parentFile, "mcp-server/data/crm_data.json")
            } else {
                crmFile
            }
        }
        
        println("[DEBUG] CRM файл: ${crmDataFile.absolutePath}, существует: ${crmDataFile.exists()}")
        val crmRepository = CrmRepository(crmDataFile)
        
        // Проверяем, что данные загружены
        val crmData = crmRepository.getData()
        println("[DEBUG] CRM данные загружены: ${crmData.users.size} пользователей, ${crmData.tickets.size} тикетов")
        
        // 3. Регистрация инструментов
        val registry: ToolRegistry = DefaultToolRegistry()
        val ragTool = RagSearchTool(vectorDb, ollamaClient)
        val gitBranchTool = GitBranchTool()
        val githubTool = GitHubTool()
        val crmTool = CrmTool(crmRepository)
        
        registry.register(ragTool)
        registry.register(gitBranchTool)
        registry.register(githubTool)
        registry.register(crmTool)
        
        // 4. Инициализация исполнителей
        val toolExecutor = ToolExecutor(registry)
        val llmClient = LlmClient(apiKey)
        
        // 5. Инициализация сервиса поддержки
        val supportService = ProductSupportService(toolExecutor, llmClient, crmRepository)
        
        // 6. Инициализация сервиса управления задачами
        val taskAssistantService = TaskAssistantService(toolExecutor, llmClient)
        
        // 7. Инициализация сервиса анализа репозиториев
        val repositoryAnalysisService = RepositoryAnalysisService(toolExecutor, llmClient)
        
        return InitializedServices(
            ollamaClient = ollamaClient,
            vectorDb = vectorDb,
            documentIndexer = documentIndexer,
            registry = registry,
            toolExecutor = toolExecutor,
            llmClient = llmClient,
            crmRepository = crmRepository,
            supportService = supportService,
            taskAssistantService = taskAssistantService,
            repositoryAnalysisService = repositoryAnalysisService
        )
    }
}

