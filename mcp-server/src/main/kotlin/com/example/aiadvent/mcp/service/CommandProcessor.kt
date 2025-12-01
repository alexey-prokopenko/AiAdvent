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
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return CommandResult.Continue
        }
        
        return when {
            trimmed.lowercase() == "exit" -> CommandResult.Exit
            helpHandler.parseHelpCommand(trimmed) != null -> {
                val question = helpHandler.parseHelpCommand(trimmed)!!
                if (question == DEFAULT_QUESTION) {
                    CommandResult.AskQuestion(question)
                } else {
                    CommandResult.ProcessHelp(question)
                }
            }
            else -> CommandResult.Unknown
        }
    }
    
    suspend fun executeCommand(
        result: CommandResult,
        helpHandler: HelpCommandHandler,
        sessionContext: SessionContext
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
                println("Неизвестная команда. Используйте '/help <вопрос>' или 'exit'")
                null
            }
            is CommandResult.Continue -> null
        }
    }
    
    suspend fun runInteractiveLoop(
        reader: BufferedReader,
        helpHandler: HelpCommandHandler,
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
                
                val result = processCommand(input, helpHandler, sessionContext)
                if (result == CommandResult.Exit) {
                    running = false
                } else {
                    executeCommand(result, helpHandler, sessionContext)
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
        sessionContext: SessionContext
    ) {
        var running = true
        
        while (running) {
            val input = console.readLine("> ")?.trim() ?: break
            
            val result = processCommand(input, helpHandler, sessionContext)
            if (result == CommandResult.Exit) {
                running = false
            } else {
                executeCommand(result, helpHandler, sessionContext)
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
}

