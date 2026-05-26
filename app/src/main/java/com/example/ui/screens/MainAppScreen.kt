package com.example.ui.screens

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.ui.theme.*
import com.example.data.SecureNote
import com.example.ui.DecryptionResult
import com.example.ui.NoteViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    modifier: Modifier = Modifier,
    viewModel: NoteViewModel = viewModel()
) {
    val isPinSetup by viewModel.isPinSetup.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        AnimatedContent(
            targetState = Pair(isPinSetup, isUnlocked),
            transitionSpec = {
                fadeIn() togetherWith fadeOut()
            },
            label = "ScreenTransition"
        ) { (setup, unlocked) ->
            when {
                !setup -> {
                    PINSetupView(
                        onSetPin = { pin -> viewModel.setupMasterPin(pin) },
                        viewModel = viewModel
                    )
                }
                setup && !unlocked -> {
                    PINAuthView(
                        viewModel = viewModel
                    )
                }
                else -> {
                    VaultDashboardView(
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
fun PINSetupView(
    onSetPin: (String) -> Unit,
    viewModel: NoteViewModel
) {
    val enteredPin by viewModel.enteredPin.collectAsState()
    val isTrivial = enteredPin == "1234" || enteredPin == "1111" || enteredPin == "0000" || enteredPin == "123456"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(30.dp))
        
        // Locked Icon Glow
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Lock Shield Icon",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "CREATE SECURE PIN",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Secure Notes Application",
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Enter a 4-6 digit PIN. This PIN secures your data.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        PINTrackerRow(enteredPin = enteredPin)

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedVisibility(visible = isTrivial) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Warning icon",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "PIN is too easy to guess. Consider using a more complex combination.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Action Buttons Setup
        Button(
            onClick = {
                if (enteredPin.length in 4..6) {
                    onSetPin(enteredPin)
                }
            },
            enabled = enteredPin.length in 4..6,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .height(48.dp)
                .testTag("apply_pin_button")
        ) {
            Text("Initialize Vault Encryption", fontWeight = FontWeight.Bold, color = Color.Black)
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Custom Numeric Keypad
        NumericKeypad(
            onDigit = { viewModel.onPinDigit(it) },
            onDelete = { viewModel.onPinBackspace() },
            onClear = { viewModel.onPinClear() }
        )
    }
}

@Composable
fun PINAuthView(
    viewModel: NoteViewModel
) {
    val enteredPin by viewModel.enteredPin.collectAsState()
    val failedAttempts by viewModel.failedAttempts.collectAsState()
    val isLockedOut by viewModel.isLockedOut.collectAsState()
    val lockoutTimeRemaining by viewModel.lockoutTimeRemaining.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(30.dp))

        // Secure Shield Glowing Indicator
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            if (isLockedOut) MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isLockedOut) Icons.Default.Warning else Icons.Default.Lock,
                contentDescription = "Lock Shield Status",
                tint = if (isLockedOut) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = if (isLockedOut) "SECURITY LOCKOUT ACTIVE" else "VAULT LOCKED",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = if (isLockedOut) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = "Database Encryption: AES-256-GCM Active",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (isLockedOut) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "🚨 ANTI BRUTE-FORCE PROTECTION",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Detected 3 consecutive authentication failures. Secure session is forcibly locked to delay automatic brute-force attempts.",
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Try again in: $lockoutTimeRemaining seconds",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.error,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        } else {
            // Standard state
            Text(
                text = "Enter your PIN to recover the AES decryption key and access your secure notes.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            PINTrackerRow(enteredPin = enteredPin)

            if (failedAttempts > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Failed attempts: $failedAttempts/3 (Max 3 times before lockout)",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Check Action Button
        AnimatedVisibility(visible = !isLockedOut) {
            Button(
                onClick = { viewModel.verifyPin() },
                enabled = enteredPin.length in 4..6,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(48.dp)
                    .testTag("unlock_vault_button")
            ) {
                Text("Unlock Vault & Decrypt", fontWeight = FontWeight.Bold, color = Color.Black)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Keypad
        NumericKeypad(
            onDigit = { viewModel.onPinDigit(it) },
            onDelete = { viewModel.onPinBackspace() },
            onClear = { viewModel.onPinClear() }
        )
    }
}

// Little PIN tracker preview circles
@Composable
fun PINTrackerRow(enteredPin: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val maxDots = if (enteredPin.length > 4) enteredPin.length.coerceAtLeast(6) else 6
        for (i in 0 until maxDots) {
            val isActive = i < enteredPin.length
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .border(
                        1.5.dp,
                        if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                        CircleShape
                    )
                    .background(
                        if (isActive) MaterialTheme.colorScheme.primary else Color.Transparent,
                        CircleShape
                    )
            )
        }
    }
}

// Beautiful standard keypad for high target ergonomics
@Composable
fun NumericKeypad(
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit
) {
    val buttons = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("C", "0", "⌫")
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        buttons.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                row.forEach { char ->
                    val isAction = char == "C" || char == "⌫"
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(
                                if (isAction) MaterialTheme.colorScheme.surfaceVariant
                                else MaterialTheme.colorScheme.surface
                            )
                            .clickable {
                                when (char) {
                                    "C" -> onClear()
                                    "⌫" -> onDelete()
                                    else -> onDigit(char)
                                }
                            }
                            .testTag("keypad_$char"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = char,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isAction) {
                                if (char == "C") MaterialTheme.colorScheme.tertiary
                                else MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultDashboardView(
    viewModel: NoteViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedNoteForDetail by remember { mutableStateOf<SecureNote?>(null) }
    
    val allNotes by viewModel.allNotes.collectAsState()
    val securityLogs by viewModel.securityLogs.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "SECURE VAULT",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Personal Notes",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                    }
                },
                actions = {
                    // Lock Session
                    IconButton(
                        onClick = { viewModel.lockSession() },
                        modifier = Modifier.testTag("lock_session_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Lock Session",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    // Reset Storage
                    IconButton(
                        onClick = { viewModel.resetPinAndDatabase() },
                        modifier = Modifier.testTag("reset_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset All Database",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.List, contentDescription = "Notes List") },
                    label = { Text("Notes", fontSize = 11.sp) },
                    modifier = Modifier.testTag("tab_notes")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Warning, contentDescription = "Security Log Menu") },
                    label = { Text("Activity", fontSize = 11.sp) },
                    modifier = Modifier.testTag("tab_audit_logs")
                )
            }
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.Black,
                    modifier = Modifier.testTag("add_note_fab")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Create Secure Note")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> NotesTabContent(
                    notes = allNotes,
                    onNoteSelect = { selectedNoteForDetail = it },
                    onNoteDelete = { viewModel.deleteNote(it.id) }
                )
                1 -> AuditLogsTabContent(logs = securityLogs, onClear = { viewModel.addLog("Activity log history has been cleared.") })
            }
        }
    }

    // Modal forms/dialogs
    if (showAddDialog) {
        CreateNoteDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, content, type, isLocked ->
                viewModel.addSecureNote(title, content, type, isLocked)
                showAddDialog = false
            }
        )
    }

    if (selectedNoteForDetail != null) {
        NoteDetailsDialog(
            note = selectedNoteForDetail!!,
            viewModel = viewModel,
            onDismiss = { selectedNoteForDetail = null }
        )
    }
}

@Composable
fun NotesTabContent(
    notes: List<SecureNote>,
    onNoteSelect: (SecureNote) -> Unit,
    onNoteDelete: (SecureNote) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredNotes = notes.filter {
        it.title.contains(searchQuery, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search secure notes...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Notes Icon") },
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .testTag("search_bar")
        )

        if (filteredNotes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Empty secure state icon",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (searchQuery.isNotEmpty()) "No notes found." else "Vault Empty & Encrypted",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "Please create a new note by pressing the (+) button.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(1),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredNotes, key = { it.id }) { note ->
                    NoteCardItem(
                        note = note,
                        onClick = { onNoteSelect(note) },
                        onDelete = { onNoteDelete(note) }
                    )
                }
            }
        }
    }
}

@Composable
fun NoteCardItem(
    note: SecureNote,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(note.timestamp))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("note_card_${note.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            when (note.encryptionType) {
                "AES" -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                "CAESAR" -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
            }
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = note.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_note_button_${note.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete note",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Encryption Badge
            val badgeColor: Color
            val badgeBg: Color
            val badgeText: String

            when (note.encryptionType) {
                "AES" -> {
                    badgeColor = MaterialTheme.colorScheme.primary
                    badgeBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    badgeText = "Secure (AES)"
                }
                "CAESAR" -> {
                    badgeColor = MaterialTheme.colorScheme.tertiary
                    badgeBg = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                    badgeText = "Weak System"
                }
                else -> {
                    badgeColor = MaterialTheme.colorScheme.error
                    badgeBg = MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                    badgeText = "Insecure"
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .background(badgeBg, shape = RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = dateStr,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
fun AuditLogsTabContent(
    logs: List<String>,
    onClear: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ACTIVITY LOG",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            TextButton(onClick = onClear) {
                Text("Clear Logs", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF070A0F)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (logs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "No security audit activity yet.",
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                        fontSize = 12.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                ) {
                    items(logs) { log ->
                        Text(
                            text = log,
                            color = when {
                                log.contains("[ERROR]") || log.contains("[ALERT]") -> MaterialTheme.colorScheme.error
                                log.contains("[WARNING]") || log.contains("[RISK") -> MaterialTheme.colorScheme.tertiary
                                log.contains("[SUCCESS]") || log.contains("[SUKSES]") || log.contains("[SECURE]") -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.secondary
                            },
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CreateNoteDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, type: String, isLocked: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var isLocked by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Create New Note",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Note Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input")
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Note Content") },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .testTag("note_content_input")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isLocked = !isLocked }
                ) {
                    androidx.compose.material3.Checkbox(
                        checked = isLocked,
                        onCheckedChange = { isLocked = it }
                    )
                    Text(
                        text = "Require PIN to open",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, content, "AES", isLocked) },
                enabled = title.isNotBlank() && content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("save_note_confirm")
            ) {
                Text("Save", color = Color.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// ==========================================
// E. POPUP MODAL: NOTE DETAILS & DECRYPTION SANDBOX
// ==========================================
@Composable
fun NoteDetailsDialog(
    note: SecureNote,
    viewModel: NoteViewModel,
    onDismiss: () -> Unit
) {
    var unlockSuccess by remember { mutableStateOf<Boolean?>(null) }
    var decryptedText by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }
    var isAuthFailed by remember { mutableStateOf(false) }

    LaunchedEffect(note) {
        if (!note.isLocked) {
            val res = viewModel.decryptNoteContent(note)
            when (res) {
                is DecryptionResult.Success -> {
                    decryptedText = res.decodedText
                    unlockSuccess = true
                }
                is DecryptionResult.Failure -> {
                    decryptedText = "Failed to decrypt note. PIN mismatch or data corrupted."
                    unlockSuccess = false
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Note Details",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = note.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (note.isLocked && unlockSuccess == null) {
                    Text(
                        text = "This note is protected. Please enter your PIN to view its contents.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                    )

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 6) pinInput = it },
                        label = { Text("Enter PIN") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword),
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isAuthFailed) {
                        Text(
                            text = "Incorrect PIN. Decryption failed.",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = {
                            val res = viewModel.decryptNoteContent(note, pinInput)
                            if (res is DecryptionResult.Success) {
                                decryptedText = res.decodedText
                                unlockSuccess = true
                                isAuthFailed = false
                            } else {
                                isAuthFailed = true
                            }
                        },
                        enabled = pinInput.length >= 4,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Unlock Note")
                    }
                } else if (unlockSuccess == true) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(16.dp)
                    ) {
                        Column {
                            Text(
                                text = "Confidential Content",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = decryptedText,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                } else if (unlockSuccess == false) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.15f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Failed to Open Note",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = decryptedText,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Close", color = Color.Black)
            }
        }
    )
}

// Extensions helper for layout styles
private val ColorScheme.borderChangeColor: Color
    @Composable
    get() = BorderColor
