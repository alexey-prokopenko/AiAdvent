package com.example.aiadvent.mcp.config

data class AppConfig(
    val apiKey: String,
    val projectPath: String? = null,
    val githubRepo: String? = null,
    val helpCommand: String? = null
) {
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
                helpCommand = parsed.helpCommand
            )
        }
        
        private data class ParsedArgs(
            val apiKey: String? = null,
            val projectPath: String? = null,
            val helpCommand: String? = null
        )
        
        private fun parseArguments(args: Array<String>): ParsedArgs {
            var apiKey: String? = null
            var projectPath: String? = null
            var helpCommand: String? = null
            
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
            
            return ParsedArgs(apiKey, projectPath, helpCommand)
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

