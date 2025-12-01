package com.example.aiadvent.mcp.core

import java.io.File

data class ProjectContext(
    val root: File,
    val githubRepo: String? = null
) {
    val name: String by lazy {
        when {
            githubRepo != null -> githubRepo
            root.name.startsWith("mcp-github-") -> {
                root.name.removePrefix("mcp-github-").replace("-", "/")
            }
            else -> root.name
        }
    }
    
    fun toSessionContext(): SessionContext {
        val metadata = mutableMapOf<String, Any>(
            "projectPath" to root.absolutePath
        )
        if (githubRepo != null) {
            metadata["githubRepo"] = githubRepo
        }
        return SessionContext(sessionId = "default", metadata = metadata)
    }
    
    companion object {
        fun resolve(config: com.example.aiadvent.mcp.config.AppConfig): ProjectContext {
            val projectPath = config.projectPath ?: detectCurrentProject()
            val root = File(projectPath).absoluteFile
            
            if (!root.exists()) {
                throw IllegalArgumentException("Проект не найден: ${root.absolutePath}")
            }
            
            return ProjectContext(root = root, githubRepo = config.githubRepo)
        }
        
        private fun detectCurrentProject(): String {
            val currentDir = File(System.getProperty("user.dir"))
            return if (currentDir.name == "mcp-server") {
                currentDir.parentFile.absolutePath
            } else {
                currentDir.absolutePath
            }
        }
    }
}

