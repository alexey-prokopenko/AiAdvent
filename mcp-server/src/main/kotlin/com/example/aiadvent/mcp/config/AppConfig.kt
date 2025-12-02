package com.example.aiadvent.mcp.config

data class AppConfig(
    val apiKey: String,
    val projectPath: String? = null,
    val githubRepo: String? = null,
    val helpCommand: String? = null,
    val prReview: PrReviewConfig? = null,
    val reviewCommand: ReviewCommand? = null
) {
    data class PrReviewConfig(
        val owner: String,
        val repo: String,
        val prNumber: String,
        val githubToken: String
    )
    
    data class ReviewCommand(
        val owner: String,
        val repo: String,
        val prNumber: String,
        val githubToken: String
    )
    companion object {
        private const val DEFAULT_API_KEY = "sk-6cf38ad6d447491a91dd431618a5e150"
        
        fun fromEnvironment(args: Array<String>): AppConfig {
            val parsed = parseArguments(args)
            
            val apiKey = parsed.apiKey
                ?: System.getenv("DEEPSEEK_API_KEY")
                ?: DEFAULT_API_KEY
            
            val projectPath = parsed.projectPath ?: System.getenv("PROJECT_PATH")
            
            val githubRepo = if (projectPath != null && GitHubRepoDetector.isGitHubRepo(projectPath)) {
                GitHubRepoDetector.normalizeRepo(projectPath)
            } else {
                null
            }
            
            val finalProjectPath = if (githubRepo != null) null else projectPath
            
            return AppConfig(
                apiKey = apiKey,
                projectPath = finalProjectPath,
                githubRepo = githubRepo,
                helpCommand = parsed.helpCommand,
                prReview = parsed.prReview
            )
        }
        
        private data class ParsedArgs(
            val apiKey: String? = null,
            val projectPath: String? = null,
            val helpCommand: String? = null,
            val prReview: PrReviewConfig? = null,
            val reviewCommand: ReviewCommand? = null
        )
        
        private fun parseArguments(args: Array<String>): ParsedArgs {
            var apiKey: String? = null
            var projectPath: String? = null
            var helpCommand: String? = null
            var prReview: PrReviewConfig? = null
            var reviewCommand: ReviewCommand? = null
            
            var i = 0
            while (i < args.size) {
                when (args[i]) {
                    "--project", "-p" -> {
                        if (i + 1 < args.size) {
                            projectPath = args[i + 1]
                            i += 2
                        } else {
                            throw IllegalArgumentException("--project требует путь к проекту")
                        }
                    }
                    "--api-key", "-k" -> {
                        if (i + 1 < args.size) {
                            apiKey = args[i + 1]
                            i += 2
                        } else {
                            throw IllegalArgumentException("--api-key требует значение")
                        }
                    }
                    "--help" -> {
                        if (i + 1 < args.size) {
                            helpCommand = args[i + 1]
                            i += 2
                        } else {
                            helpCommand = "Что такое этот проект?"
                            i++
                        }
                    }
                    "--pr-review" -> {
                        i++ // Пропускаем --pr-review
                        var owner: String? = null
                        var repo: String? = null
                        var prNumber: String? = null
                        var githubToken: String? = null
                        
                        // Парсим параметры PR review
                        while (i < args.size && args[i].startsWith("--")) {
                            when (args[i]) {
                                "--owner" -> {
                                    if (i + 1 < args.size) {
                                        owner = args[i + 1]
                                        i += 2
                                    } else {
                                        throw IllegalArgumentException("--owner требует значение")
                                    }
                                }
                                "--repo" -> {
                                    if (i + 1 < args.size) {
                                        repo = args[i + 1]
                                        i += 2
                                    } else {
                                        throw IllegalArgumentException("--repo требует значение")
                                    }
                                }
                                "--pr-number" -> {
                                    if (i + 1 < args.size) {
                                        prNumber = args[i + 1]
                                        i += 2
                                    } else {
                                        throw IllegalArgumentException("--pr-number требует значение")
                                    }
                                }
                                "--github-token" -> {
                                    if (i + 1 < args.size) {
                                        githubToken = args[i + 1]
                                        i += 2
                                    } else {
                                        throw IllegalArgumentException("--github-token требует значение")
                                    }
                                }
                                "--api-key", "-k" -> {
                                    // api-key может быть указан отдельно, пропускаем его
                                    if (i + 1 < args.size) {
                                        apiKey = args[i + 1]
                                        i += 2
                                    } else {
                                        throw IllegalArgumentException("--api-key требует значение")
                                    }
                                }
                                else -> break
                            }
                        }
                        
                        if (owner != null && repo != null && prNumber != null && githubToken != null) {
                            prReview = PrReviewConfig(owner, repo, prNumber, githubToken)
                        } else {
                            throw IllegalArgumentException("--pr-review требует --owner, --repo, --pr-number и --github-token")
                        }
                    }
                    else -> {
                        // Старый формат поддержки
                        if (projectPath == null && args[i].startsWith("/")) {
                            projectPath = args[i]
                        } else if (apiKey == null && args[i].startsWith("sk-")) {
                            apiKey = args[i]
                        } else if (args[i].startsWith("/help")) {
                            helpCommand = args[i].removePrefix("/help").trim().ifEmpty { "Что такое этот проект?" }
                        }
                        i++
                    }
                }
            }
            
            return ParsedArgs(apiKey, projectPath, helpCommand, prReview)
        }
    }
}

object GitHubRepoDetector {
    fun isGitHubRepo(input: String): Boolean {
        return input.startsWith("https://github.com/") ||
               input.startsWith("http://github.com/") ||
               input.startsWith("github.com/") ||
               input.matches(Regex("^[a-zA-Z0-9._-]+/[a-zA-Z0-9._-]+$"))
    }
    
    fun normalizeRepo(input: String): String {
        return when {
            input.startsWith("https://github.com/") -> input.removePrefix("https://github.com/").removeSuffix(".git").trimEnd('/')
            input.startsWith("http://github.com/") -> input.removePrefix("http://github.com/").removeSuffix(".git").trimEnd('/')
            input.startsWith("github.com/") -> input.removePrefix("github.com/").removeSuffix(".git").trimEnd('/')
            else -> input
        }
    }
}

