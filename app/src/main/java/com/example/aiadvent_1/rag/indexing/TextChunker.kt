package com.example.aiadvent_1.rag.indexing

object TextChunker {
    fun chunkText(
        text: String,
        chunkSize: Int = 1000,
        chunkOverlap: Int = 200
    ): List<String> {
        if (text.isEmpty()) return emptyList()
        
        val chunks = mutableListOf<String>()
        var start = 0
        
        while (start < text.length) {
            val end = minOf(start + chunkSize, text.length)
            
            val chunk = if (end < text.length) {
                val lastSentence = findLastSentenceEnd(text, start, end)
                if (lastSentence > start) {
                    text.substring(start, lastSentence + 1).trim()
                } else {
                    val lastSpace = text.lastIndexOf(' ', end)
                    if (lastSpace > start) {
                        text.substring(start, lastSpace).trim()
                    } else {
                        text.substring(start, end).trim()
                    }
                }
            } else {
                text.substring(start, end).trim()
            }
            
            if (chunk.isNotEmpty()) {
                chunks.add(chunk)
            }
            val nextStart = if (end < text.length) {
                maxOf(start + 1, end - chunkOverlap)
            } else {
                end
            }
            
            start = nextStart
        }
        
        return chunks
    }
    
    private fun findLastSentenceEnd(text: String, start: Int, end: Int): Int {
        val sentenceEndings = listOf('.', '!', '?', '\n')
        var lastEnd = -1
        
        for (i in (end - 1) downTo start) {
            if (text[i] in sentenceEndings) {
                if (i + 1 >= text.length || text[i + 1].isWhitespace()) {
                    lastEnd = i
                    break
                }
            }
        }
        
        return lastEnd
    }
    
    fun chunkByParagraphs(text: String, maxChunkSize: Int = 1000): List<String> {
        val paragraphs = text.split("\n\n", "\n").filter { it.trim().isNotEmpty() }
        val chunks = mutableListOf<String>()
        var currentChunk = StringBuilder()
        
        for (paragraph in paragraphs) {
            val trimmed = paragraph.trim()
            if (trimmed.isEmpty()) continue
            
            if (currentChunk.isNotEmpty() && 
                currentChunk.length + trimmed.length + 2 > maxChunkSize) {
                chunks.add(currentChunk.toString().trim())
                currentChunk.clear()
            }
            
            if (currentChunk.isNotEmpty()) {
                currentChunk.append("\n\n")
            }
            currentChunk.append(trimmed)
        }
        
        if (currentChunk.isNotEmpty()) {
            chunks.add(currentChunk.toString().trim())
        }
        
        return chunks
    }
}
