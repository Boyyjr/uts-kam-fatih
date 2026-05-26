package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "secure_notes")
data class SecureNote(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val encryptedContent: String,
    val iv: String = "", // Used for AES-GCM, blank for Caesar or Plaintext
    val encryptionType: String = "AES", // "AES", "CAESAR", "PLAINTEXT"
    val timestamp: Long = System.currentTimeMillis(),
    val isLocked: Boolean = false
)
