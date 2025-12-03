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
        
        // Индексация FAQ для поддержки продукта
        // Пробуем несколько возможных путей
        val faqFile = when {
            File(projectRoot, "mcp-server/data/faq.md").exists() -> File(projectRoot, "mcp-server/data/faq.md")
            File(projectRoot.parentFile, "mcp-server/data/faq.md").exists() -> File(projectRoot.parentFile, "mcp-server/data/faq.md")
            File("mcp-server/data/faq.md").exists() -> File("mcp-server/data/faq.md")
            else -> null
        }
        
        if (faqFile != null && faqFile.exists()) {
            println("Индексирую FAQ из: ${faqFile.absolutePath}")
            documentIndexer.indexFile(faqFile, "faq.md")
            println("✓ FAQ проиндексирован")
            indexedFiles++
        } else {
            println("⚠ FAQ не найден. Пробовал:")
            println("  - ${File(projectRoot, "mcp-server/data/faq.md").absolutePath}")
            if (projectRoot.parentFile != null) {
                println("  - ${File(projectRoot.parentFile, "mcp-server/data/faq.md").absolutePath}")
            }
            println("  - ${File("mcp-server/data/faq.md").absolutePath}")
        }
        
        return IndexingResult(success = true, indexedFiles = indexedFiles)
    }
}

data class IndexingResult(
    val success: Boolean,
    val indexedFiles: Int = 0
)

