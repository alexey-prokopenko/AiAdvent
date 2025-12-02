package com.example.aiadvent.mcp.mcp

import com.example.aiadvent.mcp.core.Tool
import com.example.aiadvent.mcp.core.ToolContext
import com.example.aiadvent.mcp.core.ToolResult
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

class GitHubPrDiffTool : Tool {
    override val name = "github_pr_diff"
    override val description = "Get unified diff from GitHub Pull Request"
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
            
            // Получаем diff через GitHub API
            val url = "https://api.github.com/repos/$owner/$repo/pulls/$prNumber"
            
            val response: HttpResponse = http.get(url) {
                header("Authorization", "Bearer $githubToken")
                header("Accept", "application/vnd.github.v3.diff")
            }
            
            if (!response.status.isSuccess()) {
                val errorText = response.bodyAsText()
                return@withContext ToolResult.Error("GitHub API error (${response.status}): ${errorText.take(500)}")
            }
            
            val diff = response.bodyAsText()
            
            if (diff.isEmpty()) {
                return@withContext ToolResult.Error("Empty diff received from GitHub API")
            }
            
            ToolResult.Success(diff)
        } catch (e: Exception) {
            ToolResult.Error("Error fetching PR diff: ${e.message}")
        }
    }
}

