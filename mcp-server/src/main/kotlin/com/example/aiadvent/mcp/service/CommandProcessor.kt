package com.example.aiadvent.mcp.service

import com.example.aiadvent.mcp.core.SessionContext
import com.example.aiadvent.mcp.help.HelpCommandHandler
import com.example.aiadvent.mcp.support.ProductSupportService
import com.example.aiadvent.mcp.tasks.TaskAssistantService
import java.io.BufferedReader

object CommandProcessor {
    private const val DEFAULT_QUESTION = "Что вы хотели бы узнать о проекте?"
    
    fun processCommand(
        input: String,
        helpHandler: HelpCommandHandler,
        supportService: ProductSupportService?,
        taskAssistantService: TaskAssistantService?,
        sessionContext: SessionContext
    ): CommandResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return CommandResult.Continue
        }
        
        return when {
            trimmed.lowercase() == "exit" -> CommandResult.Exit
            trimmed.lowercase().startsWith("/support") || trimmed.lowercase().startsWith("support") -> {
                val question = parseSupportCommand(trimmed)
                if (question != null) {
                    CommandResult.ProcessSupport(question, null, null)
                } else {
                    CommandResult.AskQuestion("Введите ваш вопрос о продукте (или /support <вопрос>):")
                }
            }
            helpHandler.parseHelpCommand(trimmed) != null -> {
                val question = helpHandler.parseHelpCommand(trimmed)!!
                if (question == DEFAULT_QUESTION) {
                    CommandResult.AskQuestion(question)
                } else {
                    CommandResult.ProcessHelp(question)
                }
            }
            isTaskRequest(trimmed) -> {
                CommandResult.ProcessTask(trimmed)
            }
            else -> CommandResult.Unknown
        }
    }
    
    /**
     * Определяет, является ли запрос запросом о задачах
     */
    private fun isTaskRequest(input: String): Boolean {
        val lower = input.lowercase()
        val taskKeywords = listOf(
            "задача", "задачи", "task", "tasks",
            "покажи задачи", "создай задачу", "добавь задачу",
            "приоритет", "priority", "рекомендац", "рекомендации",
            "что делать", "первым", "срочн", "urgent", "high", "medium", "low"
        )
        return taskKeywords.any { lower.contains(it) }
    }
    
    private fun parseSupportCommand(input: String): String? {
        var trimmed = input.trim()
        if (trimmed.startsWith(">")) {
            trimmed = trimmed.removePrefix(">").trim()
        }
        
        val normalized = trimmed.removePrefix("/").trim()
        if (!normalized.startsWith("support", ignoreCase = true)) {
            return null
        }
        
        val question = normalized.removePrefix("support").trim().removeSurrounding("\"", "\"")
        return if (question.isEmpty()) null else question
    }
    
    suspend fun executeCommand(
        result: CommandResult,
        helpHandler: HelpCommandHandler,
        supportService: ProductSupportService?,
        taskAssistantService: TaskAssistantService?,
        sessionContext: SessionContext
    ): String? {
        return when (result) {
            is CommandResult.ProcessHelp -> {
                println("\nОбработка запроса...")
                val answer = helpHandler.handleHelpCommand(result.question, sessionContext)
                println("\n$answer\n")
                null
            }
            is CommandResult.ProcessSupport -> {
                if (supportService == null) {
                    println("\nСервис поддержки недоступен.\n")
                    null
                } else {
                    println("\nОбработка вопроса поддержки...")
                    val answer = supportService.answerQuestion(
                        question = result.question,
                        userId = result.userId,
                        ticketId = result.ticketId,
                        session = sessionContext
                    )
                    println("\n$answer\n")
                    null
                }
            }
            is CommandResult.ProcessTask -> {
                if (taskAssistantService == null) {
                    println("\nСервис управления задачами недоступен.\n")
                    null
                } else {
                    println("\nОбработка запроса о задачах...")
                    val answer = taskAssistantService.handleTaskRequest(result.question, sessionContext)
                    println("\n$answer\n")
                    null
                }
            }
            is CommandResult.AskQuestion -> {
                println(result.question)
                null
            }
            is CommandResult.Exit -> {
                null
            }
            is CommandResult.Unknown -> {
                println("Неизвестная команда. Используйте '/help <вопрос>', '/support <вопрос>', запросы о задачах или 'exit'")
                null
            }
            is CommandResult.Continue -> null
        }
    }
    
    suspend fun runInteractiveLoop(
        reader: BufferedReader,
        helpHandler: HelpCommandHandler,
        supportService: ProductSupportService?,
        taskAssistantService: TaskAssistantService?,
        sessionContext: SessionContext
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
                
                val result = processCommand(input, helpHandler, supportService, taskAssistantService, sessionContext)
                if (result == CommandResult.Exit) {
                    running = false
                } else {
                    executeCommand(result, helpHandler, supportService, taskAssistantService, sessionContext)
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
        supportService: ProductSupportService?,
        taskAssistantService: TaskAssistantService?,
        sessionContext: SessionContext
    ) {
        var running = true
        
        while (running) {
            val input = console.readLine("> ")?.trim() ?: break
            
            val result = processCommand(input, helpHandler, supportService, taskAssistantService, sessionContext)
            if (result == CommandResult.Exit) {
                running = false
            } else {
                executeCommand(result, helpHandler, supportService, taskAssistantService, sessionContext)
            }
        }
    }
}

sealed class CommandResult {
    object Continue : CommandResult()
    object Exit : CommandResult()
    data class ProcessHelp(val question: String) : CommandResult()
    data class ProcessSupport(val question: String, val userId: String? = null, val ticketId: String? = null) : CommandResult()
    data class ProcessTask(val question: String) : CommandResult()
    data class AskQuestion(val question: String) : CommandResult()
    object Unknown : CommandResult()
}

