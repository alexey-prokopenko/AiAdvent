package com.example.aiadvent.mcp.service

import com.example.aiadvent.mcp.core.*
import java.io.File

object GitHubProjectResolver {
    suspend fun resolveGitHubProject(
        githubRepo: String,
        toolExecutor: ToolExecutor
    ): File {
        println("\nКлонирование GitHub репозитория: $githubRepo")
        
        val sessionContext = SessionContext()
        val cloneResult = toolExecutor.execute(
            ToolCall("github_clone", mapOf("repo" to githubRepo)),
            sessionContext
        )
        
        when (cloneResult) {
            is ToolResult.Success -> {
                val pathMatch = Regex("cloned to: (.+)").find(cloneResult.data)
                val clonedPath = pathMatch?.groupValues?.get(1) 
                    ?: Regex("updated at: (.+)").find(cloneResult.data)?.groupValues?.get(1)
                    ?: throw IllegalStateException("Не удалось определить путь к клонированному репозиторию")
                
                val projectRoot = File(clonedPath.trim())
                println("✓ Репозиторий готов: ${projectRoot.absolutePath}")
                return projectRoot
            }
            is ToolResult.Error -> {
                throw IllegalStateException("Ошибка при клонировании репозитория: ${cloneResult.message}")
            }
        }
    }
}

