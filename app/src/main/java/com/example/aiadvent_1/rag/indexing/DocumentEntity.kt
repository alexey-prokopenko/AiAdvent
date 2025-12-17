package com.example.aiadvent_1.rag.indexing

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val source: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val metadata: String? = null
)

@Entity(tableName = "document_chunks")
@TypeConverters(EmbeddingConverter::class)
data class DocumentChunkEntity(
    @PrimaryKey
    val id: String,
    val documentId: String,
    val chunkIndex: Int,
    val text: String,
    val embedding: FloatArray,
    val startChar: Int,
    val endChar: Int
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as DocumentChunkEntity

        if (id != other.id) return false
        if (documentId != other.documentId) return false
        if (chunkIndex != other.chunkIndex) return false
        if (text != other.text) return false
        if (!embedding.contentEquals(other.embedding)) return false
        if (startChar != other.startChar) return false
        if (endChar != other.endChar) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + documentId.hashCode()
        result = 31 * result + chunkIndex
        result = 31 * result + text.hashCode()
        result = 31 * result + embedding.contentHashCode()
        result = 31 * result + startChar
        result = 31 * result + endChar
        return result
    }
}

class EmbeddingConverter {
    
    @TypeConverter
    fun fromFloatArray(value: FloatArray): String {
        return value.joinToString(",", "[", "]") { it.toString() }
    }

    @TypeConverter
    fun toFloatArray(value: String): FloatArray {
        val cleanValue = value.trim().removeSurrounding("[", "]")
        if (cleanValue.isEmpty()) return floatArrayOf()
        
        return cleanValue.split(",")
            .map { it.trim().toFloatOrNull() ?: 0f }
            .toFloatArray()
    }
}
