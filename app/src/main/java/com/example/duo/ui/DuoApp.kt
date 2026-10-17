package com.example.duo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.duo.model.DuoView
import com.example.duo.model.NotesPanel
import com.example.duo.ui.calculator.DuoCalculatorView
import com.example.duo.ui.calculator.DuoHistorySheet
import com.example.duo.ui.components.DuoDock
import com.example.duo.ui.components.DuoToast
import com.example.duo.ui.components.DuoTopBar
import com.example.duo.ui.notes.DuoNoteEditorView
import com.example.duo.ui.notes.DuoNotesListView
import com.example.duo.ui.notes.DuoSortMenu
import com.example.duo.ui.settings.DuoSettingsSheet
import com.example.duo.ui.theme.DuoTheme
import com.example.duo.ui.theme.LocalDuoColors
import com.example.duo.ui.theme.getDuoColors
import com.example.duo.viewmodel.DuoViewModel

@Composable
fun DuoApp(
    viewModel: DuoViewModel,
    modifier: Modifier = Modifier
) {
    val isLightMode by viewModel.isLightMode.collectAsState()
    val accentChoice by viewModel.accentChoice.collectAsState()
    val currentView by viewModel.currentView.collectAsState()
    val notesPanel by viewModel.notesPanel.collectAsState()
    val activeNote by viewModel.activeNote.collectAsState()
    val history by viewModel.calcHistory.collectAsState()

    val isHistoryOpen by viewModel.isHistorySheetOpen.collectAsState()
    val isSettingsOpen by viewModel.isSettingsSheetOpen.collectAsState()
    val isSortMenuOpen by viewModel.isSortMenuOpen.collectAsState()
    val toastMsg by viewModel.toastMessage.collectAsState()
    val sortMode by viewModel.sortMode.collectAsState()

    // Calculate current theme colors
    val colors = remember(isLightMode, accentChoice, currentView) {
        getDuoColors(isLight = isLightMode, accentChoice = accentChoice, currentView = currentView)
    }

    // Android System Back Handling
    BackHandler(enabled = currentView == DuoView.NOTES && notesPanel == NotesPanel.EDITOR) {
        viewModel.closeEditor()
    }

    CompositionLocalProvider(LocalDuoColors provides colors) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.bg)
        ) {
            // --- AMBIENT AURORA GLOW BACKGROUND ---
            AuroraBackground(isLight = isLightMode)

            // --- MAIN APP SCAFFOLD ---
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Top Bar
                Box(modifier = Modifier.fillMaxWidth()) {
                    DuoTopBar(
                        currentView = currentView,
                        notesPanel = notesPanel,
                        isStarred = activeNote?.isStarred ?: false,
                        historyCount = history.size,
                        onLeftClick = {
                            if (currentView == DuoView.NOTES && notesPanel == NotesPanel.EDITOR) {
                                viewModel.closeEditor()
                            } else {
                                viewModel.isSettingsSheetOpen.value = true
                            }
                        },
                        onRightClick = {
                            when {
                                currentView == DuoView.NOTES && notesPanel == NotesPanel.EDITOR -> {
                                    viewModel.toggleStarCurrentNote()
                                }
                                currentView == DuoView.CALCULATOR -> {
                                    viewModel.isHistorySheetOpen.value = true
                                }
                                else -> {
                                    viewModel.isSortMenuOpen.value = !isSortMenuOpen
                                }
                            }
                        }
                    )

                    // Sort menu popover
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 20.dp, top = 54.dp)
                    ) {
                        DuoSortMenu(
                            expanded = isSortMenuOpen,
                            currentSort = sortMode,
                            onSortSelected = { viewModel.setSortMode(it) },
                            onDismissRequest = { viewModel.isSortMenuOpen.value = false }
                        )
                    }
                }

                // Viewport with smooth animated crossfade/transition
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (currentView) {
                        DuoView.CALCULATOR -> {
                            DuoCalculatorView(viewModel = viewModel)
                        }
                        DuoView.NOTES -> {
                            AnimatedContent(
                                targetState = notesPanel,
                                transitionSpec = {
                                    if (targetState == NotesPanel.EDITOR) {
                                        (slideInHorizontally { it } + fadeIn()).togetherWith(
                                            slideOutHorizontally { -it / 3 } + fadeOut()
                                        )
                                    } else {
                                        (slideInHorizontally { -it / 3 } + fadeIn()).togetherWith(
                                            slideOutHorizontally { it } + fadeOut()
                                        )
                                    }
                                },
                                label = "notesPanelTransition"
                            ) { panel ->
                                when (panel) {
                                    NotesPanel.LIST -> DuoNotesListView(viewModel = viewModel)
                                    NotesPanel.EDITOR -> DuoNoteEditorView(viewModel = viewModel)
                                }
                            }
                        }
                    }
                }

                // Bottom Dock (Always visible)
                DuoDock(
                    currentView = currentView,
                    onTabSelected = { newTab ->
                        if (currentView != newTab) {
                            viewModel.currentView.value = newTab
                            viewModel.saveSessionState()
                        }
                    }
                )
            }

            // --- BOTTOM SHEETS ---
            if (isHistoryOpen) {
                DuoHistorySheet(
                    viewModel = viewModel,
                    onDismiss = { viewModel.isHistorySheetOpen.value = false }
                )
            }

            if (isSettingsOpen) {
                DuoSettingsSheet(
                    viewModel = viewModel,
                    onDismiss = { viewModel.isSettingsSheetOpen.value = false }
                )
            }

            // --- TOAST NOTIFICATION ---
            DuoToast(message = toastMsg)
        }
    }
}

@Composable
fun AuroraBackground(isLight: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "aurora")

    val drift1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 60f,
        animationSpec = infiniteRepeatable(
            animation = tween(24000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift1"
    )

    val drift2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -50f,
        animationSpec = infiniteRepeatable(
            animation = tween(28000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift2"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        val alphaMultiplier = if (isLight) 0.12f else 0.28f

        // Orb A (Violet)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF7C3AED).copy(alpha = alphaMultiplier),
                    Color.Transparent
                ),
                center = Offset(w * 0.15f + drift1, h * 0.15f + drift2),
                radius = w * 0.65f
            ),
            center = Offset(w * 0.15f + drift1, h * 0.15f + drift2),
            radius = w * 0.65f
        )

        // Orb B (Sky Blue / Cyan)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF0EA5E9).copy(alpha = alphaMultiplier),
                    Color.Transparent
                ),
                center = Offset(w * 0.85f - drift2, h * 0.35f + drift1),
                radius = w * 0.60f
            ),
            center = Offset(w * 0.85f - drift2, h * 0.35f + drift1),
            radius = w * 0.60f
        )

        // Orb C (Pink / Magenta)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFEC4899).copy(alpha = alphaMultiplier * 0.8f),
                    Color.Transparent
                ),
                center = Offset(w * 0.35f + drift2, h * 0.85f - drift1),
                radius = w * 0.55f
            ),
            center = Offset(w * 0.35f + drift2, h * 0.85f - drift1),
            radius = w * 0.55f
        )
    }
}
