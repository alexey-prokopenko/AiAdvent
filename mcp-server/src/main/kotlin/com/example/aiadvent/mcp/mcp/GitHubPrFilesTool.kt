package com.example.aiadvent.mcp.mcp

import com.example.aiadvent.mcp.core.Tool
import com.example.aiadvent.mcp.core.ToolContext
import com.example.aiadvent.mcp.core.ToolResult
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

@Serializable
data class GitHubPrFile(
    val filename: String,
    val status: String,
    val additions: Int,
    val deletions: Int,
    val changes: Int,
    val patch: String? = null
)

class GitHubPrFilesTool : Tool {
    override val name = "github_pr_files"
    override val description = "Get list of changed files from GitHub Pull Request"
    override val parameters = mapOf(
        "owner" to "string (repository owner)",
        "repo" to "string (repository name)",
        "prNumber" to "string (pull request number)",
        "githubToken" to "string (GitHub token for authentication)"
    )
    
    private val http = HttpClient(CIO) {
        install(HttpTimeout) {
            requestTimeoutMillis = 60_000
            connectTimeoutMillis = 30_000
        }
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }
    
    override suspend fun execute(ctx: ToolContext): ToolResult = withContext(Dispatchers.IO) {
        try {
            val owner = ctx.args["owner"] as? String
                ?: return@withContext ToolResult.Error("Missing required parameter: owner")
            
            val repo = ctx.args["repo"] as? String
                ?: return@withContext ToolResult.Error("Missing required parameter: repo")
            
            val prNumber = ctx.args["prNumber"] as? String
                ?: return@withContext ToolResult.Error("Missing required parameter: prNumber")
            
            val githubToken = ctx.args["githubToken"] as? String
                ?: return@withContext ToolResult.Error("Missing required parameter: githubToken")
            
            // Получаем список файлов через GitHub API
            val url = "https://api.github.com/repos/$owner/$repo/pulls/$prNumber/files"
            
            val response: HttpResponse = http.get(url) {
                header("Authorization", "Bearer $githubToken")
                header("Accept", "application/vnd.github.v3+json")
            }
            
            if (!response.status.isSuccess()) {
                val errorText = response.bodyAsText()
                return@withContext ToolResult.Error("GitHub API error (${response.status}): ${errorText.take(500)}")
            }
            
            val files: List<GitHubPrFile> = Json.decodeFromString(response.bodyAsText())
            
            if (files.isEmpty()) {
                return@withContext ToolResult.Success("No files changed in this PR")
            }
            
            // Форматируем список файлов
            val result = files.joinToString("\n") { file ->
                "${file.status.uppercase()}: ${file.filename} (+${file.additions}/-${file.deletions}, ${file.changes} changes)"
            }
            
            ToolResult.Success(result)
        } catch (e: Exception) {
            ToolResult.Error("Error fetching PR files: ${e.message}")
        }
    }
}

