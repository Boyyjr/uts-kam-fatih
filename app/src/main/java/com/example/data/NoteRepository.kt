package com.example.data

import kotlinx.coroutines.flow.Flow

class NoteRepository(private val secureNoteDao: SecureNoteDao) {
    val allNotes: Flow<List<SecureNote>> = secureNoteDao.getAllNotes()

    suspend fun insert(note: SecureNote) {
        secureNoteDao.insertNote(note)
    }

    suspend fun deleteById(id: Int) {
        secureNoteDao.deleteNoteById(id)
    }

    suspend fun getNoteById(id: Int): SecureNote? {
        return secureNoteDao.getNoteById(id)
    }

    suspend fun clearAll() {
        secureNoteDao.deleteAllNotes()
    }
}
