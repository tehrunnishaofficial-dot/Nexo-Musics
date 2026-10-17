package com.example.duo.ui.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bounceClick
import com.example.duo.ui.theme.AccentOptions
import com.example.duo.ui.theme.DuoTheme
import com.example.duo.viewmodel.DuoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuoSettingsSheet(
    viewModel: DuoViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = DuoTheme.colors

    val isLightMode by viewModel.isLightMode.collectAsState()
    val accentChoice by viewModel.accentChoice.collectAsState()
    val thousandsSeparator by viewModel.thousandsSeparator.collectAsState()
    val decimalPlaces by viewModel.decimalPlaces.collectAsState()
    val hapticFeedback by viewModel.hapticFeedback.collectAsState()

    var showDeleteAllDialog by remember { mutableStateOf(false) }

    // JSON file picker for import
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val jsonString = inputStream?.bufferedReader()?.use { it.readText() }
                if (jsonString != null) {
                    val success = viewModel.importBackupJson(jsonString)
                    if (!success) {
                        viewModel.showToast("Invalid backup file")
                    }
                }
            } catch (_: Exception) {
                viewModel.showToast("Failed to read file")
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (colors.isLight) Color(0xFFF9FAFD) else Color(0xFF141422),
        contentColor = colors.text,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .width(44.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(colors.strokeStrong)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 36.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SETTINGS",
                    color = colors.textFaint,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp
                )

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.stroke, RoundedCornerShape(12.dp))
                        .bounceClick(onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = colors.textDim,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // --- SECTION 1: APPEARANCE (LIGHT MODE & ACCENT) ---
            SettingsSectionHeader(text = "APPEARANCE")

            // Light Mode Switch (User Request Requirement)
            SettingsSwitchRow(
                title = "Light Mode",
                subtitle = "Switch between Dark and Light theme",
                checked = isLightMode,
                onCheckedChange = { viewModel.toggleLightMode(it) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Accent Colors
            Text(
                text = "App accent",
                color = colors.textDim,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Auto Accent
                val isAutoSelected = accentChoice == "auto"
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            Brush.sweepGradient(
                                listOf(
                                    Color(0xFF8B5CF6), Color(0xFF22D3EE),
                                    Color(0xFFF472B6), Color(0xFFFBBF24),
                                    Color(0xFF8B5CF6)
                                )
                            )
                        )
                        .border(
                            width = if (isAutoSelected) 2.5.dp else 1.dp,
                            color = if (isAutoSelected) Color.White else colors.stroke,
                            shape = RoundedCornerShape(15.dp)
                        )
                        .bounceClick { viewModel.setAccent("auto") },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize(0.82f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (colors.isLight) Color.White.copy(alpha = 0.85f) else Color(0xCC08080E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "AUTO",
                            color = colors.text,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Preset Swatches
                AccentOptions.forEach { (key, pair) ->
                    val isSelected = accentChoice == key
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(Brush.linearGradient(listOf(pair.first, pair.second)))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) Color.White else Color.Transparent,
                                shape = RoundedCornerShape(15.dp)
                            )
                            .bounceClick { viewModel.setAccent(key) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // --- SECTION 2: CALCULATOR ---
            SettingsSectionHeader(text = "CALCULATOR")

            SettingsSwitchRow(
                title = "Thousands separator",
                subtitle = "Format as 1,000,000 instead of 1000000",
                checked = thousandsSeparator,
                onCheckedChange = { viewModel.toggleThousands(it) }
            )

            val soundEffects by viewModel.soundEffectsEnabled.collectAsState()

            SettingsSwitchRow(
                title = "Sound effects",
                subtitle = "Play audio on tap, delete, checklist tick & calculations",
                checked = soundEffects,
                onCheckedChange = { viewModel.toggleSound(it) }
            )

            SettingsSwitchRow(
                title = "Haptic feedback",
                subtitle = "Vibrate on button taps",
                checked = hapticFeedback,
                onCheckedChange = { viewModel.toggleHaptic(it) }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Decimal places
            Text(
                text = "Decimal places",
                color = colors.textDim,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))

            // Segmented Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.stroke, RoundedCornerShape(15.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val decimalOptions = listOf("auto", "0", "1", "2", "3", "4")
                decimalOptions.forEach { option ->
                    val isSelected = decimalPlaces == option
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (isSelected) colors.accent.copy(alpha = 0.35f) else Color.Transparent)
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) colors.accent.copy(alpha = 0.5f) else Color.Transparent,
                                shape = RoundedCornerShape(11.dp)
                            )
                            .clickable { viewModel.setDecimalPlaces(option) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (option == "auto") "Auto" else option,
                            color = if (isSelected) Color.White else colors.textFaint,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // --- SECTION 3: BACKUP & DATA ---
            SettingsSectionHeader(text = "BACKUP & SHARE")

            // Export JSON
            Button(
                onClick = {
                    val json = viewModel.exportBackupJson()
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, json)
                        type = "text/plain"
                    }
                    val shareIntent = Intent.createChooser(sendIntent, "Export Duo Backup")
                    context.startActivity(shareIntent)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.surface,
                    contentColor = colors.text
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.stroke)
            ) {
                Text("Export notes & history (.json)", fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Import JSON
            Button(
                onClick = { importLauncher.launch("*/*") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.surface,
                    contentColor = colors.text
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.stroke)
            ) {
                Text("Import a backup file", fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Storage reassurance card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.green.copy(alpha = 0.12f))
                    .border(1.dp, colors.green.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Saving on this device · notes survive restarts and app updates",
                    color = colors.green,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // --- SECTION 4: DANGER ZONE ---
            SettingsSectionHeader(text = "DATA MANAGEMENT")

            Button(
                onClick = { viewModel.clearAllHistory() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.danger.copy(alpha = 0.12f),
                    contentColor = colors.danger
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.danger.copy(alpha = 0.35f))
            ) {
                Text("Clear calculator history", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = { showDeleteAllDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.danger.copy(alpha = 0.12f),
                    contentColor = colors.danger
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.danger.copy(alpha = 0.35f))
            ) {
                Text("Delete all notes", fontWeight = FontWeight.Bold)
            }

            // Footer
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "DUO · Calculator + Notes",
                color = colors.textFaint,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = {
                Text(
                    text = "Delete ALL Notes?",
                    color = colors.text,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This will permanently erase all notes from the database. Are you sure?",
                    color = colors.textDim
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAllDialog = false
                        viewModel.deleteAllNotes()
                    }
                ) {
                    Text("Delete All", color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) {
                    Text("Cancel", color = colors.textDim)
                }
            },
            containerColor = if (colors.isLight) Color.White else Color(0xFF181828),
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
fun SettingsSectionHeader(text: String) {
    val colors = DuoTheme.colors
    Text(
        text = text,
        color = colors.textFaint,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.6.sp,
        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
    )
}

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = DuoTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                color = colors.text,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = colors.textDim,
                fontSize = 12.sp
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textDim,
                uncheckedTrackColor = colors.surface2
            )
        )
    }
}
