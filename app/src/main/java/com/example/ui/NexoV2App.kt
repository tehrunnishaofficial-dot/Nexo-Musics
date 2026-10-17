package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.audio.AudioController
import com.example.bounceClick
import com.example.model.MoodEntity
import com.example.model.NexoTheme
import com.example.model.SongEntity
import com.example.viewmodel.MusicViewModel

@Composable
fun NexoV2App(
    viewModel: MusicViewModel,
    modifier: Modifier = Modifier
) {
    val theme by viewModel.currentTheme.collectAsState()
    val currentTab by viewModel.currentTab.collectAsState()
    val activeMood by viewModel.activeMood.collectAsState()
    val isFavActive by viewModel.isFavView.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val toastMsg by viewModel.toastMessage.collectAsState()

    val currentPlayingSong by AudioController.currentSong.collectAsState()
    val isPlaying by AudioController.isPlaying.collectAsState()

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val coroutineScope = rememberCoroutineScope()

    // Keep currentTab and pager in sync
    LaunchedEffect(currentTab) {
        if (pagerState.currentPage != currentTab) {
            pagerState.animateScrollToPage(currentTab)
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        if (viewModel.currentTab.value != pagerState.currentPage) {
            viewModel.currentTab.value = pagerState.currentPage
        }
    }

    // Audio file picker
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addMusicFiles(uris)
        }
    }

    // Video file picker for Convert
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.convertVideos(uris)
        }
    }

    // Back handling
    BackHandler(enabled = isFavActive || activeMood != null) {
        if (isFavActive) {
            viewModel.isFavView.value = false
        } else if (activeMood != null) {
            viewModel.activeMood.value = null
        }
    }

    // New Mood Input Dialog state
    var showNewMoodDialog by remember { mutableStateOf(false) }
    var newMoodInput by remember { mutableStateOf("") }

    val bgModifier = if (theme.backgroundBrush != null) {
        Modifier.background(theme.backgroundBrush!!)
    } else {
        Modifier.background(theme.backgroundColor)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(bgModifier)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            NexoHeader(
                theme = theme,
                isMoodActive = activeMood != null,
                isFavActive = isFavActive,
                activeMoodName = activeMood?.name,
                searchQuery = searchQuery,
                onSearchChange = { viewModel.searchQuery.value = it },
                onBackClick = {
                    if (isFavActive) viewModel.isFavView.value = false
                    else viewModel.activeMood.value = null
                },
                onFavClick = { viewModel.isFavView.value = true },
                onSettingsClick = { viewModel.showSettingsPopup.value = true }
            )

            // Tabs Bar (hidden in Mood detail or Favorites)
            if (!isFavActive && activeMood == null) {
                NexoTabBar(
                    selectedTab = currentTab,
                    theme = theme,
                    onTabSelected = { viewModel.currentTab.value = it }
                )
            }

            // Main Content Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    isFavActive -> {
                        // Favorites Standalone View
                        val favSongs by viewModel.favoriteSongs.collectAsState()
                        val filtered = remember(favSongs, searchQuery) {
                            if (searchQuery.isBlank()) favSongs
                            else favSongs.filter { it.title.contains(searchQuery, ignoreCase = true) }
                        }
                        SongListContent(
                            songs = filtered,
                            currentSong = currentPlayingSong,
                            isPlaying = isPlaying,
                            theme = theme,
                            onSongClick = { AudioController.playSong(it, filtered) },
                            onSongLongClick = { song ->
                                viewModel.selectedSongForAction.value = song
                                viewModel.showSongMenuPopup.value = true
                            },
                            emptyText = "No favorite songs yet"
                        )
                    }
                    activeMood != null -> {
                        // Mood Detail View
                        val mSongs by viewModel.moodSongs.collectAsState()
                        val filtered = remember(mSongs, searchQuery) {
                            if (searchQuery.isBlank()) mSongs
                            else mSongs.filter { it.title.contains(searchQuery, ignoreCase = true) }
                        }
                        SongListContent(
                            songs = filtered,
                            currentSong = currentPlayingSong,
                            isPlaying = isPlaying,
                            theme = theme,
                            onSongClick = { AudioController.playSong(it, filtered) },
                            onSongLongClick = { song ->
                                viewModel.selectedSongForAction.value = song
                                viewModel.showSongMenuPopup.value = true
                            },
                            emptyText = "No songs in this mood yet"
                        )
                    }
                    else -> {
                        // Horizontal Pager for 3 Tabs
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            when (page) {
                                0 -> {
                                    // Library Tab
                                    val libSongs by viewModel.librarySongs.collectAsState()
                                    val filtered = remember(libSongs, searchQuery) {
                                        if (searchQuery.isBlank()) libSongs
                                        else libSongs.filter { it.title.contains(searchQuery, ignoreCase = true) }
                                    }

                                    Column(modifier = Modifier.fillMaxSize()) {
                                        // Top action buttons row: + Add Music & ⚡ Sync
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Button(
                                                onClick = { audioPicker.launch("audio/*") },
                                                colors = ButtonDefaults.buttonColors(containerColor = theme.primaryColor),
                                                shape = RoundedCornerShape(30.dp),
                                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                                                modifier = Modifier.bounceClick { audioPicker.launch("audio/*") }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Add,
                                                    contentDescription = null,
                                                    tint = if (theme.isGlass) Color.Black else Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Add Music",
                                                    color = if (theme.isGlass) Color.Black else Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(12.dp))

                                            OutlinedButton(
                                                onClick = { viewModel.manualSyncNow() },
                                                shape = RoundedCornerShape(30.dp),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, theme.primaryColor),
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                                modifier = Modifier.bounceClick { viewModel.manualSyncNow() }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Sync,
                                                    contentDescription = "Sync",
                                                    tint = theme.primaryColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Sync",
                                                    color = theme.primaryColor,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp
                                                )
                                            }
                                        }

                                        SongListContent(
                                            songs = filtered,
                                            currentSong = currentPlayingSong,
                                            isPlaying = isPlaying,
                                            theme = theme,
                                            onSongClick = { AudioController.playSong(it, filtered) },
                                            onSongLongClick = { song ->
                                                viewModel.selectedSongForAction.value = song
                                                viewModel.showSongMenuPopup.value = true
                                            },
                                            emptyText = "No music yet. Tap + Add Music or Sync!"
                                        )
                                    }
                                }
                                1 -> {
                                    // Moods Tab
                                    val moodsList by viewModel.moods.collectAsState()
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(2),
                                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 220.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        // "+ Mood" item
                                        item {
                                            MoodCard(
                                                mood = null,
                                                isAddCard = true,
                                                theme = theme,
                                                onClick = {
                                                    newMoodInput = ""
                                                    showNewMoodDialog = true
                                                },
                                                onLongClick = {}
                                            )
                                        }
                                        // Existing moods
                                        items(moodsList) { mood ->
                                            MoodCard(
                                                mood = mood,
                                                isAddCard = false,
                                                theme = theme,
                                                onClick = {
                                                    viewModel.activeMood.value = mood
                                                    if (mood.themeColor != null) {
                                                        viewModel.customPrimaryColorHex.value = mood.themeColor
                                                    }
                                                },
                                                onLongClick = {
                                                    viewModel.selectedMoodForAction.value = mood
                                                    viewModel.showMoodMenuPopup.value = true
                                                }
                                            )
                                        }
                                    }
                                }
                                2 -> {
                                    // Convert Tab
                                    val converted by viewModel.convertedSongs.collectAsState()
                                    val filtered = remember(converted, searchQuery) {
                                        if (searchQuery.isBlank()) converted
                                        else converted.filter { it.title.contains(searchQuery, ignoreCase = true) }
                                    }

                                    Column(modifier = Modifier.fillMaxSize()) {
                                        Button(
                                            onClick = { videoPicker.launch("video/*") },
                                            colors = ButtonDefaults.buttonColors(containerColor = theme.primaryColor),
                                            shape = RoundedCornerShape(30.dp),
                                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                                            modifier = Modifier
                                                .padding(vertical = 12.dp)
                                                .align(Alignment.CenterHorizontally)
                                                .bounceClick { videoPicker.launch("video/*") }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.VideoLibrary,
                                                contentDescription = null,
                                                tint = if (theme.isGlass) Color.Black else Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "+ Select Video",
                                                color = if (theme.isGlass) Color.Black else Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                        }

                                        SongListContent(
                                            songs = filtered,
                                            currentSong = currentPlayingSong,
                                            isPlaying = isPlaying,
                                            theme = theme,
                                            onSongClick = { AudioController.playSong(it, filtered) },
                                            onSongLongClick = { song ->
                                                viewModel.selectedSongForAction.value = song
                                                viewModel.showSongMenuPopup.value = true
                                            },
                                            emptyText = "No converted videos yet. Tap + Select Video!"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Mini Player anchored at the bottom
        NexoMiniPlayer(
            theme = theme,
            onOpenTrim = {
                val target = currentPlayingSong ?: viewModel.librarySongs.value.firstOrNull()
                viewModel.selectedSongForAction.value = target
                if (target != null) {
                    viewModel.showTrimModal.value = true
                }
            },
            onOpenFx = { viewModel.showFxPopup.value = true },
            onOpenVolStep = { viewModel.showVolModal.value = true },
            onSongTitleClick = {
                val target = currentPlayingSong ?: viewModel.librarySongs.value.firstOrNull()
                if (target != null) {
                    viewModel.selectedSongForAction.value = target
                    viewModel.showSongMenuPopup.value = true
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Floating Toast Message
        NexoToast(message = toastMsg, theme = theme)

        // New Mood Dialog
        if (showNewMoodDialog) {
            Dialog(onDismissRequest = { showNewMoodDialog = false }) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = theme.cardColor,
                    modifier = Modifier.width(280.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "New Mood",
                            color = theme.textColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = newMoodInput,
                            onValueChange = { newMoodInput = it },
                            placeholder = { Text("e.g. Gym, Chill, Party") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { showNewMoodDialog = false }) { Text("Cancel") }
                            TextButton(onClick = {
                                viewModel.createMood(newMoodInput)
                                showNewMoodDialog = false
                            }) { Text("Create") }
                        }
                    }
                }
            }
        }

        // Modals & Popups
        val showTrim by viewModel.showTrimModal.collectAsState()
        if (showTrim) TrimModal(viewModel = viewModel, theme = theme)

        val showVol by viewModel.showVolModal.collectAsState()
        if (showVol) VolStepModal(viewModel = viewModel, theme = theme)

        val showColor by viewModel.showColorModal.collectAsState()
        if (showColor) ColorPickerModal(viewModel = viewModel, theme = theme)

        val showSleep by viewModel.showSleepModal.collectAsState()
        if (showSleep) SleepTimerModal(viewModel = viewModel, theme = theme)

        val showLyrics by viewModel.showLyricsModal.collectAsState()
        if (showLyrics) LyricsModal(viewModel = viewModel, theme = theme)

        val showDelete by viewModel.showDeleteModal.collectAsState()
        if (showDelete) DeleteModal(viewModel = viewModel, theme = theme)

        val showConvert by viewModel.showConvertModal.collectAsState()
        if (showConvert) ConvertModal(viewModel = viewModel, theme = theme)

        val showFx by viewModel.showFxPopup.collectAsState()
        if (showFx) FxPopup(viewModel = viewModel, theme = theme)

        val showSettings by viewModel.showSettingsPopup.collectAsState()
        if (showSettings) SettingsPopup(viewModel = viewModel, theme = theme)

        val showThemes by viewModel.showThemesPopup.collectAsState()
        if (showThemes) ThemesPopup(viewModel = viewModel, theme = theme)

        val showSongMenu by viewModel.showSongMenuPopup.collectAsState()
        if (showSongMenu) SongMenuPopup(viewModel = viewModel, theme = theme)

        val showMoodMenu by viewModel.showMoodMenuPopup.collectAsState()
        if (showMoodMenu) MoodMenuPopup(viewModel = viewModel, theme = theme)

        val showMoveMenu by viewModel.showMoveMenuPopup.collectAsState()
        if (showMoveMenu) MoveMenuPopup(viewModel = viewModel, theme = theme)
    }
}

@Composable
private fun SongListContent(
    songs: List<SongEntity>,
    currentSong: SongEntity?,
    isPlaying: Boolean,
    theme: NexoTheme,
    onSongClick: (SongEntity) -> Unit,
    onSongLongClick: (SongEntity) -> Unit,
    emptyText: String
) {
    if (songs.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 220.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyText,
                color = theme.subTextColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 240.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(songs, key = { it.id }) { song ->
                val isSelected = currentSong?.id == song.id
                SongItem(
                    song = song,
                    isPlaying = isSelected && isPlaying,
                    theme = theme,
                    onClick = { onSongClick(song) },
                    onLongClick = { onSongLongClick(song) }
                )
            }
        }
    }
}
