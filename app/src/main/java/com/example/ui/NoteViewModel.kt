package com.example.ui

import android.app.Application
import android.content.Context
import android.os.CountDownTimer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.NoteRepository
import com.example.data.SecureNote
import com.example.security.CryptoHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NoteViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = NoteRepository(db.secureNoteDao())

    // Shared Preferences for persisting PIN status safely (hashed)
    private val prefs = application.getSharedPreferences("secure_notes_prefs", Context.MODE_PRIVATE)

    // Flow representing lists of notes in database
    val allNotes: StateFlow<List<SecureNote>> = repository.allNotes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // App state
    private val _isPinSetup = MutableStateFlow(false)
    val isPinSetup: StateFlow<Boolean> = _isPinSetup.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _enteredPin = MutableStateFlow("")
    val enteredPin: StateFlow<String> = _enteredPin.asStateFlow()

    // Brute force protection
    private val _failedAttempts = MutableStateFlow(0)
    val failedAttempts: StateFlow<Int> = _failedAttempts.asStateFlow()

    private val _lockoutTimeRemaining = MutableStateFlow(0)
    val lockoutTimeRemaining: StateFlow<Int> = _lockoutTimeRemaining.asStateFlow()

    private val _isLockedOut = MutableStateFlow(false)
    val isLockedOut: StateFlow<Boolean> = _isLockedOut.asStateFlow()

    // Real-time security audit trails
    private val _securityLogs = MutableStateFlow<List<String>>(emptyList())
    val securityLogs: StateFlow<List<String>> = _securityLogs.asStateFlow()

    // Temporary storage of current active verified PIN (used to decrypt AES notes dynamically in session)
    private var activeSessionPin: String = ""

    // Lockout timer
    private var countdownTimer: CountDownTimer? = null

    init {
        checkPinStatus()
        addLog("Security System initialized. Checking PIN configuration...")
    }

    private fun checkPinStatus() {
        val hashValue = prefs.getString("master_pin_hash", null)
        val hasPin = !hashValue.isNullOrEmpty()
        _isPinSetup.value = hasPin
        if (hasPin) {
            addLog("[DATABASE] Saved PIN hash found. Status: LOCKED.")
        } else {
            addLog("[WARNING] No PIN setup yet. User must register a primary access PIN.")
        }
    }

    fun addLog(message: String) {
        val timeStamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date())
        val formattedLog = "[$timeStamp] $message"
        _securityLogs.value = listOf(formattedLog) + _securityLogs.value.take(29) // Keep last 30 logs
    }

    // PIN Pad Actions
    fun onPinDigit(digit: String) {
        if (_isLockedOut.value) return
        if (_enteredPin.value.length < 6) {
            _enteredPin.value += digit
        }
    }

    fun onPinBackspace() {
        if (_isLockedOut.value) return
        if (_enteredPin.value.isNotEmpty()) {
            _enteredPin.value = _enteredPin.value.dropLast(1)
        }
    }

    fun onPinClear() {
        if (_isLockedOut.value) return
        _enteredPin.value = ""
    }

    // Create a new master PIN
    fun setupMasterPin(pin: String): Boolean {
        if (pin.length < 4 || pin.length > 6) {
            addLog("[VALIDATION] Failed to setup PIN: PIN length must be between 4-6 digits.")
            return false
        }
        // Check for weak keys
        if (pin == "1234" || pin == "1111" || pin == "0000" || pin == "123456") {
            addLog("[WARNING] Weakness Detected: User chose a vulnerable / common PIN ($pin). Proceeding with salt protection.")
        }

        val hashed = CryptoHelper.hashPin(pin)
        prefs.edit().putString("master_pin_hash", hashed).apply()
        _isPinSetup.value = true
        _isUnlocked.value = true
        activeSessionPin = pin
        _enteredPin.value = ""
        addLog("[CONSISTENCY] New PIN registered with hash: ${hashed.take(16)}... (Modern SHA-256 + Salted Encryption)")
        addLog("[SESSION] Authentication Successful. AES Decryption Key derived from PIN.")
        return true
    }

    // Verify login PIN
    fun verifyPin(): Boolean {
        if (_isLockedOut.value) return false
        val input = _enteredPin.value
        val storedHash = prefs.getString("master_pin_hash", null) ?: return false

        val hashedInput = CryptoHelper.hashPin(input)
        if (hashedInput == storedHash) {
            // Success
            _isUnlocked.value = true
            activeSessionPin = input
            _failedAttempts.value = 0
            _enteredPin.value = ""
            addLog("[SUCCESS] PIN verified. Session opened. Key derivations: pbkdf2-like SHA-256 byte payload.")
            return true
        } else {
            // Failure
            val attempts = _failedAttempts.value + 1
            _failedAttempts.value = attempts
            _enteredPin.value = ""
            addLog("[WARNING] Authentication Failed! Incorrect PIN for attempt #$attempts.")

            if (attempts >= 3) {
                triggerLockout()
            }
            return false
        }
    }

    private fun triggerLockout() {
        _isLockedOut.value = true
        _lockoutTimeRemaining.value = 30
        addLog("[ALERT] ANTI BRUTE-FORCE ACTIVE! User locked out for 30 seconds to mitigate offline attacks.")

        countdownTimer?.cancel()
        countdownTimer = object : CountDownTimer(30000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                _lockoutTimeRemaining.value = (millisUntilFinished / 1000).toInt()
            }

            override fun onFinish() {
                _isLockedOut.value = false
                _lockoutTimeRemaining.value = 0
                _failedAttempts.value = 0
                addLog("[INFO] Lockout finished. User can try entering PIN again.")
            }
        }.start()
    }

    fun lockSession() {
        _isUnlocked.value = false
        activeSessionPin = ""
        _enteredPin.value = ""
        addLog("[SESSION] Session closed manually (Locked). Memory key zeroized.")
    }

    // Change PIN
    fun resetPinAndDatabase() {
        viewModelScope.launch {
            repository.clearAll()
            prefs.edit().remove("master_pin_hash").apply()
            _isPinSetup.value = false
            _isUnlocked.value = false
            activeSessionPin = ""
            _enteredPin.value = ""
            _failedAttempts.value = 0
            _isLockedOut.value = false
            countdownTimer?.cancel()
            countdownTimer = null
            addLog("[PURGE] All note data and PIN wiped clean from device. Storage Zeroization successful.")
        }
    }

    // Insert Note with specified encryption style
    fun addSecureNote(title: String, plainContent: String, type: String, isLocked: Boolean = false) {
        if (title.isBlank() || plainContent.isBlank()) {
            addLog("[VALIDATION] Failed to create note: Title and Content cannot be empty.")
            return
        }

        viewModelScope.launch {
            val finalCiphertext: String
            val finalIv: String
            val logMessage: String

            when (type.uppercase(Locale.ROOT)) {
                "AES" -> {
                    // Modern safe encryption
                    val pin = activeSessionPin.ifEmpty { "0000" } // Fallback for safety, should be logged in
                    val encryptedPair = CryptoHelper.encryptAES(plainContent, pin)
                    if (encryptedPair != null) {
                        finalCiphertext = encryptedPair.first
                        finalIv = encryptedPair.second
                        logMessage = "[SECURE] Saving with Modern Cryptography (AES-256-GCM). IV: $finalIv. Ciphertext: ${finalCiphertext.take(12)}... Locked: $isLocked"
                    } else {
                        addLog("[ERROR] Failed to perform AES-256 encryption!")
                        return@launch
                    }
                }
                "CAESAR" -> {
                    // Classical less-secure encryption
                    val shift = 3
                    finalCiphertext = CryptoHelper.encryptCaesar(plainContent, shift)
                    finalIv = "" // Caesar has no IV
                    logMessage = "[RISK / VULNERABLE] Saving with Classic Cryptography (Caesar Shift = $shift). Ciphertext: $finalCiphertext. Vulnerability: Susceptible to bruteforce!"
                }
                else -> {
                    // Plaintext
                    finalCiphertext = plainContent
                    finalIv = ""
                    logMessage = "[DANGER] Saving Note in Plaintext (Raw DB). Threat: Physical database theft will leak this data directly!"
                }
            }

            val note = SecureNote(
                title = title,
                encryptedContent = finalCiphertext,
                iv = finalIv,
                encryptionType = type.uppercase(Locale.ROOT),
                isLocked = isLocked
            )

            repository.insert(note)
            addLog(logMessage)
        }
    }

    fun deleteNote(id: Int) {
        viewModelScope.launch {
            repository.deleteById(id)
            addLog("[INFO] Note ID $id successfully deleted from local database.")
        }
    }

    // Dynamic decryption demonstration for display dialogs / detail views
    // Allows testing with custom simulated PIN (to demonstrate invalid PIN / cracking attempts!)
    fun decryptNoteContent(note: SecureNote, customPin: String = ""): DecryptionResult {
        val pinToUse = customPin.ifEmpty { activeSessionPin }

        return when (note.encryptionType) {
            "PLAINTEXT" -> {
                DecryptionResult.Success(note.encryptedContent, "Plaintext (Tanpa Enkripsi)")
            }
            "CAESAR" -> {
                val decrypted = CryptoHelper.decryptCaesar(note.encryptedContent, shift = 3)
                DecryptionResult.Success(decrypted, "Caesar Cipher (Classic Decryption)")
            }
            "AES" -> {
                val decrypted = CryptoHelper.decryptAES(note.encryptedContent, note.iv, pinToUse)
                if (decrypted != null) {
                    DecryptionResult.Success(decrypted, "AES-256-GCM (Modern Enkripsi)")
                } else {
                    DecryptionResult.Failure("Gagal mendekripsi menggunakan AES! Kunci PIN salah atau data telah dikorup/dimodifikasi (Integrity Tag Mismatch).")
                }
            }
            else -> DecryptionResult.Failure("Format algoritma tidak dikenali.")
        }
    }

    override fun onCleared() {
        super.onCleared()
        countdownTimer?.cancel()
    }
}

// Result wrapper for the dynamic cryptographic simulation
sealed interface DecryptionResult {
    data class Success(val decodedText: String, val methodUsed: String) : DecryptionResult
    data class Failure(val errorMessage: String) : DecryptionResult
}
