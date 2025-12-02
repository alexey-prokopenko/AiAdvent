package com.example.aiadvent.mcp.service

import com.example.aiadvent.mcp.core.SessionContext
import com.example.aiadvent.mcp.help.HelpCommandHandler
import java.io.BufferedReader

object CommandProcessor {
    private const val DEFAULT_QUESTION = "Что вы хотели бы узнать о проекте?"
    
    fun processCommand(
        input: String,
        helpHandler: HelpCommandHandler,
        sessionContext: SessionContext
    ): CommandResult {
        // Убираем ">" в начале, если есть (из промпта терминала)
        var trimmed = input.trim()
        if (trimmed.startsWith(">")) {
            trimmed = trimmed.removePrefix(">").trim()
        }
        
        if (trimmed.isEmpty()) {
            return CommandResult.Continue
        }
        
        val lowerInput = trimmed.lowercase()
        
        return when {
            lowerInput == "exit" -> CommandResult.Exit
            lowerInput.startsWith("start review") -> {
                parseStartReviewCommand(trimmed)
            }
            trimmed.startsWith("/help") || trimmed.lowercase().startsWith("help ") -> {
                val question = helpHandler.parseHelpCommand(trimmed)
                if (question == null || question == DEFAULT_QUESTION) {
                    CommandResult.AskQuestion(DEFAULT_QUESTION)
                } else {
                    CommandResult.ProcessHelp(question)
                }
            }
            else -> CommandResult.Unknown
        }
    }
    
    private fun parseStartReviewCommand(input: String): CommandResult {
        // Формат: start review <owner> <repo> <pr-number> [github-token]
        // Или: start review <owner>/<repo>#<pr-number> [github-token]
        // Убираем ">" в начале, если есть (из промпта терминала)
        var cleaned = input.trim()
        if (cleaned.startsWith(">")) {
            cleaned = cleaned.removePrefix(">").trim()
        }
        
        val parts = cleaned.split("\\s+".toRegex())
        
        if (parts.size < 3) {
            return CommandResult.InvalidCommand("Использование: start review <owner> <repo> <pr-number> [github-token]\nИли: start review <owner>/<repo>#<pr-number> [github-token]")
        }
        
        // Парсим формат owner/repo#pr-number
        if (parts.size >= 3 && parts[2].contains("/") && parts[2].contains("#")) {
            val repoAndPr = parts[2]
            val repoPrParts = repoAndPr.split("#")
            if (repoPrParts.size == 2) {
                val ownerRepo = repoPrParts[0].split("/")
                if (ownerRepo.size == 2) {
                    val owner = ownerRepo[0]
                    val repo = ownerRepo[1]
                    val prNumber = repoPrParts[1]
                    val githubToken = System.getenv("GITHUB_TOKEN") ?: parts.getOrNull(3)
                    
                    if (githubToken == null) {
                        return CommandResult.InvalidCommand("GitHub токен не найден. Установите переменную окружения GITHUB_TOKEN или укажите токен в команде.")
                    }
                    
                    return CommandResult.StartReview(owner, repo, prNumber, githubToken)
                }
            }
        }
        
        // Парсим формат owner repo pr-number
        // parts[0] = "start", parts[1] = "review", parts[2] = owner, parts[3] = repo, parts[4] = pr-number
        if (parts.size >= 5) {
            val owner = parts[2]
            val repo = parts[3]
            val prNumber = parts[4]
            val githubToken = System.getenv("GITHUB_TOKEN") ?: parts.getOrNull(5)
            
            if (githubToken == null) {
                return CommandResult.InvalidCommand("GitHub токен не найден. Установите переменную окружения GITHUB_TOKEN или укажите токен в команде.")
            }
            
            return CommandResult.StartReview(owner, repo, prNumber, githubToken)
        }
        
        return CommandResult.InvalidCommand("Неверный формат команды. Используйте: start review <owner> <repo> <pr-number> или start review <owner>/<repo>#<pr-number>\nПолучено: ${parts.joinToString(" ")} (${parts.size} частей)")
    }
    
    suspend fun executeCommand(
        result: CommandResult,
        helpHandler: HelpCommandHandler,
        sessionContext: SessionContext,
        reviewService: PrReviewService? = null
    ): String? {
        return when (result) {
            is CommandResult.ProcessHelp -> {
                println("\nОбработка запроса...")
                val answer = helpHandler.handleHelpCommand(result.question, sessionContext)
                println("\n$answer\n")
                null
            }
            is CommandResult.AskQuestion -> {
                println(result.question)
                null
            }
            is CommandResult.Exit -> {
                null
            }
            is CommandResult.Unknown -> {
                println("Неизвестная команда. Используйте '/help <вопрос>', 'start review <owner> <repo> <pr-number>', или 'exit'")
                null
            }
            is CommandResult.InvalidCommand -> {
                println("❌ ${result.message}")
                null
            }
            is CommandResult.StartReview -> {
                if (reviewService == null) {
                    println("❌ Сервис ревью не инициализирован")
                    null
                } else {
                    println("\n🔄 Запуск ревью PR: ${result.owner}/${result.repo}#${result.prNumber}")
                    println("⏳ Получение данных из GitHub...\n")
                    
                    try {
                        val review = reviewService.reviewPullRequest(
                            owner = result.owner,
                            repo = result.repo,
                            prNumber = result.prNumber,
                            githubToken = result.githubToken,
                            session = sessionContext
                        )
                        
                        println("\n" + "=".repeat(80))
                        println("РЕВЬЮ PULL REQUEST")
                        println("=".repeat(80))
                        println(review)
                        println("=".repeat(80) + "\n")
                    } catch (e: Exception) {
                        println("❌ Ошибка при генерации ревью: ${e.message}")
                        e.printStackTrace()
                    }
                    null
                }
            }
            is CommandResult.Continue -> null
        }
    }
    
    suspend fun runInteractiveLoop(
        reader: BufferedReader,
        helpHandler: HelpCommandHandler,
        sessionContext: SessionContext,
        reviewService: PrReviewService? = null
    ) {
        var running = true
        println("Используется stdin для ввода. Введите команды...")
        
        while (running) {
            try {
                print("> ")
                System.out.flush()
                
                val input = reader.readLine()?.trim()
                if (input == null) {
                    println("\nПоток ввода закрыт.")
                    running = false
                    break
                }
                
                val result = processCommand(input, helpHandler, sessionContext)
                if (result == CommandResult.Exit) {
                    running = false
                } else {
                    executeCommand(result, helpHandler, sessionContext, reviewService)
                }
            } catch (e: java.io.IOException) {
                println("\nОшибка при чтении ввода: ${e.message}")
                running = false
            } catch (e: Exception) {
                println("\nНеожиданная ошибка: ${e.message}")
                e.printStackTrace()
                running = false
            }
        }
    }
    
    suspend fun runConsoleLoop(
        console: java.io.Console,
        helpHandler: HelpCommandHandler,
        sessionContext: SessionContext,
        reviewService: PrReviewService? = null
    ) {
        var running = true
        
        while (running) {
            val input = console.readLine("> ")?.trim() ?: break
            
            val result = processCommand(input, helpHandler, sessionContext)
            if (result == CommandResult.Exit) {
                running = false
            } else {
                executeCommand(result, helpHandler, sessionContext, reviewService)
            }
        }
    }
}

sealed class CommandResult {
    object Continue : CommandResult()
    object Exit : CommandResult()
    data class ProcessHelp(val question: String) : CommandResult()
    data class AskQuestion(val question: String) : CommandResult()
    object Unknown : CommandResult()
    data class InvalidCommand(val message: String) : CommandResult()
    data class StartReview(
        val owner: String,
        val repo: String,
        val prNumber: String,
        val githubToken: String
    ) : CommandResult()
}

