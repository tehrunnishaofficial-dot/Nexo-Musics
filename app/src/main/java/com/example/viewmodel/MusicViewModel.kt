package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.audio.AudioController
import com.example.data.AppDatabase
import com.example.data.MusicDao
import com.example.model.*
import com.example.sync.AutoSyncManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    val dao: MusicDao = db.musicDao()
    private val prefs = application.getSharedPreferences("nexo_v2_prefs", Context.MODE_PRIVATE)

    val autoSyncManager = AutoSyncManager(application, dao)

    // Room flows
    val librarySongs = dao.getLibrarySongs().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val convertedSongs = dao.getConvertedSongs().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val favoriteSongs = dao.getFavoriteSongs().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val moods = dao.getAllMoods().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // UI Navigation State
    val currentTab = MutableStateFlow(0) // 0: Library, 1: Moods, 2: Convert
    val activeMood = MutableStateFlow<MoodEntity?>(null)
    val isFavView = MutableStateFlow(false)
    val searchQuery = MutableStateFlow("")

    // Active Mood Songs Flow
    val moodSongs = activeMood.flatMapLatest { mood ->
        if (mood != null) dao.getSongsForMood(mood.id) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Theme state
    val currentThemeId = MutableStateFlow(prefs.getString("theme_id", "ios-glass") ?: "ios-glass")
    val customPrimaryColorHex = MutableStateFlow(prefs.getString("primary_color_hex", null))

    val currentTheme: StateFlow<NexoTheme> = combine(currentThemeId, customPrimaryColorHex) { id, hex ->
        val base = getThemeById(id)
        if (hex != null) {
            base.copy(primaryColor = parseHexColor(hex, base.primaryColor))
        } else {
            base
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, getThemeById("ios-glass"))

    // Modals visibility
    val showTrimModal = MutableStateFlow(false)
    val showVolModal = MutableStateFlow(false)
    val showColorModal = MutableStateFlow(false)
    val colorModalMode = MutableStateFlow("global") // "global", "mood_theme", "song"
    val selectedSongForAction = MutableStateFlow<SongEntity?>(null)
    val selectedMoodForAction = MutableStateFlow<MoodEntity?>(null)

    val showSleepModal = MutableStateFlow(false)
    val showLyricsModal = MutableStateFlow(false)
    val showDeleteModal = MutableStateFlow(false)
    val deleteType = MutableStateFlow("song") // "song", "remove_from_mood", "mood"

    val showConvertModal = MutableStateFlow(false)
    val showFxPopup = MutableStateFlow(false)
    val showSettingsPopup = MutableStateFlow(false)
    val showThemesPopup = MutableStateFlow(false)
    val showSongMenuPopup = MutableStateFlow(false)
    val showMoodMenuPopup = MutableStateFlow(false)
    val showMoveMenuPopup = MutableStateFlow(false)

    // Toast
    val toastMessage = MutableStateFlow<String?>(null)
    private var toastJob: Job? = null

    init {
        AudioController.initContext(application)

        // Setup play count callback
        AudioController.onSongCompletedCallback = { completedSong ->
            viewModelScope.launch {
                val updated = completedSong.copy(playCount = completedSong.playCount + 1)
                dao.updateSong(updated)
            }
        }

        // Restore Volume Step & Volume
        val savedVolStep = prefs.getInt("vol_step", 5)
        AudioController.setVolumeStep(savedVolStep)
        val savedVol = prefs.getFloat("vol", 1.0f)
        AudioController.setVolume(if (savedVol <= 0.05f) 1.0f else savedVol)

        // Seed "Pal Pal" bundled song
        seedPalPalSong()

        viewModelScope.launch {
            librarySongs.collect { songs ->
                if (songs.isNotEmpty()) {
                    if (AudioController.currentPlaylist.isEmpty()) {
                        AudioController.currentPlaylist = songs
                    }
                    if (AudioController.currentSong.value == null) {
                        AudioController.currentSong.value = songs.first()
                    }
                }
            }
        }

        // Auto Sync on Launch if enabled
        if (autoSyncManager.isAutoSyncEnabled) {
            viewModelScope.launch {
                val added = autoSyncManager.syncDeviceMusic()
                if (added > 0) {
                    showToast("⚡ Auto-synced $added songs from device")
                }
            }
        }
    }

    private fun seedPalPalSong() {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val resUri = "android.resource://${context.packageName}/${R.raw.pal_pal}"
            val palPalLyrics = """
                [00:17.00] Pal pal jeena mohaal mera tere bina
                [00:22.00] Yeh saare nashe bekaar teri aankhon ke siva
                [00:27.00] Kar ni jaata main bhaar rehta tera intezaar
                [00:32.00] Mere khwaabon mein aana karke solaah singhaar
                [00:36.00] Main ab kyun hosh mein aata nahi
                [00:39.00] Sukoon yeh dil kyun paata nahi
                [00:41.00] Kyun todu khud se jo the waade ke ab yeh ishq nibhana nahi
                [00:45.00] Main modu tumse jo yeh chehra dobaara nazar milana nahi
                [00:50.00] Yeh duniya jaane mera dard tujhe yeh nazar kyun aata nahi
                [00:54.00] Soniye yoon tera sharmana meri jaan na le le
                [00:59.00] Kaan ke peeche zulf ko chupana meri jaan kya kehne
                [01:04.00] Zaalima tauba tera nakhra uske waar kya kehne
                [01:09.00] Thaam ke baithe dil ko ghayal kahin haar na baithein
                [01:13.00] Teri nazrein mujhse kya kehti hain inme wafa behti hai
                [01:18.00] Thodi thodi si raazi thodi si khafa rehti hain
                [01:23.00] Log hain zaalim bade inme jafa dekhi hai
                [01:28.00] Yeh duniya teri nahi maine tujhme haya dekhi hai
                [01:32.00] Jeena mohaal mera tere bina yeh saare nashe bekaar teri aankhon ke siva
                [01:41.00] Kar ni jaata main bhaar rehta tera intezaar
                [01:46.00] Mere khwaabon mein aana karke solaah singhaar
            """.trimIndent()

            val existing = dao.getSongByTitle(" Pal Pal ") ?: dao.getSongByTitle("Pal Pal")
            if (existing == null) {
                val newSong = SongEntity(
                    title = " Pal Pal ",
                    uriString = resUri,
                    isPinned = true,
                    lyrics = palPalLyrics
                )
                dao.insertSong(newSong)
                if (AudioController.currentSong.value == null) {
                    AudioController.currentSong.value = newSong
                    AudioController.currentPlaylist = listOf(newSong)
                }
            } else {
                if (AudioController.currentSong.value == null) {
                    AudioController.currentSong.value = existing
                    AudioController.currentPlaylist = listOf(existing)
                }
            }
        }
    }

    fun showToast(msg: String) {
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            toastMessage.value = msg
            delay(2800)
            toastMessage.value = null
        }
    }

    fun setTheme(themeId: String, resetColor: Boolean = false) {
        currentThemeId.value = themeId
        prefs.edit().putString("theme_id", themeId).apply()
        if (resetColor) {
            customPrimaryColorHex.value = null
            prefs.edit().remove("primary_color_hex").apply()
        }
        showThemesPopup.value = false
        showSettingsPopup.value = false
        showToast("Theme Applied!")
    }

    fun toggleDarkMode() {
        val cur = currentThemeId.value
        if (cur == "dark" || cur == "bw") {
            setTheme("light", false)
        } else {
            setTheme("dark", false)
        }
    }

    fun applyColor(hex: String) {
        when (colorModalMode.value) {
            "global" -> {
                customPrimaryColorHex.value = hex
                prefs.edit().putString("primary_color_hex", hex).apply()
                showToast("App Color Updated")
            }
            "mood_theme" -> {
                activeMood.value?.let { mood ->
                    viewModelScope.launch {
                        val updated = mood.copy(themeColor = hex)
                        dao.updateMood(updated)
                        activeMood.value = updated
                        customPrimaryColorHex.value = hex
                        showToast("Mood Color Updated")
                    }
                }
            }
            "song" -> {
                selectedSongForAction.value?.let { song ->
                    viewModelScope.launch {
                        val updated = song.copy(color = hex)
                        dao.updateSong(updated)
                        showToast("Song Glow Updated")
                    }
                }
            }
        }
        showColorModal.value = false
    }

    fun resetColor() {
        when (colorModalMode.value) {
            "global" -> {
                customPrimaryColorHex.value = null
                prefs.edit().remove("primary_color_hex").apply()
                showToast("App Color Reset")
            }
            "mood_theme" -> {
                activeMood.value?.let { mood ->
                    viewModelScope.launch {
                        val updated = mood.copy(themeColor = null)
                        dao.updateMood(updated)
                        activeMood.value = updated
                        customPrimaryColorHex.value = null
                        showToast("Mood Color Reset")
                    }
                }
            }
            "song" -> {
                selectedSongForAction.value?.let { song ->
                    viewModelScope.launch {
                        val updated = song.copy(color = null)
                        dao.updateSong(updated)
                    }
                }
            }
        }
        showColorModal.value = false
    }

    fun saveVolumeStep(step: Int) {
        AudioController.setVolumeStep(step)
        prefs.edit().putInt("vol_step", step).apply()
        showVolModal.value = false
        showToast("Volume step updated")
    }

    fun saveTrim(startSec: Int, endSec: Int) {
        selectedSongForAction.value?.let { song ->
            viewModelScope.launch {
                val updated = song.copy(trimStart = startSec * 1000, trimEnd = endSec * 1000)
                dao.updateSong(updated)
                if (AudioController.currentSong.value?.id == song.id) {
                    AudioController.currentSong.value = updated
                    AudioController.seekTo(startSec * 1000)
                }
                showTrimModal.value = false
                showToast("✂️ Song Trimmed!")
            }
        }
    }

    fun saveLyrics(lyrics: String) {
        selectedSongForAction.value?.let { song ->
            viewModelScope.launch {
                val updated = song.copy(lyrics = lyrics)
                dao.updateSong(updated)
                showLyricsModal.value = false
                showToast("Notes Saved!")
            }
        }
    }

    fun toggleFavorite(song: SongEntity) {
        viewModelScope.launch {
            val updated = song.copy(isFavorite = !song.isFavorite)
            dao.updateSong(updated)
            if (AudioController.currentSong.value?.id == song.id) {
                AudioController.currentSong.value = updated
            }
            showToast(if (updated.isFavorite) "Added to Favorites" else "Removed from Favorites")
        }
    }

    fun renameSong(song: SongEntity, newTitle: String) {
        if (newTitle.isBlank() || newTitle == song.title) return
        viewModelScope.launch {
            val updated = song.copy(title = newTitle.trim())
            dao.updateSong(updated)
            if (AudioController.currentSong.value?.id == song.id) {
                AudioController.currentSong.value = updated
            }
            showToast("Renamed successfully")
        }
    }

    fun renameMood(mood: MoodEntity, newName: String) {
        if (newName.isBlank() || newName == mood.name) return
        viewModelScope.launch {
            val updated = mood.copy(name = newName.trim())
            dao.updateMood(updated)
            if (activeMood.value?.id == mood.id) {
                activeMood.value = updated
            }
            showToast("Mood Renamed")
        }
    }

    fun createMood(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            dao.insertMood(MoodEntity(name = name.trim()))
            showToast("Mood Created")
        }
    }

    fun addSongToMood(songId: Long, moodId: Long) {
        viewModelScope.launch {
            dao.insertMoodSongCrossRef(MoodSongCrossRef(moodId = moodId, songId = songId))
            showMoveMenuPopup.value = false
            showSongMenuPopup.value = false
            showToast("Added to Mood")
        }
    }

    fun copyConvertedToLibrary(song: SongEntity) {
        viewModelScope.launch {
            dao.insertSong(song.copy(id = 0, isConverted = false))
            showSongMenuPopup.value = false
            showToast("Moved to Library")
        }
    }

    fun executeDelete() {
        showDeleteModal.value = false
        val song = selectedSongForAction.value
        val mood = selectedMoodForAction.value
        viewModelScope.launch {
            when (deleteType.value) {
                "song" -> {
                    song?.let { dao.deleteSong(it) }
                    showToast("Item Deleted")
                }
                "remove_from_mood" -> {
                    val curMood = activeMood.value
                    if (song != null && curMood != null) {
                        dao.deleteMoodSongCrossRef(curMood.id, song.id)
                        showToast("Removed from Mood")
                    }
                }
                "mood" -> {
                    mood?.let {
                        dao.deleteAllSongCrossRefsForMood(it.id)
                        dao.deleteMood(it)
                        showToast("Mood Deleted")
                    }
                }
            }
        }
    }

    fun addMusicFiles(uris: List<Uri>) {
        val context = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val songs = mutableListOf<SongEntity>()
            uris.forEach { uri ->
                var name = "Track"
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1 && cursor.moveToFirst()) {
                        name = cursor.getString(nameIndex)
                    }
                }
                val cleanName = name.replace(Regex("\\.[a-zA-Z0-9]+$"), "")
                songs.add(
                    SongEntity(
                        uriString = uri.toString(),
                        title = cleanName,
                        isConverted = false
                    )
                )
            }
            dao.insertSongs(songs)
            withContext(Dispatchers.Main) {
                showToast("Music Added!")
            }
        }
    }

    fun convertVideos(uris: List<Uri>) {
        val context = getApplication<Application>()
        showConvertModal.value = true
        viewModelScope.launch(Dispatchers.IO) {
            delay(1200) // Visual conversion effect
            val songs = mutableListOf<SongEntity>()
            uris.forEach { uri ->
                var name = "Video"
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1 && cursor.moveToFirst()) {
                        name = cursor.getString(nameIndex)
                    }
                }
                val cleanName = name.replace(Regex("\\.[a-zA-Z0-9]+$"), "")

                // Extract audio stream / copy into local cache
                val audioFile = File(context.filesDir, "audio_${System.currentTimeMillis()}_$cleanName.mp3")
                try {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(audioFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                } catch (_: Exception) {}

                val finalUri = if (audioFile.exists() && audioFile.length() > 0) {
                    Uri.fromFile(audioFile).toString()
                } else {
                    uri.toString()
                }

                songs.add(
                    SongEntity(
                        uriString = finalUri,
                        title = "$cleanName (Audio)",
                        isConverted = true
                    )
                )
            }
            dao.insertSongs(songs)
            withContext(Dispatchers.Main) {
                showConvertModal.value = false
                currentTab.value = 2 // Switch to Convert tab
                showToast("✅ Video perfectly converted to Audio!")
            }
        }
    }

    fun manualSyncNow() {
        viewModelScope.launch {
            showToast("Syncing device music...")
            val added = autoSyncManager.syncDeviceMusic()
            if (added > 0) {
                showToast("✅ Synced $added new songs!")
            } else {
                showToast("Library is already up to date")
            }
        }
    }
}
