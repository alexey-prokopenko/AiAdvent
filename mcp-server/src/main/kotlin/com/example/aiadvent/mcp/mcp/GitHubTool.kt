package com.example.aiadvent.mcp.mcp

import com.example.aiadvent.mcp.config.GitHubRepoDetector
import com.example.aiadvent.mcp.core.Tool
import com.example.aiadvent.mcp.core.ToolContext
import com.example.aiadvent.mcp.core.ToolResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class GitHubTool : Tool {
    override val name = "github_clone"
    override val description = "Clone or update GitHub repository"
    override val parameters = mapOf(
        "repo" to "string (format: owner/repo)",
        "targetPath" to "string (optional, where to clone)"
    )
    
    override suspend fun execute(ctx: ToolContext): ToolResult = withContext(Dispatchers.IO) {
        try {
            val repo = ctx.args["repo"] as? String
                ?: return@withContext ToolResult.Error("Missing required parameter: repo (format: owner/repo)")
            
            val targetPath = ctx.args["targetPath"] as? String
            
            // Валидация формата репозитория
            if (!repo.matches(Regex("^[a-zA-Z0-9._-]+/[a-zA-Z0-9._-]+$"))) {
                return@withContext ToolResult.Error("Invalid repo format. Expected: owner/repo, got: $repo")
            }
            
            // Определяем путь для клонирования
            val cloneDir = if (targetPath != null) {
                File(targetPath)
            } else {
                // Используем временную директорию или кэш
                val tempDir = System.getProperty("java.io.tmpdir")
                File(tempDir, "mcp-github-${repo.replace("/", "-")}")
            }
            
            // Если репозиторий уже существует, обновляем его
            if (cloneDir.exists() && File(cloneDir, ".git").exists()) {
                println("Репозиторий уже существует, обновляем...")
                val result = updateRepository(cloneDir)
                if (result.isError()) {
                    return@withContext result
                }
                return@withContext ToolResult.Success(
                    "Repository $repo updated at: ${cloneDir.absolutePath}"
                )
            }
            
            // Клонируем репозиторий
            val cloneResult = cloneRepository(repo, cloneDir)
            if (cloneResult.isError()) {
                return@withContext cloneResult
            }
            
            ToolResult.Success(
                "Repository $repo cloned to: ${cloneDir.absolutePath}"
            )
        } catch (e: Exception) {
            ToolResult.Error("Ошибка при работе с GitHub: ${e.message}")
        }
    }
    
    private fun cloneRepository(repo: String, targetDir: File): ToolResult {
        try {
            val url = "https://github.com/$repo.git"
            println("Клонирование $url...")
            println("Это может занять некоторое время...")
            
            val processBuilder = ProcessBuilder(
                "git", "clone", "--depth", "1", url, targetDir.absolutePath
            )
                .redirectErrorStream(true)
            
            val process = processBuilder.start()
            
            // Читаем вывод в реальном времени
            val reader = process.inputStream.bufferedReader()
            var line: String?
            val output = StringBuilder()
            while (reader.readLine().also { line = it } != null) {
                output.appendLine(line)
                // Выводим прогресс (первые строки)
                if (output.length < 500) {
                    print(".")
                }
            }
            println()
            
            val exitCode = process.waitFor()
            
            if (exitCode != 0) {
                return ToolResult.Error("Failed to clone repository: ${output.toString().take(500)}")
            }
            
            println("✓ Репозиторий успешно клонирован")
            return ToolResult.Success(targetDir.absolutePath)
        } catch (e: Exception) {
            return ToolResult.Error("Ошибка при клонировании: ${e.message}")
        }
    }
    
    private fun updateRepository(repoDir: File): ToolResult {
        try {
            val processBuilder = ProcessBuilder("git", "pull")
                .directory(repoDir)
                .redirectErrorStream(true)
            
            val process = processBuilder.start()
            val output = process.inputStream.bufferedReader().readText()
            val exitCode = process.waitFor()
            
            if (exitCode != 0) {
                return ToolResult.Error("Failed to update repository: $output")
            }
            
            return ToolResult.Success("Repository updated")
        } catch (e: Exception) {
            return ToolResult.Error("Ошибка при обновлении: ${e.message}")
        }
    }
    
}

