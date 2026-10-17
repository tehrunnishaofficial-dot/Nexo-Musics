package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.RepeatMode
import com.example.model.SongEntity
import com.example.service.MusicService
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import kotlin.math.abs
import kotlin.math.max

@SuppressLint("StaticFieldLeak")
object AudioController {
    var activePlayer: MediaPlayer? = null
    var inactivePlayer: MediaPlayer? = null

    val isPlaying = MutableStateFlow(false)
    val currentSong = MutableStateFlow<SongEntity?>(null)
    val currentPosition = MutableStateFlow(0)
    val duration = MutableStateFlow(0)
    val repeatMode = MutableStateFlow(RepeatMode.ALL)

    // Volume
    val volume = MutableStateFlow(1.0f)
    val volumeStep = MutableStateFlow(5) // 1 to 20 %

    // Centered FX
    val fxSpeedLimit = MutableStateFlow(4.0f) // 2.0, 3.0, 4.0, 5.0
    val fxSliderValue = MutableStateFlow(0)   // -100 to +100
    val actualSpeed = MutableStateFlow(1.0f)

    // Crossfade
    val crossfadeEnabled = MutableStateFlow(false)
    val crossfadeDuration = 3000

    // Sleep Timer
    val sleepTimerMinutesLeft = MutableStateFlow(0)
    private var sleepTimerJob: Job? = null

    var currentPlaylist = listOf<SongEntity>()
    var onSongCompletedCallback: ((SongEntity) -> Unit)? = null

    var appContext: Context? = null
    private val scope = CoroutineScope(Dispatchers.Main)
    private var isSongCompletedForCount = false
    private var isTransitioning = false

    // Fast-Forward & Rewind state
    private var isFastForwarding = false
    private var rewindJob: Job? = null

    init {
        scope.launch {
            while (true) {
                if (isPlaying.value && activePlayer != null) {
                    try {
                        val pos = activePlayer!!.currentPosition
                        currentPosition.value = pos
                        val dur = activePlayer!!.duration
                        duration.value = dur

                        val song = currentSong.value
                        if (song != null) {
                            val trimStart = song.trimStart
                            val trimEnd = if (song.trimEnd > 0) song.trimEnd else dur

                            // Trim end check
                            if (trimEnd > 0 && pos >= (trimEnd - 300) && !isTransitioning) {
                                handleSongFinished()
                            } else if (trimStart > 0 && pos < trimStart) {
                                activePlayer?.seekTo(trimStart)
                            }
                        }
                    } catch (_: Exception) {}
                }
                delay(120)
            }
        }
    }

    fun initContext(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
            try {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                if (am != null) {
                    val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                    val currVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                    if (currVol <= (maxVol * 0.2f)) {
                        am.setStreamVolume(AudioManager.STREAM_MUSIC, maxVol, 0)
                    }
                }
            } catch (_: Exception) {}
        }
    }

    private fun applyAudioAttributes(player: MediaPlayer) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
            } else {
                @Suppress("DEPRECATION")
                player.setAudioStreamType(AudioManager.STREAM_MUSIC)
            }
        } catch (_: Exception) {}
    }

    private fun preparePlayerForSong(player: MediaPlayer, song: SongEntity): Boolean {
        return try {
            applyAudioAttributes(player)
            val isPalPal = song.title.trim().equals("Pal Pal", ignoreCase = true) ||
                    song.uriString.startsWith("android.resource://") ||
                    song.uriString.contains("raw/pal_pal") ||
                    song.uriString.contains("pal_pal", ignoreCase = true)

            if (isPalPal && appContext != null) {
                // Strategy 1: Local File Extraction
                try {
                    val cacheFile = File(appContext!!.cacheDir, "pal_pal_offline.mp3")
                    if (!cacheFile.exists() || cacheFile.length() < 1000) {
                        appContext!!.resources.openRawResource(R.raw.pal_pal).use { input ->
                            cacheFile.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                    }
                    if (cacheFile.exists() && cacheFile.length() > 1000) {
                        player.reset()
                        applyAudioAttributes(player)
                        player.setDataSource(cacheFile.absolutePath)
                        player.prepare()
                        return true
                    }
                } catch (_: Exception) {}

                // Strategy 2: AssetFileDescriptor
                try {
                    val afd = appContext?.resources?.openRawResourceFd(R.raw.pal_pal)
                    if (afd != null) {
                        try {
                            player.reset()
                            applyAudioAttributes(player)
                            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            player.prepare()
                            return true
                        } finally {
                            try { afd.close() } catch (_: Exception) {}
                        }
                    }
                } catch (_: Exception) {}

                // Strategy 3: android.resource URI
                try {
                    player.reset()
                    applyAudioAttributes(player)
                    val resUri = Uri.parse("android.resource://${appContext!!.packageName}/${R.raw.pal_pal}")
                    player.setDataSource(appContext!!, resUri)
                    player.prepare()
                    return true
                } catch (_: Exception) {}
            }

            player.reset()
            applyAudioAttributes(player)
            player.setDataSource(appContext!!, Uri.parse(song.uriString))
            player.prepare()
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun safeStopRelease(mp: MediaPlayer?) {
        if (mp == null) return
        try {
            if (mp.isPlaying) {
                mp.pause()
            }
        } catch (_: Exception) {}
        try {
            mp.reset()
        } catch (_: Exception) {}
        try {
            mp.release()
        } catch (_: Exception) {}
    }

    fun playSong(song: SongEntity, playlist: List<SongEntity>? = null, isCrossfade: Boolean = false) {
        if (playlist != null) currentPlaylist = playlist
        if (volume.value <= 0.05f) {
            volume.value = 1.0f
        }

        isSongCompletedForCount = false

        safeStopRelease(activePlayer)
        val newPlayer = MediaPlayer()
        val prepared = preparePlayerForSong(newPlayer, song)
        if (!prepared) {
            safeStopRelease(newPlayer)
            return
        }

        try {
            if (song.trimStart > 0) {
                newPlayer.seekTo(song.trimStart)
            }

            applySpeedToPlayer(newPlayer, actualSpeed.value)

            val vol = volume.value
            newPlayer.setVolume(vol, vol)
            newPlayer.start()

            activePlayer = newPlayer
            isPlaying.value = true
            currentSong.value = song
            duration.value = newPlayer.duration

            newPlayer.setOnCompletionListener {
                handleSongFinished()
            }
            newPlayer.setOnErrorListener { _, _, _ ->
                isPlaying.value = false
                true
            }
        } catch (e: Exception) {
            e.printStackTrace()
            safeStopRelease(newPlayer)
        }

        updateNotification()
    }

    private fun handleSongFinished() {
        if (isTransitioning) return
        isTransitioning = true
        scope.launch {
            try {
                if (!isSongCompletedForCount) {
                    isSongCompletedForCount = true
                    currentSong.value?.let { onSongCompletedCallback?.invoke(it) }
                }

                if (repeatMode.value == RepeatMode.ONE) {
                    val start = currentSong.value?.trimStart ?: 0
                    activePlayer?.seekTo(start)
                    activePlayer?.start()
                    isPlaying.value = true
                    isSongCompletedForCount = false
                } else {
                    playNext()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                delay(800)
                isTransitioning = false
            }
        }
    }

    fun togglePlayPause() {
        if (activePlayer == null) {
            val songToPlay = currentSong.value ?: currentPlaylist.firstOrNull()
            if (songToPlay != null) {
                playSong(songToPlay, currentPlaylist.ifEmpty { listOf(songToPlay) })
                return
            }
        }
        if (activePlayer?.isPlaying == true) {
            activePlayer?.pause()
            isPlaying.value = false
        } else {
            activePlayer?.start()
            isPlaying.value = true
        }
        updateNotification()
    }

    fun playNext() {
        if (currentPlaylist.isEmpty()) {
            currentSong.value?.let { playSong(it) }
            return
        }
        val cur = currentSong.value
        val currentIndex = currentPlaylist.indexOfFirst { it.id == cur?.id }
        val nextSong = if (currentIndex != -1 && currentIndex < currentPlaylist.size - 1) {
            currentPlaylist[currentIndex + 1]
        } else {
            currentPlaylist.firstOrNull()
        }
        nextSong?.let { playSong(it) }
    }

    fun playPrevious() {
        if (currentPlaylist.isEmpty()) {
            currentSong.value?.let { playSong(it) }
            return
        }
        val cur = currentSong.value
        val currentIndex = currentPlaylist.indexOfFirst { it.id == cur?.id }
        val prevSong = if (currentIndex > 0) {
            currentPlaylist[currentIndex - 1]
        } else {
            currentPlaylist.lastOrNull()
        }
        prevSong?.let { playSong(it) }
    }

    fun seekTo(posMs: Int) {
        try {
            activePlayer?.seekTo(posMs)
            currentPosition.value = posMs
        } catch (_: Exception) {}
    }

    fun toggleRepeat() {
        repeatMode.value = if (repeatMode.value == RepeatMode.ALL) RepeatMode.ONE else RepeatMode.ALL
    }

    // --- Volume Controls ---
    fun volStep(direction: Int) { // +1 or -1
        val stepFrac = volumeStep.value / 100f
        val newVol = (volume.value + (direction * stepFrac)).coerceIn(0f, 1f)
        setVolume(newVol)
    }

    fun setVolume(vol: Float) {
        val bounded = vol.coerceIn(0f, 1f)
        volume.value = bounded
        try {
            activePlayer?.setVolume(bounded, bounded)
        } catch (_: Exception) {}
        try {
            appContext?.getSharedPreferences("nexo_v2_prefs", Context.MODE_PRIVATE)
                ?.edit()
                ?.putFloat("vol", bounded)
                ?.apply()
        } catch (_: Exception) {}
    }

    fun setVolumeStep(step: Int) {
        volumeStep.value = step.coerceIn(1, 20)
    }

    // --- Voice Effect / Centered FX ---
    fun updateFX(sliderVal: Int) {
        fxSliderValue.value = sliderVal
        val speed: Float = when {
            sliderVal == 0 -> 1.0f
            sliderVal > 0 -> 1.0f + (sliderVal / 100f) * (fxSpeedLimit.value - 1.0f)
            else -> max(0.10f, 1.0f - (abs(sliderVal) / 100f) * 0.90f)
        }
        actualSpeed.value = speed
        activePlayer?.let { applySpeedToPlayer(it, speed) }
    }

    fun resetFX() {
        updateFX(0)
    }

    fun setFxLimit(limit: Float) {
        fxSpeedLimit.value = limit
        updateFX(fxSliderValue.value)
    }

    private fun applySpeedToPlayer(player: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val params = player.playbackParams
                params.speed = speed
                player.playbackParams = params
            } catch (_: Exception) {}
        }
    }

    // --- Fast Forward & Rewind Gestures ---
    fun startFastForward() {
        isFastForwarding = true
        activePlayer?.let { applySpeedToPlayer(it, 2.0f) }
    }

    fun stopFastForward() {
        if (isFastForwarding) {
            isFastForwarding = false
            activePlayer?.let { applySpeedToPlayer(it, actualSpeed.value) }
        }
    }

    fun startFastRewind() {
        rewindJob?.cancel()
        rewindJob = scope.launch {
            while (isActive) {
                val cur = currentPosition.value
                val newPos = max(0, cur - 2000)
                seekTo(newPos)
                delay(150)
            }
        }
    }

    fun stopFastRewind() {
        rewindJob?.cancel()
        rewindJob = null
    }

    // --- Sleep Timer ---
    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            sleepTimerMinutesLeft.value = 0
            return
        }
        sleepTimerMinutesLeft.value = minutes
        sleepTimerJob = scope.launch {
            var left = minutes
            while (left > 0) {
                delay(60000L)
                left--
                sleepTimerMinutesLeft.value = left
            }
            if (activePlayer?.isPlaying == true) {
                activePlayer?.pause()
                isPlaying.value = false
                updateNotification()
            }
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerMinutesLeft.value = 0
    }

    private fun updateNotification() {
        if (appContext == null) return
        try {
            val intent = Intent(appContext, MusicService::class.java).apply {
                action = "UPDATE"
            }
            ContextCompat.startForegroundService(appContext!!, intent)
        } catch (_: Exception) {}
    }
}
