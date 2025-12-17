package com.example.aiadvent_1.rag.indexing

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    
    @Query("SELECT * FROM documents ORDER BY createdAt DESC")
    fun getAllDocuments(): Flow<List<DocumentEntity>>
    
    @Query("SELECT * FROM documents WHERE id = :documentId")
    suspend fun getDocumentById(documentId: String): DocumentEntity?
    
    @Query("SELECT * FROM document_chunks WHERE documentId = :documentId ORDER BY chunkIndex")
    suspend fun getChunksByDocumentId(documentId: String): List<DocumentChunkEntity>
    
    @Query("SELECT * FROM document_chunks WHERE id = :chunkId")
    suspend fun getChunkById(chunkId: String): DocumentChunkEntity?
    
    @Query("SELECT * FROM document_chunks")
    suspend fun getAllChunks(): List<DocumentChunkEntity>
    
    @Query("SELECT COUNT(*) FROM documents")
    suspend fun getDocumentCount(): Int
    
    @Query("SELECT COUNT(*) FROM document_chunks")
    suspend fun getChunkCount(): Int
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: DocumentEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChunk(chunk: DocumentChunkEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChunks(chunks: List<DocumentChunkEntity>)
    
    @Delete
    suspend fun deleteDocument(document: DocumentEntity)
    
    @Query("DELETE FROM document_chunks WHERE documentId = :documentId")
    suspend fun deleteChunksByDocumentId(documentId: String)
    
    @Query("DELETE FROM documents WHERE id = :documentId")
    suspend fun deleteDocumentById(documentId: String)
    
    @Transaction
    suspend fun deleteDocumentWithChunks(documentId: String) {
        deleteChunksByDocumentId(documentId)
        deleteDocumentById(documentId)
    }
}
