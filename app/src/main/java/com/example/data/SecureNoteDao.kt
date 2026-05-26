package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SecureNoteDao {
    @Query("SELECT * FROM secure_notes ORDER BY timestamp DESC")
    fun getAllNotes(): Flow<List<SecureNote>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: SecureNote)

    @Query("DELETE FROM secure_notes WHERE id = :id")
    suspend fun deleteNoteById(id: Int)

    @Query("SELECT * FROM secure_notes WHERE id = :id LIMIT 1")
    suspend fun getNoteById(id: Int): SecureNote?

    @Query("DELETE FROM secure_notes")
    suspend fun deleteAllNotes()
}
