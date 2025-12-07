package com.example.aiadvent.mcp

import com.example.aiadvent.mcp.config.AppConfig
import com.example.aiadvent.mcp.core.ProjectContext
import com.example.aiadvent.mcp.help.HelpCommandHandler
import com.example.aiadvent.mcp.service.*
import kotlinx.coroutines.runBlocking
import java.io.Console

fun main(args: Array<String>) {
    println("Запуск MCP сервера...")
    
    try {
        val config = AppConfig.fromEnvironment(args)
        
        // Неинтерактивный режим
        if (config.helpCommand != null) {
            runBlocking {
                processSingleCommand(config)
            }
            return
        }
        
        // Интерактивный режим
        runBlocking {
            runInteractiveMode(config)
        }
    } catch (e: IllegalArgumentException) {
        System.err.println("Ошибка конфигурации: ${e.message}")
        System.exit(1)
    } catch (e: Exception) {
        System.err.println("Ошибка: ${e.message}")
        e.printStackTrace()
        System.exit(1)
    }
}

suspend fun runInteractiveMode(config: AppConfig) {
    val services = ServiceInitializer.initialize(config.apiKey)
    
    try {
        // Регистрация инструментов
        println("Инструменты зарегистрированы:")
        services.registry.all().forEach { println("  - ${it.name}: ${it.description}") }
        
        // Разрешение проекта (клонирование GitHub или использование локального пути)
        val projectContext = resolveProject(config, services.toolExecutor)
        
        // Индексация документации
        ProjectIndexer.indexProject(services.documentIndexer, projectContext.root)
        println("Всего индексировано чанков: ${services.vectorDb.size()}")
        
        // Инициализация обработчика команд
        val sessionContext = projectContext.toSessionContext()
        val helpHandler = HelpCommandHandler(services.toolExecutor, services.llmClient)
        val supportService = services.supportService
        val taskAssistantService = services.taskAssistantService
        val repositoryAnalysisService = services.repositoryAnalysisService
        
        // Запуск интерактивного цикла
        printWelcomeMessage(projectContext.root.absolutePath)
        
        val console = System.console()
        if (console == null) {
            CommandProcessor.runInteractiveLoop(
                System.`in`.bufferedReader(),
                helpHandler,
                supportService,
                taskAssistantService,
                repositoryAnalysisService,
                sessionContext
            )
        } else {
            CommandProcessor.runConsoleLoop(
                console,
                helpHandler,
                supportService,
                taskAssistantService,
                repositoryAnalysisService,
                sessionContext
            )
        }
        
        println("\nMCP сервер остановлен.")
    } finally {
        services.close()
    }
}

suspend fun processSingleCommand(config: AppConfig) {
    val services = ServiceInitializer.initialize(config.apiKey)
    
    try {
        // Разрешение проекта
        val projectContext = resolveProject(config, services.toolExecutor)
        
        // Индексация
        ProjectIndexer.indexProject(services.documentIndexer, projectContext.root)
        
        // Обработка команды
        val sessionContext = projectContext.toSessionContext()
        val helpHandler = HelpCommandHandler(services.toolExecutor, services.llmClient)
        
        println("Обработка запроса: ${config.helpCommand}\n")
        val answer = helpHandler.handleHelpCommand(config.helpCommand!!, sessionContext)
        println(answer)
    } finally {
        services.close()
    }
}

suspend fun resolveProject(config: AppConfig, toolExecutor: com.example.aiadvent.mcp.core.ToolExecutor): ProjectContext {
    return if (config.githubRepo != null) {
        val projectRoot = GitHubProjectResolver.resolveGitHubProject(config.githubRepo, toolExecutor)
        ProjectContext(root = projectRoot, githubRepo = config.githubRepo)
    } else {
        ProjectContext.resolve(config)
    }
}

fun printWelcomeMessage(projectPath: String) {
    println("\n" + "=".repeat(60))
    println("MCP сервер готов к работе!")
    println("Проект: $projectPath")
    println("Введите '/help <вопрос>' для получения справки о проекте")
    println("Введите '/support <вопрос>' для вопросов о продукте (RAG + CRM)")
    println("Введите '/analyze <repo>' для анализа GitHub репозитория")
    println("Введите запрос о задачах для управления задачами")
    println("Введите 'exit' для выхода")
    println("=".repeat(60) + "\n")
}


