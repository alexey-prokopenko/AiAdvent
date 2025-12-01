package com.example.aiadvent.mcp.rag

interface VectorDb {
    fun add(embedding: Embedding)
    fun addAll(embeddings: List<Embedding>)
    suspend fun search(queryVector: FloatArray, topK: Int = 5): List<SearchResult>
    fun size(): Int
    fun clear()
}

