package com.example.aiadvent.mcp.service

import com.example.aiadvent.mcp.rag.DocumentIndexer
import java.io.File

object ProjectIndexer {
    suspend fun indexProject(
        documentIndexer: DocumentIndexer,
        projectRoot: File
    ): IndexingResult {
        println("\nИндексация документации...")
        println("Корень проекта: ${projectRoot.absolutePath}")
        
        var indexedFiles = 0
        
        val readmeFile = File(projectRoot, "README.md")
        if (readmeFile.exists()) {
            println("Индексирую README.md...")
            documentIndexer.indexFile(readmeFile, "README.md")
            println("✓ README.md проиндексирован")
            indexedFiles++
        } else {
            println("⚠ README.md не найден")
        }
        
        val docsDir = File(projectRoot, "project/docs")
        if (docsDir.exists() && docsDir.isDirectory) {
            println("Индексирую project/docs/...")
            documentIndexer.indexDirectory(docsDir, "project/docs")
            println("✓ project/docs/ проиндексирован")
            indexedFiles++
        } else {
            println("⚠ project/docs/ не найден")
        }
        
        return IndexingResult(success = true, indexedFiles = indexedFiles)
    }
}

data class IndexingResult(
    val success: Boolean,
    val indexedFiles: Int = 0
)

