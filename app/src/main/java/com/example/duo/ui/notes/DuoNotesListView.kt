package com.example.duo.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bounceClick
import com.example.duo.model.NoteEntity
import com.example.duo.ui.theme.DuoPalettes
import com.example.duo.ui.theme.DuoTheme
import com.example.duo.viewmodel.DuoViewModel

@Composable
fun DuoNotesListView(
    viewModel: DuoViewModel,
    modifier: Modifier = Modifier
) {
    val colors = DuoTheme.colors
    val notes by viewModel.allNotes.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val sortMode by viewModel.sortMode.collectAsState()

    // Filter and sort notes
    val filteredNotes = remember(notes, searchQuery, sortMode) {
        val q = searchQuery.trim().lowercase()
        val baseList = if (q.isEmpty()) {
            notes
        } else {
            notes.filter {
                it.title.lowercase().contains(q) || it.body.lowercase().contains(q)
            }
        }

        when (sortMode) {
            "new" -> baseList.sortedByDescending { it.updatedAt }
            "old" -> baseList.sortedBy { it.updatedAt }
            "az" -> baseList.sortedBy { it.title.ifEmpty { "Untitled" }.lowercase() }
            else -> {
                // "pinned": starred first, then by updatedAt descending
                baseList.sortedWith(
                    compareByDescending<NoteEntity> { it.isStarred }
                        .thenByDescending { it.updatedAt }
                )
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp)
        ) {
            // --- SEARCH BAR ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(100.dp),
                        ambientColor = Color.Black.copy(alpha = 0.15f),
                        spotColor = Color.Black.copy(alpha = 0.15f)
                    )
                    .clip(RoundedCornerShape(100.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.stroke, RoundedCornerShape(100.dp))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search",
                    tint = colors.textFaint,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search your notes…",
                            color = colors.textFaint,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.searchQuery.value = it },
                        singleLine = true,
                        cursorBrush = SolidColor(colors.accent),
                        textStyle = TextStyle(
                            color = colors.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Count badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(colors.surface2)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (searchQuery.isNotEmpty()) "${filteredNotes.size}/${notes.size}" else "${notes.size}",
                        color = colors.textFaint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // --- NOTES LIST ---
            if (filteredNotes.isEmpty()) {
                // Empty state
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(30.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(90.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(colors.accent.copy(alpha = 0.14f))
                                .border(1.dp, colors.strokeStrong, RoundedCornerShape(28.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Description,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(40.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = if (searchQuery.isNotEmpty()) "Nothing matched" else "No notes yet",
                            color = colors.text,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = if (searchQuery.isNotEmpty()) "Try a different search keyword." else "Tap the + button to write your first note.",
                            color = colors.textDim,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (sortMode == "pinned") {
                        val pinnedList = filteredNotes.filter { it.isStarred }
                        val otherList = filteredNotes.filter { !it.isStarred }

                        if (pinnedList.isNotEmpty()) {
                            item {
                                Text(
                                    text = "PINNED",
                                    color = colors.textFaint,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.4.sp,
                                    modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 4.dp)
                                )
                            }
                            items(pinnedList, key = { it.id }) { note ->
                                NoteCard(note = note, onClick = { viewModel.openNote(note) })
                            }
                        }

                        if (otherList.isNotEmpty()) {
                            item {
                                Text(
                                    text = "ALL NOTES",
                                    color = colors.textFaint,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.4.sp,
                                    modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
                                )
                            }
                            items(otherList, key = { it.id }) { note ->
                                NoteCard(note = note, onClick = { viewModel.openNote(note) })
                            }
                        }
                    } else {
                        val headerLabel = when (sortMode) {
                            "az" -> "A – Z"
                            "old" -> "OLDEST FIRST"
                            else -> "NEWEST FIRST"
                        }
                        item {
                            Text(
                                text = headerLabel,
                                color = colors.textFaint,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.4.sp,
                                modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 4.dp)
                            )
                        }
                        items(filteredNotes, key = { it.id }) { note ->
                            NoteCard(note = note, onClick = { viewModel.openNote(note) })
                        }
                    }
                }
            }
        }

        // --- FLOATING ACTION BUTTON (+) ---
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = 86.dp)
                .size(60.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(22.dp),
                    ambientColor = colors.accent.copy(alpha = 0.5f),
                    spotColor = colors.accent.copy(alpha = 0.6f)
                )
                .clip(RoundedCornerShape(22.dp))
                .background(colors.accentBrush)
                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                .bounceClick { viewModel.createNewNote() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "New note",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun NoteCard(
    note: NoteEntity,
    onClick: () -> Unit
) {
    val colors = DuoTheme.colors
    val palette = DuoPalettes[note.colorIndex % DuoPalettes.size]
    val wordCount = remember(note.body) {
        val trimmed = note.body.trim()
        if (trimmed.isEmpty()) 0 else trimmed.split("\\s+".toRegex()).size
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = Color.Black.copy(alpha = 0.15f),
                spotColor = Color.Black.copy(alpha = 0.15f)
            )
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, colors.stroke, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(15.dp)
    ) {
        // Left gradient accent bar
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(3.5.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(palette.first, palette.second)))
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Note icon badge
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.first.copy(alpha = if (colors.isLight) 0.15f else 0.25f))
                    .border(1.dp, palette.first.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Description,
                    contentDescription = null,
                    tint = palette.first,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(13.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Title row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (note.isStarred) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Pinned",
                            tint = colors.amber,
                            modifier = Modifier
                                .size(14.dp)
                                .padding(end = 4.dp)
                        )
                    }
                    Text(
                        text = note.title.ifEmpty { "Untitled" },
                        color = colors.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Body preview (2 lines clamp)
                if (note.body.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val cleanPreview = remember(note.body) {
                        note.body
                            .replace("[x] ", "✓ ")
                            .replace("[X] ", "✓ ")
                            .replace("[ ] ", "○ ")
                            .replace("\n", "  ·  ")
                    }
                    Text(
                        text = cleanPreview,
                        color = colors.textDim,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(7.dp))

                // Meta row: relative time and word count
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = formatRelativeTime(note.updatedAt),
                        color = colors.textFaint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(colors.textFaint)
                    )
                    Text(
                        text = "$wordCount words",
                        color = colors.textFaint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

fun formatRelativeTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val minute = 60_000L
    val hour = 3_600_000L
    val day = 86_400_000L

    return when {
        diff < minute -> "just now"
        diff < hour -> "${diff / minute}m ago"
        diff < day -> "${diff / hour}h ago"
        diff < day * 7 -> "${diff / day}d ago"
        else -> {
            val date = java.util.Date(timestamp)
            val sdf = java.text.SimpleDateFormat("d MMM", java.util.Locale.getDefault())
            sdf.format(date)
        }
    }
}
