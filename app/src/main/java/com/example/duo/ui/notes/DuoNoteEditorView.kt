package com.example.duo.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bounceClick
import com.example.duo.ui.theme.DuoTheme
import com.example.duo.viewmodel.DuoViewModel

@Composable
fun DuoNoteEditorView(
    viewModel: DuoViewModel,
    modifier: Modifier = Modifier
) {
    val colors = DuoTheme.colors
    val activeNote by viewModel.activeNote.collectAsState()

    var title by remember(activeNote?.id) { mutableStateOf(activeNote?.title ?: "") }
    var body by remember(activeNote?.id) { mutableStateOf(activeNote?.body ?: "") }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val wordCount = remember(body) {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) 0 else trimmed.split("\\s+".toRegex()).size
    }

    // Auto-save on every edit
    fun saveDraft(newTitle: String, newBody: String) {
        title = newTitle
        body = newBody
        viewModel.updateNoteDraft(newTitle, newBody)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(bottom = 76.dp) // space for bottom dock
    ) {
        // --- TITLE INPUT ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            if (title.isEmpty()) {
                Text(
                    text = "Note title",
                    color = colors.textFaint,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
            }
            BasicTextField(
                value = title,
                onValueChange = { saveDraft(it, body) },
                singleLine = true,
                cursorBrush = SolidColor(colors.accent),
                textStyle = TextStyle(
                    color = colors.text,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // --- SUBTLE DIVIDER ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(colors.strokeStrong, Color.Transparent)
                    )
                )
                .padding(vertical = 4.dp)
        )

        // --- BODY TEXT AREA ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 10.dp)
        ) {
            if (body.isEmpty()) {
                Text(
                    text = "Start writing…",
                    color = colors.textFaint,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 26.sp
                )
            }
            BasicTextField(
                value = body,
                onValueChange = { saveDraft(title, it) },
                cursorBrush = SolidColor(colors.accent),
                textStyle = TextStyle(
                    color = colors.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 26.sp
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            )
        }

        // --- BOTTOM EDITOR STATUS BAR ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Saved status tag
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Saved automatically",
                    color = colors.green,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Word count and Delete button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "$wordCount words",
                    color = colors.textFaint,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )

                // Delete Button
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(colors.danger.copy(alpha = 0.12f))
                        .border(1.dp, colors.danger.copy(alpha = 0.35f), RoundedCornerShape(13.dp))
                        .bounceClick { showDeleteDialog = true },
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
