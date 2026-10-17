package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.AudioController
import com.example.model.*
import com.example.viewmodel.MusicViewModel

@Composable
fun TrimModal(
    viewModel: MusicViewModel,
    theme: NexoTheme
) {
    val song = viewModel.selectedSongForAction.collectAsState().value ?: return
    val duration = AudioController.duration.collectAsState().value

    val defaultTotalSec = if (duration > 0) duration / 1000 else 180
    val origEndSec = if (song.trimEnd > 0) song.trimEnd / 1000 else defaultTotalSec
    val origStartSec = song.trimStart / 1000

    var startText by remember(song) { mutableStateOf(formatSeconds(origStartSec)) }
    var endText by remember(song) { mutableStateOf(formatSeconds(origEndSec)) }

    Dialog(
        onDismissRequest = { viewModel.showTrimModal.value = false },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .width(320.dp)
                .clip(RoundedCornerShape(25.dp))
                .border(2.dp, theme.primaryColor, RoundedCornerShape(25.dp)),
            color = theme.cardColor,
            shape = RoundedCornerShape(25.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCut,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Trim Song",
                        color = theme.textColor,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(theme.tabLineColor.copy(alpha = 0.3f))
                        .border(1.dp, theme.subTextColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "🎵 Default Original Time:",
                            color = theme.subTextColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "00:00 - ${formatSeconds(defaultTotalSec)}",
                            color = theme.primaryColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Start Time",
                            color = theme.subTextColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = startText,
                            onValueChange = { startText = it },
                            placeholder = { Text("00:00") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "End Time",
                            color = theme.subTextColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = endText,
                            onValueChange = { endText = it },
                            placeholder = { Text("03:00") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.showTrimModal.value = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = theme.textColor)
                    }
                    Button(
                        onClick = {
                            val startSec = parseTimeToSec(startText)
                            val endSec = parseTimeToSec(endText)
                            if (endSec <= startSec) {
                                viewModel.showToast("Error: End Time > Start Time")
                            } else {
                                viewModel.saveTrim(startSec, endSec)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primaryColor),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save", color = if (theme.isGlass) Color.Black else Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun VolStepModal(
    viewModel: MusicViewModel,
    theme: NexoTheme
) {
    val curStep = AudioController.volumeStep.collectAsState().value
    var stepText by remember(curStep) { mutableStateOf("$curStep") }

    Dialog(onDismissRequest = { viewModel.showVolModal.value = false }) {
        Surface(
            modifier = Modifier
                .width(280.dp)
                .clip(RoundedCornerShape(25.dp))
                .border(2.dp, theme.primaryColor, RoundedCornerShape(25.dp)),
            color = theme.cardColor,
            shape = RoundedCornerShape(25.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Volume Step",
                    color = theme.textColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Enter amount (1-20%)",
                    color = theme.subTextColor,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = stepText,
                    onValueChange = { stepText = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.showVolModal.value = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = theme.textColor)
                    }
                    Button(
                        onClick = {
                            val step = stepText.toIntOrNull() ?: 5
                            viewModel.saveVolumeStep(step)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primaryColor),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save", color = if (theme.isGlass) Color.Black else Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun ColorPickerModal(
    viewModel: MusicViewModel,
    theme: NexoTheme
) {
    val mode = viewModel.colorModalMode.collectAsState().value
    val title = when (mode) {
        "mood_theme" -> "Mood Color"
        "global" -> "App Color"
        else -> "Song Glow"
    }

    Dialog(onDismissRequest = { viewModel.showColorModal.value = false }) {
        Surface(
            modifier = Modifier
                .width(300.dp)
                .clip(RoundedCornerShape(25.dp))
                .border(2.dp, theme.primaryColor, RoundedCornerShape(25.dp)),
            color = theme.cardColor,
            shape = RoundedCornerShape(25.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    color = theme.textColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(14.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.height(130.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(AestheticColors) { hex ->
                        val color = parseHexColor(hex)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                .clickable { viewModel.applyColor(hex) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.showColorModal.value = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = theme.textColor)
                    }
                    Button(
                        onClick = { viewModel.resetColor() },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primaryColor),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset", color = if (theme.isGlass) Color.Black else Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun SleepTimerModal(
    viewModel: MusicViewModel,
    theme: NexoTheme
) {
    var minutesText by remember { mutableStateOf("30") }

    Dialog(onDismissRequest = { viewModel.showSleepModal.value = false }) {
        Surface(
            modifier = Modifier
                .width(280.dp)
                .clip(RoundedCornerShape(25.dp))
                .border(2.dp, theme.primaryColor, RoundedCornerShape(25.dp)),
            color = theme.cardColor,
            shape = RoundedCornerShape(25.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Sleep Timer",
                    color = theme.textColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Stop music after X minutes",
                    color = theme.subTextColor,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    placeholder = { Text("e.g. 30") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.showSleepModal.value = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = theme.textColor)
                    }
                    Button(
                        onClick = {
                            val mins = minutesText.toIntOrNull() ?: 30
                            AudioController.setSleepTimer(mins)
                            viewModel.showSleepModal.value = false
                            viewModel.showToast("⏳ Sleep timer set for $mins mins")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primaryColor),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Start", color = if (theme.isGlass) Color.Black else Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun LyricsModal(
    viewModel: MusicViewModel,
    theme: NexoTheme
) {
    val song = viewModel.selectedSongForAction.collectAsState().value ?: return
    var lyricsText by remember(song) { mutableStateOf(song.lyrics ?: "") }

    Dialog(onDismissRequest = { viewModel.showLyricsModal.value = false }) {
        Surface(
            modifier = Modifier
                .width(320.dp)
                .clip(RoundedCornerShape(25.dp))
                .border(2.dp, theme.primaryColor, RoundedCornerShape(25.dp)),
            color = theme.cardColor,
            shape = RoundedCornerShape(25.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Lyrics / Notes",
                    color = theme.textColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = lyricsText,
                    onValueChange = { lyricsText = it },
                    placeholder = { Text("Type lyrics or notes here...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.showLyricsModal.value = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = theme.textColor)
                    }
                    Button(
                        onClick = { viewModel.saveLyrics(lyricsText) },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primaryColor),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save", color = if (theme.isGlass) Color.Black else Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun DeleteModal(
    viewModel: MusicViewModel,
    theme: NexoTheme
) {
    val delType = viewModel.deleteType.collectAsState().value
    val title = when (delType) {
        "song" -> "Delete Permanently?"
        "remove_from_mood" -> "Remove from Mood?"
        else -> "Delete Mood?"
    }
    val desc = when (delType) {
        "song" -> "This deletes the item entirely."
        "remove_from_mood" -> "Item remains in Main Library."
        else -> "Songs moved to Library."
    }

    Dialog(onDismissRequest = { viewModel.showDeleteModal.value = false }) {
        Surface(
            modifier = Modifier
                .width(280.dp)
                .clip(RoundedCornerShape(25.dp))
                .border(2.dp, theme.primaryColor, RoundedCornerShape(25.dp)),
            color = theme.cardColor,
            shape = RoundedCornerShape(25.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    color = theme.textColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = desc,
                    color = theme.subTextColor,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.showDeleteModal.value = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = theme.textColor)
                    }
                    Button(
                        onClick = { viewModel.executeDelete() },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primaryColor),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Confirm", color = if (theme.isGlass) Color.Black else Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun ConvertModal(
    viewModel: MusicViewModel,
    theme: NexoTheme
) {
    Dialog(onDismissRequest = { /* non-cancelable during conversion */ }) {
        Surface(
            modifier = Modifier
                .width(280.dp)
                .clip(RoundedCornerShape(25.dp))
                .border(2.dp, theme.primaryColor, RoundedCornerShape(25.dp)),
            color = theme.cardColor,
            shape = RoundedCornerShape(25.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Converting Video...",
                    color = theme.textColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Extracting audio stream. Please wait.",
                    color = theme.subTextColor,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                CircularProgressIndicator(
                    color = theme.primaryColor,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(44.dp)
                )
            }
        }
    }
}

@Composable
fun FxPopup(
    viewModel: MusicViewModel,
    theme: NexoTheme
) {
    val sliderVal by AudioController.fxSliderValue.collectAsState()
    val speedLimit by AudioController.fxSpeedLimit.collectAsState()
    val actualSpeed by AudioController.actualSpeed.collectAsState()

    Dialog(onDismissRequest = { viewModel.showFxPopup.value = false }) {
        Surface(
            modifier = Modifier
                .width(300.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(2.dp, theme.primaryColor, RoundedCornerShape(20.dp)),
            color = theme.cardColor,
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🔥 Voice Effect",
                        color = theme.primaryColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = { AudioController.resetFX() },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primaryColor),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("RESET", color = if (theme.isGlass) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Max Speed Limit:",
                        color = theme.textColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2.0f, 3.0f, 4.0f, 5.0f).forEach { limit ->
                            val selected = speedLimit == limit
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) theme.primaryColor else Color.Gray.copy(alpha = 0.2f))
                                    .clickable { AudioController.setFxLimit(limit) }
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "${limit.toInt()}x",
                                    color = if (selected) Color.White else theme.textColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Centered slider [-100 to 100]
                Slider(
                    value = sliderVal.toFloat(),
                    onValueChange = { AudioController.updateFX(it.toInt()) },
                    valueRange = -100f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = theme.primaryColor,
                        activeTrackColor = theme.primaryColor,
                        inactiveTrackColor = theme.tabLineColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Slow", color = theme.subTextColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (sliderVal == 0) "1.00x (Normal)" else "${String.format("%.2f", actualSpeed)}x",
                        color = theme.primaryColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Fast", color = theme.subTextColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SettingsPopup(
    viewModel: MusicViewModel,
    theme: NexoTheme
) {
    val autoSyncEnabled = viewModel.autoSyncManager.isAutoSyncEnabled

    Dialog(onDismissRequest = { viewModel.showSettingsPopup.value = false }) {
        Surface(
            modifier = Modifier
                .width(280.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, theme.tabLineColor, RoundedCornerShape(20.dp)),
            color = theme.cardColor,
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                // Change App Color / Mood Color
                MenuItemRow(
                    icon = Icons.Filled.ColorLens,
                    text = if (viewModel.activeMood.collectAsState().value != null) "Change Mood Color" else "Change App Color",
                    theme = theme,
                    onClick = {
                        viewModel.showSettingsPopup.value = false
                        viewModel.colorModalMode.value = if (viewModel.activeMood.value != null) "mood_theme" else "global"
                        viewModel.showColorModal.value = true
                    }
                )

                // Dark Mode Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.toggleDarkMode() }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.DarkMode,
                        contentDescription = null,
                        tint = theme.textColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Dark Mode", color = theme.textColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.weight(1f))
                    Switch(
                        checked = theme.isDark,
                        onCheckedChange = { viewModel.toggleDarkMode() },
                        colors = SwitchDefaults.colors(checkedThumbColor = theme.primaryColor)
                    )
                }

                // Sleep Timer
                MenuItemRow(
                    icon = Icons.Filled.Timer,
                    text = "Sleep Timer",
                    theme = theme,
                    onClick = {
                        viewModel.showSettingsPopup.value = false
                        viewModel.showSleepModal.value = true
                    }
                )

                // More Themes
                MenuItemRow(
                    icon = Icons.Filled.Palette,
                    text = "More Themes >",
                    theme = theme,
                    onClick = {
                        viewModel.showSettingsPopup.value = false
                        viewModel.showThemesPopup.value = true
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = theme.tabLineColor)

                // Auto Sync Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            viewModel.autoSyncManager.isAutoSyncEnabled = !autoSyncEnabled
                            viewModel.showToast(if (!autoSyncEnabled) "⚡ Auto-sync enabled on launch" else "Auto-sync disabled")
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Sync,
                        contentDescription = null,
                        tint = theme.textColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Auto Sync Music", color = theme.textColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.weight(1f))
                    Switch(
                        checked = autoSyncEnabled,
                        onCheckedChange = {
                            viewModel.autoSyncManager.isAutoSyncEnabled = it
                            viewModel.showToast(if (it) "⚡ Auto-sync enabled on launch" else "Auto-sync disabled")
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = theme.primaryColor)
                    )
                }

                // Manual Sync Now button
                MenuItemRow(
                    icon = Icons.Filled.CloudSync,
                    text = "⚡ Sync Music Now",
                    theme = theme,
                    onClick = {
                        viewModel.showSettingsPopup.value = false
                        viewModel.manualSyncNow()
                    }
                )
            }
        }
    }
}

@Composable
fun ThemesPopup(
    viewModel: MusicViewModel,
    theme: NexoTheme
) {
    Dialog(onDismissRequest = { viewModel.showThemesPopup.value = false }) {
        Surface(
            modifier = Modifier
                .width(300.dp)
                .heightIn(max = 440.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, theme.tabLineColor, RoundedCornerShape(20.dp)),
            color = theme.cardColor,
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "🔄 Reset to Default Theme",
                    color = theme.primaryColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.setTheme("ios-glass", resetColor = true) }
                        .padding(vertical = 10.dp)
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = theme.tabLineColor)

                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(AllThemes) { th ->
                        val isSelected = th.id == theme.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) theme.primaryColor.copy(alpha = 0.15f) else Color.Transparent)
                                .clickable { viewModel.setTheme(th.id, resetColor = true) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = th.name,
                                color = if (isSelected) theme.primaryColor else theme.textColor,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SongMenuPopup(
    viewModel: MusicViewModel,
    theme: NexoTheme
) {
    val song = viewModel.selectedSongForAction.collectAsState().value ?: return
    val isConverted = song.isConverted
    val inMood = viewModel.activeMood.collectAsState().value != null

    var isRenaming by remember { mutableStateOf(false) }
    var renameInput by remember(song) { mutableStateOf(song.title) }

    Dialog(onDismissRequest = { viewModel.showSongMenuPopup.value = false }) {
        Surface(
            modifier = Modifier
                .width(260.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, theme.tabLineColor, RoundedCornerShape(20.dp)),
            color = theme.cardColor,
            shape = RoundedCornerShape(20.dp)
        ) {
            if (isRenaming) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Rename Song", color = theme.textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { isRenaming = false }) { Text("Cancel") }
                        TextButton(onClick = {
                            viewModel.renameSong(song, renameInput)
                            viewModel.showSongMenuPopup.value = false
                        }) { Text("Save") }
                    }
                }
            } else {
                Column(modifier = Modifier.padding(10.dp)) {
                    MenuItemRow(
                        icon = Icons.Filled.Edit,
                        text = "Rename",
                        theme = theme,
                        onClick = { isRenaming = true }
                    )

                    if (!isConverted) {
                        MenuItemRow(
                            icon = Icons.Filled.Palette,
                            text = "Change Color",
                            theme = theme,
                            onClick = {
                                viewModel.showSongMenuPopup.value = false
                                viewModel.colorModalMode.value = "song"
                                viewModel.showColorModal.value = true
                            }
                        )
                    }

                    MenuItemRow(
                        icon = Icons.Filled.Notes,
                        text = "Notes / Lyrics",
                        theme = theme,
                        onClick = {
                            viewModel.showSongMenuPopup.value = false
                            viewModel.showLyricsModal.value = true
                        }
                    )

                    MenuItemRow(
                        icon = Icons.Filled.Favorite,
                        text = if (song.isFavorite) "Unfavorite" else "Favorite",
                        theme = theme,
                        onClick = {
                            viewModel.showSongMenuPopup.value = false
                            viewModel.toggleFavorite(song)
                        }
                    )

                    if (isConverted) {
                        MenuItemRow(
                            icon = Icons.Filled.Folder,
                            text = "Move to Library",
                            theme = theme,
                            onClick = { viewModel.copyConvertedToLibrary(song) }
                        )
                    } else {
                        MenuItemRow(
                            icon = Icons.Filled.Folder,
                            text = if (inMood) "Add to Other Mood" else "Add to Mood",
                            theme = theme,
                            onClick = {
                                viewModel.showSongMenuPopup.value = false
                                viewModel.showMoveMenuPopup.value = true
                            }
                        )
                    }

                    MenuItemRow(
                        icon = Icons.Filled.Delete,
                        text = if (inMood) "Remove from Mood" else "Delete Permanently",
                        theme = theme,
                        textColor = theme.primaryColor,
                        onClick = {
                            viewModel.showSongMenuPopup.value = false
                            viewModel.deleteType.value = if (inMood) "remove_from_mood" else "song"
                            viewModel.showDeleteModal.value = true
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun MoodMenuPopup(
    viewModel: MusicViewModel,
    theme: NexoTheme
) {
    val mood = viewModel.selectedMoodForAction.collectAsState().value ?: return

    var isRenaming by remember { mutableStateOf(false) }
    var renameInput by remember(mood) { mutableStateOf(mood.name) }

    Dialog(onDismissRequest = { viewModel.showMoodMenuPopup.value = false }) {
        Surface(
            modifier = Modifier
                .width(260.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, theme.tabLineColor, RoundedCornerShape(20.dp)),
            color = theme.cardColor,
            shape = RoundedCornerShape(20.dp)
        ) {
            if (isRenaming) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Rename Mood", color = theme.textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { isRenaming = false }) { Text("Cancel") }
                        TextButton(onClick = {
                            viewModel.renameMood(mood, renameInput)
                            viewModel.showMoodMenuPopup.value = false
                        }) { Text("Save") }
                    }
                }
            } else {
                Column(modifier = Modifier.padding(10.dp)) {
                    MenuItemRow(
                        icon = Icons.Filled.Edit,
                        text = "Rename",
                        theme = theme,
                        onClick = { isRenaming = true }
                    )
                    MenuItemRow(
                        icon = Icons.Filled.Delete,
                        text = "Delete",
                        theme = theme,
                        textColor = theme.primaryColor,
                        onClick = {
                            viewModel.showMoodMenuPopup.value = false
                            viewModel.deleteType.value = "mood"
                            viewModel.showDeleteModal.value = true
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun MoveMenuPopup(
    viewModel: MusicViewModel,
    theme: NexoTheme
) {
    val song = viewModel.selectedSongForAction.collectAsState().value ?: return
    val moods by viewModel.moods.collectAsState()

    Dialog(onDismissRequest = { viewModel.showMoveMenuPopup.value = false }) {
        Surface(
            modifier = Modifier
                .width(280.dp)
                .heightIn(max = 350.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, theme.tabLineColor, RoundedCornerShape(20.dp)),
            color = theme.cardColor,
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Add to Mood",
                    color = theme.textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                if (moods.isEmpty()) {
                    Text(
                        text = "No moods created yet",
                        color = theme.subTextColor,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(moods) { mood ->
                            MenuItemRow(
                                icon = Icons.Filled.Folder,
                                text = mood.name,
                                theme = theme,
                                onClick = { viewModel.addSongToMood(song.id, mood.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuItemRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    theme: NexoTheme,
    textColor: Color? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor ?: theme.textColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            color = textColor ?: theme.textColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun formatSeconds(sec: Int): String {
    val m = sec / 60
    val s = sec % 60
    return String.format("%02d:%02d", m, s)
}

private fun parseTimeToSec(input: String): Int {
    return try {
        val parts = input.split(":")
        if (parts.size == 2) {
            parts[0].trim().toInt() * 60 + parts[1].trim().toInt()
        } else {
            input.trim().toInt()
        }
    } catch (_: Exception) {
        0
    }
}
