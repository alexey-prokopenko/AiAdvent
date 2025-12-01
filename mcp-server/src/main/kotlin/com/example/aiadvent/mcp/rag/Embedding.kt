package com.example.aiadvent.mcp.rag

data class Embedding(
    val text: String,
    val vector: FloatArray,
    val documentId: String? = null,
    val chunkIndex: Int = 0
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Embedding

        if (text != other.text) return false
        if (!vector.contentEquals(other.vector)) return false
        if (documentId != other.documentId) return false
        if (chunkIndex != other.chunkIndex) return false

        return true
    }

    override fun hashCode(): Int {
        var result = text.hashCode()
        result = 31 * result + vector.contentHashCode()
        result = 31 * result + (documentId?.hashCode() ?: 0)
        result = 31 * result + chunkIndex
        return result
    }
}

data class SearchResult(
    val embedding: Embedding,
    val similarity: Float
)

