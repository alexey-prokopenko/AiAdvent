package com.example.aiadvent.mcp.rag

import kotlin.math.sqrt

class SimpleVectorDb : VectorDb {
    private val embeddings = mutableListOf<Embedding>()
    
    override fun add(embedding: Embedding) {
        embeddings.add(embedding)
    }
    
    override fun addAll(embeddings: List<Embedding>) {
        this.embeddings.addAll(embeddings)
    }
    
    override suspend fun search(queryVector: FloatArray, topK: Int): List<SearchResult> {
        val results = embeddings.map { embedding ->
            val similarity = cosineSimilarity(queryVector, embedding.vector)
            SearchResult(embedding, similarity)
        }
        
        return results.sortedByDescending { it.similarity }.take(topK)
    }
    
    override fun size(): Int = embeddings.size
    
    override fun clear() {
        embeddings.clear()
    }
    
    private fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        require(a.size == b.size) { "Векторы должны иметь одинаковую размерность" }
        
        var dotProduct = 0f
        var normA = 0f
        var normB = 0f
        
        for (i in a.indices) {
            dotProduct += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        
        val denominator = sqrt(normA) * sqrt(normB)
        return if (denominator == 0f) 0f else dotProduct / denominator
    }
}

