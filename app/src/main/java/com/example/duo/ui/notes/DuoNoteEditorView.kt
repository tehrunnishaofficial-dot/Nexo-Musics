package com.example.duo.ui.notes

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bounceClick
import com.example.duo.ui.theme.DuoTheme
import com.example.duo.util.SoundManager
import com.example.duo.viewmodel.DuoViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class EditorChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    var text: String,
    var isChecked: Boolean
)

@Composable
fun DuoNoteEditorView(
    viewModel: DuoViewModel,
    modifier: Modifier = Modifier
) {
    val colors = DuoTheme.colors
    val activeNote by viewModel.activeNote.collectAsState()

    var title by remember(activeNote?.id) { mutableStateOf(activeNote?.title ?: "") }
    var rawBody by remember(activeNote?.id) { mutableStateOf(activeNote?.body ?: "") }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Detect if this note has checklist lines
    var isChecklistMode by remember(activeNote?.id) {
        val b = activeNote?.body ?: ""
        mutableStateOf(b.lines().any { it.startsWith("[x] ") || it.startsWith("[ ] ") || it.startsWith("✓ ") || it.startsWith("○ ") })
    }

    // Mutable list of checklist items
    val checklistItems = remember(activeNote?.id, isChecklistMode) {
        mutableStateListOf<EditorChecklistItem>().apply {
            if (isChecklistMode) {
                val lines = rawBody.lines()
                if (lines.isEmpty() || (lines.size == 1 && lines[0].isBlank())) {
                    add(EditorChecklistItem(text = "", isChecked = false))
                } else {
                    lines.forEach { line ->
                        when {
                            line.startsWith("[x] ") -> add(EditorChecklistItem(text = line.removePrefix("[x] "), isChecked = true))
                            line.startsWith("[X] ") -> add(EditorChecklistItem(text = line.removePrefix("[X] "), isChecked = true))
                            line.startsWith("[ ] ") -> add(EditorChecklistItem(text = line.removePrefix("[ ] "), isChecked = false))
                            line.startsWith("✓ ") -> add(EditorChecklistItem(text = line.removePrefix("✓ "), isChecked = true))
                            line.startsWith("○ ") -> add(EditorChecklistItem(text = line.removePrefix("○ "), isChecked = false))
                            line.isNotBlank() -> add(EditorChecklistItem(text = line, isChecked = false))
                        }
                    }
                }
            }
        }
    }

    fun serializeChecklist(): String {
        return checklistItems.joinToString("\n") { item ->
            if (item.isChecked) "[x] ${item.text}" else "[ ] ${item.text}"
        }
    }

    // Auto-save on every edit
    fun saveDraft(newTitle: String, newBody: String) {
        title = newTitle
        rawBody = newBody
        viewModel.updateNoteDraft(newTitle, newBody)
    }

    val totalCharCount = remember(title, rawBody, checklistItems.size) {
        if (isChecklistMode) {
            checklistItems.sumOf { it.text.length }
        } else {
            rawBody.length
        }
    }

    val dateFormatted = remember(activeNote?.updatedAt) {
        val dt = Date(activeNote?.updatedAt ?: System.currentTimeMillis())
        val sdf = SimpleDateFormat("dd/MM/yyyy, h:mm a", Locale.getDefault())
        sdf.format(dt)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(bottom = 76.dp) // space for bottom dock
    ) {
        // --- SUBTITLE METADATA (Matching Screenshot: Date, Time | Char count | Uncategorised) ---
        Text(
            text = "$dateFormatted | $totalCharCount | Uncategorised",
            color = colors.textFaint,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
        )

        // --- TITLE INPUT (Placeholder "Heading" matching Screenshot 1) ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            if (title.isEmpty()) {
                Text(
                    text = "Heading",
                    color = colors.textFaint.copy(alpha = 0.65f),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
            }
            BasicTextField(
                value = title,
                onValueChange = {
                    val currentBody = if (isChecklistMode) serializeChecklist() else rawBody
                    saveDraft(it, currentBody)
                },
                singleLine = true,
                cursorBrush = SolidColor(colors.accent),
                textStyle = TextStyle(
                    color = colors.text,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- CONTENT AREA (CHECKLIST OR PLAIN TEXT) ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (isChecklistMode) {
                // --- CIRCULAR CHECKLIST VIEW (Matching Screenshot 2 exactly!) ---
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp)
                ) {
                    checklistItems.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Gol Circle Tick Button (Screenshot 2: Checked is filled Amber circle with white tick; Unchecked is hollow circle)
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (item.isChecked) colors.amber else Color.Transparent)
                                    .border(
                                        width = 2.dp,
                                        color = if (item.isChecked) colors.amber else colors.strokeStrong,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        val newChecked = !item.isChecked
                                        checklistItems[index] = item.copy(isChecked = newChecked)
                                        if (newChecked) SoundManager.playCheck() else SoundManager.playTap()
                                        saveDraft(title, serializeChecklist())
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (item.isChecked) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Checked",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            // Text for checklist item
                            Box(modifier = Modifier.weight(1f)) {
                                if (item.text.isEmpty()) {
                                    Text(
                                        text = "List item",
                                        color = colors.textFaint.copy(alpha = 0.5f),
                                        fontSize = 16.5.sp
                                    )
                                }
                                BasicTextField(
                                    value = item.text,
                                    onValueChange = { newTxt ->
                                        checklistItems[index] = item.copy(text = newTxt)
                                        saveDraft(title, serializeChecklist())
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    keyboardActions = KeyboardActions(
                                        onNext = {
                                            SoundManager.playAdd()
                                            checklistItems.add(index + 1, EditorChecklistItem(text = "", isChecked = false))
                                            saveDraft(title, serializeChecklist())
                                        }
                                    ),
                                    cursorBrush = SolidColor(colors.accent),
                                    textStyle = TextStyle(
                                        color = if (item.isChecked) colors.textFaint else colors.text,
                                        fontSize = 16.5.sp,
                                        textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                        fontWeight = if (item.isChecked) FontWeight.Normal else FontWeight.Medium
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Delete button for this item
                            IconButton(
                                onClick = {
                                    SoundManager.playDelete()
                                    if (checklistItems.size > 1) {
                                        checklistItems.removeAt(index)
                                    } else {
                                        checklistItems[0] = EditorChecklistItem(text = "", isChecked = false)
                                    }
                                    saveDraft(title, serializeChecklist())
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Delete item",
                                    tint = colors.textFaint.copy(alpha = 0.6f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // "+ Add item" Button
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                SoundManager.playAdd()
                                checklistItems.add(EditorChecklistItem(text = "", isChecked = false))
                                saveDraft(title, serializeChecklist())
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add item",
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add item",
                            color = colors.accent,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                // --- PLAIN TEXT MULTILINE EDITOR ---
                if (rawBody.isEmpty()) {
                    Text(
                        text = "Start writing…",
                        color = colors.textFaint.copy(alpha = 0.6f),
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 26.sp
                    )
                }
                BasicTextField(
                    value = rawBody,
                    onValueChange = { saveDraft(title, it) },
                    cursorBrush = SolidColor(colors.accent),
                    textStyle = TextStyle(
                        color = colors.text,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 26.sp
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                )
            }
        }

        // --- SCREENSHOT TOOLBAR (Circular Check Icon, Aa, Mic, Camera, Pen) ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = RoundedCornerShape(18.dp),
                    ambientColor = Color.Black.copy(alpha = 0.1f),
                    spotColor = Color.Black.copy(alpha = 0.1f)
                )
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface)
                .border(1.dp, colors.stroke, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. GOL CIRCLE TICK BUTTON (From Screenshot 1 & 2!)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isChecklistMode) colors.amber.copy(alpha = 0.22f) else Color.Transparent)
                        .border(
                            width = if (isChecklistMode) 1.5.dp else 1.dp,
                            color = if (isChecklistMode) colors.amber else colors.strokeStrong,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .bounceClick {
                            val newMode = !isChecklistMode
                            isChecklistMode = newMode
                            if (newMode) {
                                SoundManager.playCheck()
                                if (checklistItems.isEmpty()) {
                                    val lines = rawBody.lines().filter { it.isNotBlank() }
                                    if (lines.isEmpty()) {
                                        checklistItems.add(EditorChecklistItem(text = "", isChecked = false))
                                    } else {
                                        lines.forEach { l ->
                                            checklistItems.add(EditorChecklistItem(text = l, isChecked = false))
                                        }
                                    }
                                }
                                saveDraft(title, serializeChecklist())
                            } else {
                                SoundManager.playTap()
                                val plainText = checklistItems.joinToString("\n") { it.text }
                                saveDraft(title, plainText)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Checklist mode",
                        tint = if (isChecklistMode) colors.amber else colors.textDim,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // 2. Aa (Text formatting)
                IconButton(
                    onClick = {
                        SoundManager.playTap()
                        viewModel.showToast("Text formatting")
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Text(
                        text = "Aa",
                        color = colors.textDim,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 3. Microphone
                IconButton(
                    onClick = {
                        SoundManager.playTap()
                        viewModel.showToast("Voice notes coming soon")
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Voice note",
                        tint = colors.textDim,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 4. Camera
                IconButton(
                    onClick = {
                        SoundManager.playTap()
                        viewModel.showToast("Photo attachment")
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhotoCamera,
                        contentDescription = "Camera",
                        tint = colors.textDim,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 5. Pen / Draw
                IconButton(
                    onClick = {
                        SoundManager.playTap()
                        viewModel.showToast("Drawing canvas")
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Draw",
                        tint = colors.textDim,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 6. Delete note button (danger)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.danger.copy(alpha = 0.12f))
                        .border(1.dp, colors.danger.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .bounceClick {
                            SoundManager.playDelete()
                            showDeleteDialog = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete note",
                        tint = colors.danger,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    // Delete confirmation dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = {
                Text(
                    text = "Delete Note?",
                    color = colors.text,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete this note? This action cannot be undone.",
                    color = colors.textDim
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteCurrentNote()
                    }
                ) {
                    Text("Delete", color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = colors.textDim)
                }
            },
            containerColor = if (colors.isLight) Color.White else Color(0xFF181828),
            shape = RoundedCornerShape(20.dp)
        )
    }
}
