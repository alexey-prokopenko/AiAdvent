package com.example.aiadvent.mcp.mcp

import com.example.aiadvent.mcp.core.Tool
import com.example.aiadvent.mcp.core.ToolContext
import com.example.aiadvent.mcp.core.ToolResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class GitBranchTool : Tool {
    override val name = "git_branch"
    override val description = "Get current git branch name"
    override val parameters = emptyMap<String, String>()
    
    override suspend fun execute(ctx: ToolContext): ToolResult = withContext(Dispatchers.IO) {
        try {
            // Получаем путь к проекту из контекста или используем текущую директорию
            val projectPath = ctx.session.metadata["projectPath"] as? String
            val workingDir = if (projectPath != null) {
                File(projectPath)
            } else {
                File(System.getProperty("user.dir"))
            }
            
            val processBuilder = ProcessBuilder("git", "branch", "--show-current")
                .directory(workingDir)
                .redirectErrorStream(true)
            
            val process = processBuilder.start()
            val output = process.inputStream.bufferedReader().readText().trim()
            val exitCode = process.waitFor()
            
            if (exitCode != 0 || output.isEmpty()) {
                // Попытка альтернативного метода
                val processBuilder2 = ProcessBuilder("git", "rev-parse", "--abbrev-ref", "HEAD")
                    .directory(workingDir)
                    .redirectErrorStream(true)
                
                val process2 = processBuilder2.start()
                val output2 = process2.inputStream.bufferedReader().readText().trim()
                val exitCode2 = process2.waitFor()
                
                if (exitCode2 != 0 || output2.isEmpty()) {
                    return@withContext ToolResult.Error("Не удалось определить текущую ветку. Возможно, это не git репозиторий.")
                }
                
                return@withContext ToolResult.Success(output2)
            }
            
            ToolResult.Success(output)
        } catch (e: Exception) {
            ToolResult.Error("Ошибка при выполнении git команды: ${e.message}")
        }
    }
}

