package com.example.aiadvent.mcp.help

import java.io.File

class ProjectStructureAnalyzer(private val projectRoot: File) {
    fun analyzeStructure(): String {
        if (!projectRoot.exists() || !projectRoot.isDirectory) {
            return "Проект не найден: ${projectRoot.absolutePath}"
        }
        
        val structure = StringBuilder()
        structure.appendLine("Структура проекта:")
        structure.appendLine(projectRoot.name)
        
        analyzeDirectory(projectRoot, structure, 1, listOf("build", ".gradle", ".idea", "build.gradle.kts"))
        
        return structure.toString()
    }
    
    private fun analyzeDirectory(
        directory: File,
        structure: StringBuilder,
        level: Int,
        ignoreDirs: List<String>
    ) {
        val files = directory.listFiles()?.sortedBy { it.name } ?: return
        
        for (file in files) {
            if (file.name in ignoreDirs || file.name.startsWith(".")) {
                continue
            }
            
            val indent = "  ".repeat(level)
            if (file.isDirectory) {
                structure.appendLine("$indent├── ${file.name}/")
                if (level < 3) { // Ограничиваем глубину для читаемости
                    analyzeDirectory(file, structure, level + 1, ignoreDirs)
                }
            } else {
                val prefix = if (file == files.last()) "└──" else "├──"
                structure.appendLine("$indent$prefix ${file.name}")
            }
        }
    }
}

