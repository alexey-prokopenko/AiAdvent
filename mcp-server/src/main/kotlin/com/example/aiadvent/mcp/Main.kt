package com.example.aiadvent.mcp

import com.example.aiadvent.mcp.config.AppConfig
import com.example.aiadvent.mcp.core.ProjectContext
import com.example.aiadvent.mcp.core.SessionContext
import com.example.aiadvent.mcp.help.HelpCommandHandler
import com.example.aiadvent.mcp.service.CommandProcessor
import com.example.aiadvent.mcp.service.GitHubProjectResolver
import com.example.aiadvent.mcp.service.PrReviewService
import com.example.aiadvent.mcp.service.ProjectIndexer
import com.example.aiadvent.mcp.service.ServiceInitializer
import kotlinx.coroutines.runBlocking
import java.io.Console

fun main(args: Array<String>) {
    println("Запуск MCP сервера...")
    
    try {
        val config = AppConfig.fromEnvironment(args)
        
        // Режим PR review
        if (config.prReview != null) {
            runBlocking {
                processPrReview(config)
            }
            return
        }
        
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
        val reviewService = PrReviewService(services.toolExecutor, services.llmClient)
        
        // Запуск интерактивного цикла
        printWelcomeMessage(projectContext.root.absolutePath)
        
        val console = System.console()
        if (console == null) {
            CommandProcessor.runInteractiveLoop(
                System.`in`.bufferedReader(),
                helpHandler,
                sessionContext,
                reviewService
            )
        } else {
            CommandProcessor.runConsoleLoop(console, helpHandler, sessionContext, reviewService)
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

suspend fun processPrReview(config: AppConfig) {
    val prReview = config.prReview ?: return
    
    val services = ServiceInitializer.initialize(config.apiKey)
    
    try {
        // Разрешение проекта (используем текущий проект)
        val projectContext = if (config.projectPath != null) {
            ProjectContext.resolve(config)
        } else {
            // Используем текущую директорию как проект (в GitHub Actions это корень репозитория)
            val currentDir = java.io.File(System.getProperty("user.dir"))
            // Если мы в mcp-server, поднимаемся на уровень выше
            val projectRoot = if (currentDir.name == "mcp-server") {
                currentDir.parentFile
            } else {
                currentDir
            }
            ProjectContext(root = projectRoot, githubRepo = "${prReview.owner}/${prReview.repo}")
        }
        
        // Индексация документации
        ProjectIndexer.indexProject(services.documentIndexer, projectContext.root)
        println("Индексация документации завершена. Всего чанков: ${services.vectorDb.size()}")
        
        // Создание сессии
        val sessionContext = projectContext.toSessionContext()
        
        // Генерация ревью
        val reviewService = PrReviewService(services.toolExecutor, services.llmClient)
        
        println("\n" + "=".repeat(80))
        println("Анализ Pull Request: ${prReview.owner}/${prReview.repo}#${prReview.prNumber}")
        println("=".repeat(80) + "\n")
        
        val review = reviewService.reviewPullRequest(
            owner = prReview.owner,
            repo = prReview.repo,
            prNumber = prReview.prNumber,
            githubToken = prReview.githubToken,
            session = sessionContext
        )
        
        println("\n" + "=".repeat(80))
        println("РЕВЬЮ PULL REQUEST")
        println("=".repeat(80))
        println(review)
        println("=".repeat(80) + "\n")
        
    } catch (e: Exception) {
        System.err.println("Ошибка при обработке PR review: ${e.message}")
        e.printStackTrace()
        System.exit(1)
    } finally {
        services.close()
    }
}

fun printWelcomeMessage(projectPath: String) {
    println("\n" + "=".repeat(60))
    println("MCP сервер готов к работе!")
    println("Проект: $projectPath")
    println("Доступные команды:")
    println("  /help <вопрос> - получить справку о проекте")
    println("  start review <owner> <repo> <pr-number> - запустить ревью PR")
    println("  start review <owner>/<repo>#<pr-number> - запустить ревью PR (короткий формат)")
    println("  exit - выйти")
    println("=".repeat(60) + "\n")
}


