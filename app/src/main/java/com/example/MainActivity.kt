package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.support.v4.media.session.MediaSessionCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.*
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

// --- Room Database ---
@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uriString: String,
    val title: String,
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val trimStart: Int = 0,
    val trimEnd: Int = 0,
    val isVideo: Boolean = false
)

@Entity(tableName = "moods")
data class MoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

@Entity(primaryKeys = ["moodId", "songId"])
data class MoodSongCrossRef(
    val moodId: Long,
    val songId: Long
)

@Dao
interface MusicDao {
    @Query("SELECT * FROM songs ORDER BY isPinned DESC, id DESC")
    fun getAllSongs(): Flow<List<SongEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSong(song: SongEntity): Long

    @Update
    suspend fun updateSong(song: SongEntity)

    @Delete
    suspend fun deleteSong(song: SongEntity)

    @Query("SELECT * FROM moods")
    fun getAllMoods(): Flow<List<MoodEntity>>

    @Insert
    suspend fun insertMood(mood: MoodEntity)
    
    @Delete
    suspend fun deleteMood(mood: MoodEntity)
    
    @Update
    suspend fun updateMood(mood: MoodEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMoodSongCrossRef(crossRef: MoodSongCrossRef)

    @Query("SELECT songs.* FROM songs INNER JOIN MoodSongCrossRef ON songs.id = MoodSongCrossRef.songId WHERE MoodSongCrossRef.moodId = :moodId ORDER BY songs.isPinned DESC, songs.id DESC")
    fun getSongsForMood(moodId: Long): Flow<List<SongEntity>>
}

@Database(entities = [SongEntity::class, MoodEntity::class, MoodSongCrossRef::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun musicDao(): MusicDao
}

// --- Colors & Themes ---
val RedPrimary = Color(0xFFF8465B)
val BgLight = Color(0xFFFFFFFF)
val BgDark = Color(0xFF121212)
val SurfaceLight = Color(0xFFF8F9FA)
val SurfaceDarker = Color(0xFF1E1E1E)
val TextDark = Color(0xFF1F2937)
val TextLight = Color(0xFFF3F4F6)
val TextGrey = Color(0xFF9CA3AF)

data class NexoTheme(
    val id: String,
    val name: String,
    val isGradient: Boolean,
    val backgroundBrush: Brush? = null,
    val cardBrush: Brush? = null,
    val cardColor: Color = SurfaceLight,
    val cardBorderColor: Color = Color(0xFFEEEEEE),
    val primaryColor: Color = RedPrimary,
    val textColor: Color = TextDark,
    val secondaryTextColor: Color = TextGrey,
    val searchBarColor: Color = Color(0xFFF3F4F6),
    val playerBackground: Color = Color.White,
    val playerBrush: Brush? = null,
    val previewGradient: List<Color>
)

val AllAppThemes = listOf(
    // 1. Red & White (Default Solid Theme - Zero Glassmorphism)
    NexoTheme(
        id = "red_white",
        name = "Red & White",
        isGradient = false,
        backgroundBrush = null,
        cardColor = SurfaceLight,
        cardBrush = null,
        cardBorderColor = Color(0xFFEEEEEE),
        primaryColor = RedPrimary,
        textColor = TextDark,
        secondaryTextColor = TextGrey,
        searchBarColor = Color(0xFFF3F4F6),
        playerBackground = Color.White,
        playerBrush = null,
        previewGradient = listOf(RedPrimary, Color(0xFFFFFFFF))
    ),
    // 2. Rose Blossom (Screenshot 1: Soft Dusty Rose & Pink Gradient)
    NexoTheme(
        id = "rose_blossom",
        name = "Rose Blossom",
        isGradient = true,
        backgroundBrush = Brush.verticalGradient(
            listOf(Color(0xFFE5A0AC), Color(0xFFE5A9B4), Color(0xFFD58A9D), Color(0xFFCA7C90))
        ),
        cardColor = Color(0xFFE8ADB8).copy(alpha = 0.85f),
        cardBorderColor = Color.White.copy(alpha = 0.45f),
        primaryColor = Color(0xFFE0667C),
        textColor = Color.White,
        secondaryTextColor = Color.White.copy(alpha = 0.75f),
        searchBarColor = Color(0xFFECAEB9).copy(alpha = 0.65f),
        playerBackground = Color(0xFFE39CAE).copy(alpha = 0.94f),
        playerBrush = Brush.verticalGradient(
            listOf(Color(0xFFE8A4B4).copy(alpha = 0.95f), Color(0xFFD4899E).copy(alpha = 0.98f))
        ),
        previewGradient = listOf(Color(0xFFE5A0AC), Color(0xFFD58A9D))
    ),
    // 3. Sunset Glow (Amber Peach to Neon Pink Gradient)
    NexoTheme(
        id = "sunset_glow",
        name = "Sunset Glow",
        isGradient = true,
        backgroundBrush = Brush.verticalGradient(
            listOf(Color(0xFFFDB558), Color(0xFFF78C6F), Color(0xFFF06B92), Color(0xFFE74FA2))
        ),
        cardColor = Color(0xFFF6868B).copy(alpha = 0.85f),
        cardBrush = null,
        cardBorderColor = Color.White.copy(alpha = 0.50f),
        primaryColor = Color(0xFFFF3366),
        textColor = Color.White,
        secondaryTextColor = Color.White.copy(alpha = 0.8f),
        searchBarColor = Color(0xFFF99D78).copy(alpha = 0.65f),
        playerBackground = Color(0xFFE74FA2).copy(alpha = 0.95f),
        playerBrush = Brush.verticalGradient(
            listOf(Color(0xFFF47B80).copy(alpha = 0.95f), Color(0xFFE44C99).copy(alpha = 0.98f))
        ),
        previewGradient = listOf(Color(0xFFFDB558), Color(0xFFE74FA2))
    ),
    // 4. Cyber Emerald (Screenshot 3: Vibrant Cyan-Teal to Neon Emerald Green)
    NexoTheme(
        id = "cyber_emerald",
        name = "Cyber Emerald",
        isGradient = true,
        backgroundBrush = Brush.verticalGradient(
            listOf(Color(0xFF00CFB6), Color(0xFF00C36D), Color(0xFF00B342), Color(0xFF009F36))
        ),
        cardColor = Color(0xFF00D860).copy(alpha = 0.88f),
        cardBorderColor = Color.White.copy(alpha = 0.5f),
        primaryColor = Color(0xFF00E676),
        textColor = Color.White,
        secondaryTextColor = Color.White.copy(alpha = 0.8f),
        searchBarColor = Color(0xFF00BFA5).copy(alpha = 0.55f),
        playerBackground = Color(0xFF00B74A).copy(alpha = 0.95f),
        playerBrush = Brush.verticalGradient(
            listOf(Color(0xFF00C65A).copy(alpha = 0.95f), Color(0xFF00A33B).copy(alpha = 0.98f))
        ),
        previewGradient = listOf(Color(0xFF00CFB6), Color(0xFF00B342))
    ),
    // 5. Midnight OLED (Pure AMOLED Black)
    NexoTheme(
        id = "midnight_oled",
        name = "Midnight OLED",
        isGradient = true,
        backgroundBrush = Brush.verticalGradient(
            listOf(Color(0xFF000000), Color(0xFF080D1A), Color(0xFF020408))
        ),
        cardColor = Color(0xFF0E1526),
        cardBorderColor = Color(0xFF1E293B),
        primaryColor = Color(0xFF38BDF8),
        textColor = Color(0xFFF8FAFC),
        secondaryTextColor = Color(0xFF94A3B8),
        searchBarColor = Color(0xFF11192C),
        playerBackground = Color(0xFF080C17),
        previewGradient = listOf(Color(0xFF000000), Color(0xFF38BDF8))
    ),
    // 6. Lavender Dream (Pastel Violet to Indigo)
    NexoTheme(
        id = "lavender_dream",
        name = "Lavender Dream",
        isGradient = true,
        backgroundBrush = Brush.verticalGradient(
            listOf(Color(0xFFA78BFA), Color(0xFF8B5CF6), Color(0xFF6D28D9))
        ),
        cardColor = Color(0xFF9F75FF).copy(alpha = 0.82f),
        cardBorderColor = Color.White.copy(alpha = 0.45f),
        primaryColor = Color(0xFFF472B6),
        textColor = Color.White,
        secondaryTextColor = Color.White.copy(alpha = 0.8f),
        searchBarColor = Color(0xFF9361FF).copy(alpha = 0.65f),
        playerBackground = Color(0xFF7C3AED).copy(alpha = 0.94f),
        previewGradient = listOf(Color(0xFFA78BFA), Color(0xFF6D28D9))
    ),
    // 7. Ocean Horizon (Azure to Deep Blue)
    NexoTheme(
        id = "ocean_horizon",
        name = "Ocean Horizon",
        isGradient = true,
        backgroundBrush = Brush.verticalGradient(
            listOf(Color(0xFF0284C7), Color(0xFF0369A1), Color(0xFF075985))
        ),
        cardColor = Color(0xFF0EA5E9).copy(alpha = 0.80f),
        cardBorderColor = Color.White.copy(alpha = 0.45f),
        primaryColor = Color(0xFF38BDF8),
        textColor = Color.White,
        secondaryTextColor = Color.White.copy(alpha = 0.8f),
        searchBarColor = Color(0xFF0284C7).copy(alpha = 0.65f),
        playerBackground = Color(0xFF0369A1).copy(alpha = 0.94f),
        previewGradient = listOf(Color(0xFF0284C7), Color(0xFF075985))
    ),
    // 8. Cherry Velvet (Deep Crimson to Burgundy)
    NexoTheme(
        id = "cherry_velvet",
        name = "Cherry Velvet",
        isGradient = true,
        backgroundBrush = Brush.verticalGradient(
            listOf(Color(0xFF9F1239), Color(0xFF881337), Color(0xFF4C0519))
        ),
        cardColor = Color(0xFFBE123C).copy(alpha = 0.80f),
        cardBorderColor = Color.White.copy(alpha = 0.4f),
        primaryColor = Color(0xFFFB7185),
        textColor = Color.White,
        secondaryTextColor = Color.White.copy(alpha = 0.8f),
        searchBarColor = Color(0xFF9F1239).copy(alpha = 0.65f),
        playerBackground = Color(0xFF881337).copy(alpha = 0.94f),
        previewGradient = listOf(Color(0xFF9F1239), Color(0xFF4C0519))
    ),
    // 9. Champagne Gold (Luxury Obsidian & Gold)
    NexoTheme(
        id = "champagne_gold",
        name = "Champagne Gold",
        isGradient = true,
        backgroundBrush = Brush.verticalGradient(
            listOf(Color(0xFF231F1A), Color(0xFF181512), Color(0xFF0F0D0B))
        ),
        cardColor = Color(0xFF2E2922),
        cardBorderColor = Color(0xFFD4AF37).copy(alpha = 0.45f),
        primaryColor = Color(0xFFF59E0B),
        textColor = Color(0xFFFEF3C7),
        secondaryTextColor = Color(0xFFD4AF37).copy(alpha = 0.8f),
        searchBarColor = Color(0xFF2E2922),
        playerBackground = Color(0xFF1B1713),
        previewGradient = listOf(Color(0xFF231F1A), Color(0xFFF59E0B))
    ),
    // 10. Mint Aura (Calm Mint & Forest Sage)
    NexoTheme(
        id = "mint_aura",
        name = "Mint Aura",
        isGradient = true,
        backgroundBrush = Brush.verticalGradient(
            listOf(Color(0xFF6EE7B7), Color(0xFF34D399), Color(0xFF059669))
        ),
        cardColor = Color(0xFF10B981).copy(alpha = 0.80f),
        cardBorderColor = Color.White.copy(alpha = 0.45f),
        primaryColor = Color(0xFF047857),
        textColor = Color.White,
        secondaryTextColor = Color.White.copy(alpha = 0.85f),
        searchBarColor = Color(0xFF34D399).copy(alpha = 0.65f),
        playerBackground = Color(0xFF059669).copy(alpha = 0.94f),
        previewGradient = listOf(Color(0xFF6EE7B7), Color(0xFF059669))
    ),
    // 11. Cyberpunk Synth (Neon Violet & Hot Pink)
    NexoTheme(
        id = "cyberpunk_synth",
        name = "Cyberpunk Synth",
        isGradient = true,
        backgroundBrush = Brush.verticalGradient(
            listOf(Color(0xFF4338CA), Color(0xFF6D28D9), Color(0xFFBE185D))
        ),
        cardColor = Color(0xFF7C3AED).copy(alpha = 0.80f),
        cardBorderColor = Color(0xFFF43F5E).copy(alpha = 0.6f),
        primaryColor = Color(0xFFF43F5E),
        textColor = Color.White,
        secondaryTextColor = Color.White.copy(alpha = 0.8f),
        searchBarColor = Color(0xFF6D28D9).copy(alpha = 0.65f),
        playerBackground = Color(0xFF5B21B6).copy(alpha = 0.94f),
        previewGradient = listOf(Color(0xFF4338CA), Color(0xFFBE185D))
    ),
    // 12. Royal Amethyst (Imperial Purple to Indigo)
    NexoTheme(
        id = "royal_amethyst",
        name = "Royal Amethyst",
        isGradient = true,
        backgroundBrush = Brush.verticalGradient(
            listOf(Color(0xFF581C87), Color(0xFF3B0764), Color(0xFF1E1B4B))
        ),
        cardColor = Color(0xFF6B21A8).copy(alpha = 0.80f),
        cardBorderColor = Color.White.copy(alpha = 0.4f),
        primaryColor = Color(0xFFC084FC),
        textColor = Color.White,
        secondaryTextColor = Color.White.copy(alpha = 0.8f),
        searchBarColor = Color(0xFF581C87).copy(alpha = 0.65f),
        playerBackground = Color(0xFF3B0764).copy(alpha = 0.94f),
        previewGradient = listOf(Color(0xFF581C87), Color(0xFF1E1B4B))
    )
)

fun getAppTheme(id: String): NexoTheme {
    return AllAppThemes.find { it.id == id } ?: AllAppThemes[0]
}

val ThemeColors = listOf(
    RedPrimary,            // Nexo Red
    Color(0xFF3B82F6),     // Ocean Blue
    Color(0xFF10B981),     // Emerald Green
    Color(0xFF8B5CF6),     // Purple Violet
    Color(0xFFF59E0B),     // Sunset Amber
    Color(0xFFEC4899),     // Neon Pink
    Color(0xFF06B6D4)      // Cyan Teal
)

fun Modifier.dashedBorder(
    width: androidx.compose.ui.unit.Dp,
    color: Color,
    cornerRadius: androidx.compose.ui.unit.Dp,
    dashLength: Float = 20f,
    gapLength: Float = 14f
) = this.drawBehind {
    val stroke = Stroke(
        width = width.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashLength, gapLength), 0f)
    )
    drawRoundRect(
        color = color,
        style = stroke,
        cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
    )
}

enum class RepeatMode { ALL, ONE, SHUFFLE }

// --- Album Art Cache ---
object ArtCache {
    private val cache = android.util.LruCache<String, ImageBitmap>(50)
    suspend fun get(context: Context, uriString: String): ImageBitmap? {
        cache.get(uriString)?.let { return it }
        return withContext(Dispatchers.IO) {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, Uri.parse(uriString))
                mmr.embeddedPicture?.let { data ->
                    val bmp = BitmapFactory.decodeByteArray(data, 0, data.size).asImageBitmap()
                    cache.put(uriString, bmp)
                    bmp
                }
            } catch (e: Exception) { null } finally {
                try { mmr.release() } catch (e: Exception) {}
            }
        }
    }
}

@Composable
fun PlayingAudioWaves(
    modifier: Modifier = Modifier,
    color: Color = Color.White
) {
    val infiniteTransition = rememberInfiniteTransition(label = "audio_waves")
    val h1 by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "h1"
    )
    val h2 by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.20f,
        animationSpec = infiniteRepeatable(
            animation = tween(360, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "h2"
    )
    val h3 by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(480, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "h3"
    )
    val h4 by infiniteTransition.animateFloat(
        initialValue = 0.70f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(390, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "h4"
    )

    Row(
        modifier = modifier.height(18.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(h1, h2, h3, h4).forEach { heightFraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight(heightFraction)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(color)
            )
        }
    }
}

@Composable
fun rememberRotatingAngle(isPlaying: Boolean, speedDegreesPerSec: Float = 45f): Float {
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        var lastTime = System.nanoTime()
        while (isPlaying) {
            withFrameNanos { frameTime ->
                val dt = (frameTime - lastTime) / 1_000_000_000f
                lastTime = frameTime
                angle = (angle + speedDegreesPerSec * dt) % 360f
            }
        }
    }
    return angle
}

// --- Global Audio Controller ---
@SuppressLint("StaticFieldLeak")
object AudioController {
    var mediaPlayer: MediaPlayer? = null
    val isPlaying = MutableStateFlow(false)
    val currentSong = MutableStateFlow<SongEntity?>(null)
    val currentPosition = MutableStateFlow(0)
    val duration = MutableStateFlow(0)
    val repeatMode = MutableStateFlow(RepeatMode.ALL)
    val playbackSpeed = MutableStateFlow(1.0f)
    val playbackPitch = MutableStateFlow(1.0f)
    val volume = MutableStateFlow(1.0f)
    
    var currentPlaylist = listOf<SongEntity>()
    var trimData = mutableMapOf<Long, Pair<Int, Int>>()
    
    var appContext: Context? = null
    private val scope = CoroutineScope(Dispatchers.Main)
    
    init {
        scope.launch {
            while (true) {
                if (isPlaying.value && mediaPlayer != null) {
                    try {
                        val pos = mediaPlayer!!.currentPosition
                        currentPosition.value = pos
                        currentSong.value?.let { song ->
                            val trim = trimData[song.id]
                            if (trim != null) {
                                if (trim.second > 0 && pos >= trim.second) playNext()
                                else if (trim.first > 0 && pos < trim.first) mediaPlayer!!.seekTo(trim.first)
                            }
                        }
                    } catch (e: Exception) {}
                }
                delay(100)
            }
        }
    }

    fun initContext(context: Context) {
        if (appContext == null) appContext = context.applicationContext
    }

    fun playSong(song: SongEntity, playlist: List<SongEntity>? = null) {
        if (playlist != null) currentPlaylist = playlist
        currentSong.value = song
        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            try {
                setDataSource(appContext!!, Uri.parse(song.uriString))
                prepare()
                val trim = trimData[song.id]
                if (trim != null && trim.first > 0) seekTo(trim.first)
                start()
                this@AudioController.duration.value = this.duration
                setVolume(volume.value, volume.value)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    playbackParams = playbackParams.setSpeed(playbackSpeed.value).setPitch(playbackPitch.value)
                }
                setOnCompletionListener { playNext() }
            } catch (e: Exception) {}
        }
        isPlaying.value = true
        updateNotification()
    }

    fun togglePlayPause() {
        if (mediaPlayer == null && currentPlaylist.isNotEmpty()) {
            playSong(currentPlaylist.first())
            return
        }
        if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause() else mediaPlayer?.start()
        isPlaying.value = mediaPlayer?.isPlaying == true
        updateNotification()
    }

    fun playNext() {
        if (currentPlaylist.isEmpty()) return
        val currentIndex = currentPlaylist.indexOfFirst { it.id == currentSong.value?.id }
        val nextSong = when (repeatMode.value) {
            RepeatMode.ONE -> currentSong.value
            RepeatMode.SHUFFLE -> currentPlaylist.random()
            RepeatMode.ALL -> if (currentIndex < currentPlaylist.size - 1 && currentIndex != -1) currentPlaylist[currentIndex + 1] else currentPlaylist.firstOrNull()
        }
        nextSong?.let { playSong(it) }
    }

    fun playPrevious() {
        if (currentPlaylist.isEmpty()) return
        val currentIndex = currentPlaylist.indexOfFirst { it.id == currentSong.value?.id }
        val prevSong = when (repeatMode.value) {
            RepeatMode.ONE -> currentSong.value
            RepeatMode.SHUFFLE -> currentPlaylist.random()
            RepeatMode.ALL -> if (currentIndex > 0) currentPlaylist[currentIndex - 1] else currentPlaylist.lastOrNull()
        }
        prevSong?.let { playSong(it) }
    }

    fun seekTo(position: Int) {
        mediaPlayer?.seekTo(position)
        currentPosition.value = position
    }

    fun updateVolume(vol: Float) {
        volume.value = vol
        mediaPlayer?.setVolume(vol, vol)
    }

    fun setSpeed(speed: Float) {
        playbackSpeed.value = speed
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            mediaPlayer?.let {
                try { if (it.isPlaying) it.playbackParams = it.playbackParams.setSpeed(speed).setPitch(playbackPitch.value) } catch (e: Exception) {}
            }
        }
    }
    
    fun setSpeedAndPitch(speed: Float, pitch: Float) {
        playbackSpeed.value = speed
        playbackPitch.value = pitch
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            mediaPlayer?.let {
                try { 
                    if (it.isPlaying) {
                        it.playbackParams = it.playbackParams.setSpeed(speed).setPitch(pitch)
                    } else {
                        it.playbackParams = it.playbackParams.setSpeed(speed).setPitch(pitch)
                        it.pause()
                    }
                } catch (e: Exception) {}
            }
        }
    }
    
    fun toggleRepeat() {
        repeatMode.value = when(repeatMode.value) {
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.SHUFFLE
            RepeatMode.SHUFFLE -> RepeatMode.ALL
        }
    }

    private fun updateNotification() {
        if (appContext == null) return
        val intent = Intent(appContext, MusicService::class.java)
        intent.action = "UPDATE"
        ContextCompat.startForegroundService(appContext!!, intent)
    }
}

// --- Foreground Service ---
class MusicService : Service() {
    private var mediaSession: MediaSessionCompat? = null

    override fun onCreate() {
        super.onCreate()
        mediaSession = MediaSessionCompat(this, "MusicService")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel("NEXO_MUSIC", "Nexo Music", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            stopForeground(true)
            stopSelf()
            return START_NOT_STICKY
        }
        showNotification()
        return START_STICKY
    }

    private fun showNotification() {
        val song = AudioController.currentSong.value ?: return
        
        val playIntent = PendingIntent.getBroadcast(this, 1, Intent(this, MusicActionReceiver::class.java).setAction("PLAY_PAUSE"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val nextIntent = PendingIntent.getBroadcast(this, 2, Intent(this, MusicActionReceiver::class.java).setAction("NEXT"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val prevIntent = PendingIntent.getBroadcast(this, 3, Intent(this, MusicActionReceiver::class.java).setAction("PREV"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        
        val notif = NotificationCompat.Builder(this, "NEXO_MUSIC")
            .setContentTitle(song.title)
            .setContentText("Nexo Music")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .addAction(android.R.drawable.ic_media_previous, "Previous", prevIntent)
            .addAction(if(AudioController.isPlaying.value) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play, "Pause", playIntent)
            .addAction(android.R.drawable.ic_media_next, "Next", nextIntent)
            .setStyle(androidx.media.app.NotificationCompat.MediaStyle().setMediaSession(mediaSession?.sessionToken).setShowActionsInCompactView(0, 1, 2))
            .setOngoing(AudioController.isPlaying.value)
            .build()
            
        startForeground(1, notif)
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() {
        super.onDestroy()
        mediaSession?.release()
    }
}

class MusicActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when(intent.action) {
            "PLAY_PAUSE" -> AudioController.togglePlayPause()
            "NEXT" -> AudioController.playNext()
            "PREV" -> AudioController.playPrevious()
        }
    }
}

// --- ViewModel ---
class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val db = Room.databaseBuilder(application, AppDatabase::class.java, "music_db").build()
    val dao = db.musicDao()
    private val prefs = application.getSharedPreferences("nexo_music_prefs", Context.MODE_PRIVATE)

    var allSongs by mutableStateOf(emptyList<SongEntity>())
    var moods by mutableStateOf(emptyList<MoodEntity>())
    
    var primaryColor by mutableStateOf(ThemeColors[0])
    var volumeStep by mutableStateOf(0.05f)
    var isDarkMode by mutableStateOf(false)
    var selectedTab by mutableStateOf(0)
    var searchQuery by mutableStateOf("")
    
    var showFavoritesPage by mutableStateOf(false)
    var showFullScreenPlayer by mutableStateOf(false)
    var isSyncing by mutableStateOf(false)
    var sleepTimerLeft by mutableStateOf(0)
    private var sleepTimerJob: Job? = null
    
    var currentThemeId by mutableStateOf("rose_blossom")
    var showThemeToast by mutableStateOf(false)
    var themeToastMessage by mutableStateOf("Theme Applied!")
    private var toastJob: Job? = null
    
    init {
        AudioController.initContext(application)
        
        // Load Prefs
        currentThemeId = prefs.getString("current_theme_id", "rose_blossom") ?: "rose_blossom"
        isDarkMode = prefs.getBoolean("dark_mode", false) // Red & White default
        AudioController.volume.value = prefs.getFloat("volume", 1.0f) // 100% default
        volumeStep = prefs.getFloat("volume_step", 0.05f)
        AudioController.playbackSpeed.value = prefs.getFloat("speed", 1.0f)
        selectedTab = prefs.getInt("selected_tab", 0)
        AudioController.repeatMode.value = RepeatMode.valueOf(prefs.getString("repeat_mode", RepeatMode.ALL.name) ?: RepeatMode.ALL.name)
        val defaultTheme = getAppTheme(currentThemeId)
        val colorInt = prefs.getInt("primary_color_argb", defaultTheme.primaryColor.toArgb())
        primaryColor = Color(colorInt)

        viewModelScope.launch {
            dao.getAllSongs().collect { songsList ->
                allSongs = songsList
                if (AudioController.currentPlaylist.isEmpty()) {
                    AudioController.currentPlaylist = songsList
                }
                songsList.forEach { song ->
                    if (song.trimStart > 0 || song.trimEnd > 0) {
                        AudioController.trimData[song.id] = Pair(song.trimStart, song.trimEnd)
                    }
                }
            }
        }
        viewModelScope.launch {
            dao.getAllMoods().collect { currentMoods ->
                // User request: Moods se "NomanFeel" default mood remove Karo
                val nomanMood = currentMoods.find {
                    it.name.replace(" ", "").equals("NomanFeel", ignoreCase = true)
                }
                if (nomanMood != null) {
                    dao.deleteMood(nomanMood)
                    return@collect
                }
                if (currentMoods.isEmpty()) {
                    dao.insertMood(MoodEntity(name = "Nature"))
                    dao.insertMood(MoodEntity(name = "Funk"))
                    dao.insertMood(MoodEntity(name = "Sweet"))
                } else {
                    moods = currentMoods
                }
            }
        }
    }

    fun triggerThemeToast(message: String) {
        themeToastMessage = message
        showThemeToast = true
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            delay(2000)
            showThemeToast = false
        }
    }

    fun selectTheme(themeId: String) {
        currentThemeId = themeId
        val theme = getAppTheme(themeId)
        primaryColor = theme.primaryColor
        savePrefs()
        triggerThemeToast(if (themeId == "red_white") "Red & White Applied!" else "${theme.name} Applied!")
    }

    fun resetTheme() {
        currentThemeId = "rose_blossom"
        isDarkMode = false
        primaryColor = RedPrimary
        savePrefs()
        triggerThemeToast("Theme Reset to Red & White!")
    }

    fun savePrefs() {
        prefs.edit().apply {
            putString("current_theme_id", currentThemeId)
            putBoolean("dark_mode", isDarkMode)
            putFloat("volume", AudioController.volume.value)
            putFloat("volume_step", volumeStep)
            putFloat("speed", AudioController.playbackSpeed.value)
            putInt("selected_tab", selectedTab)
            putString("repeat_mode", AudioController.repeatMode.value.name)
            putInt("primary_color_argb", primaryColor.toArgb())
        }.apply()
    }

    fun setThemeColor(color: Color) { primaryColor = color; savePrefs() }
    fun toggleDarkMode() { isDarkMode = !isDarkMode; savePrefs() }
    fun setTab(index: Int) { selectedTab = index; savePrefs() }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepTimerLeft = minutes
        if (minutes > 0) {
            sleepTimerJob = viewModelScope.launch {
                while (sleepTimerLeft > 0) { delay(60_000); sleepTimerLeft-- }
                if (AudioController.isPlaying.value) AudioController.togglePlayPause()
            }
        }
    }

    fun saveTrim(song: SongEntity, start: Int, end: Int) {
        viewModelScope.launch {
            val updated = song.copy(trimStart = start, trimEnd = end)
            dao.updateSong(updated)
            AudioController.trimData[song.id] = Pair(start, end)
            if (AudioController.currentSong.value?.id == song.id) {
                if (AudioController.currentPosition.value < start || AudioController.currentPosition.value > end) AudioController.seekTo(start)
            }
        }
    }

    fun updateSong(song: SongEntity) { viewModelScope.launch { dao.updateSong(song) } }
    
    fun deleteSong(song: SongEntity) {
        viewModelScope.launch {
            dao.deleteSong(song)
            if (AudioController.currentSong.value?.id == song.id) {
                AudioController.mediaPlayer?.release()
                AudioController.mediaPlayer = null
                AudioController.isPlaying.value = false
                AudioController.currentSong.value = null
            }
        }
    }
    
    fun addMood(name: String) { viewModelScope.launch { if (name.isNotBlank()) dao.insertMood(MoodEntity(name = name)) } }
    fun deleteMood(mood: MoodEntity) { viewModelScope.launch { dao.deleteMood(mood) } }
    fun updateMood(mood: MoodEntity) { viewModelScope.launch { dao.updateMood(mood) } }
    fun addSongToMood(songId: Long, moodId: Long) { viewModelScope.launch { dao.insertMoodSongCrossRef(MoodSongCrossRef(moodId, songId)) } }
    suspend fun getSongsForMoodSync(moodId: Long): List<SongEntity> = dao.getSongsForMood(moodId).first()

    fun autoSync(context: Context) {
        if (isSyncing) return
        viewModelScope.launch(Dispatchers.IO) {
            isSyncing = true
            val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            val projection = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.DISPLAY_NAME)
            val cursor = context.contentResolver.query(uri, projection, null, null, null)
            cursor?.use {
                val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val nameColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val existing = dao.getAllSongs().first().map { s -> s.uriString }
                while (it.moveToNext()) {
                    val id = it.getLong(idColumn)
                    val name = it.getString(nameColumn) ?: "Unknown"
                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id).toString()
                    if (!existing.contains(contentUri)) {
                        dao.insertSong(SongEntity(uriString = contentUri, title = name.substringBeforeLast('.')))
                    }
                }
            }
            delay(1500) // Keep animation visible for a moment
            isSyncing = false
        }
    }

    fun addFiles(uris: List<Uri>, context: Context, isVideo: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            for (uri in uris) {
                try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (e: Exception) {}
                val name = getFileName(uri, context)
                dao.insertSong(SongEntity(uriString = uri.toString(), title = name, isVideo = isVideo))
            }
        }
    }

    private fun getFileName(uri: Uri, context: Context): String {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index != -1) result = cursor.getString(index)
                }
            } finally { cursor?.close() }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/')
            if (cut != null && cut != -1) result = result.substring(cut + 1)
        }
        return result?.substringBeforeLast('.') ?: "Unknown"
    }
}

fun formatTime(ms: Int): String {
    val totalSeconds = ms / 1000
    return String.format("%02d:%02d", totalSeconds / 60, totalSeconds % 60)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MyApplicationTheme { NexoMusicApp() } }
    }
}

@Composable
fun NexoDialog(
    viewModel: MusicViewModel,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = getAppTheme(viewModel.currentThemeId)
    val dialogBg = if (theme.isGradient) {
        Color.White.copy(alpha = 0.22f)
    } else {
        if (viewModel.isDarkMode) SurfaceDarker else Color.White
    }
    val dialogBorder = if (theme.isGradient) {
        BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
    } else {
        BorderStroke(1.dp, if (viewModel.isDarkMode) Color(0xFF333333) else Color(0xFFE5E7EB))
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var visible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { visible = true }
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onDismiss() }
                .background(Color.Black.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(250)) + scaleIn(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.8f),
                exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.9f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .clip(RoundedCornerShape(28.dp))
                        .background(dialogBg)
                        .then(if (dialogBorder.width > 0.dp) Modifier.border(dialogBorder, RoundedCornerShape(28.dp)) else Modifier)
                        .clickable(enabled = false) {}
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = content
                )
            }
        }
    }
}

@Composable
fun NexoMusicApp(viewModel: MusicViewModel = viewModel()) {
    val context = LocalContext.current
    val theme = getAppTheme(viewModel.currentThemeId)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !theme.isGradient && !viewModel.isDarkMode
                insetsController.isAppearanceLightNavigationBars = !theme.isGradient && !viewModel.isDarkMode
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { map ->
        if (map.values.any { it }) viewModel.autoSync(context)
    }

    fun requestPermissions() {
        val perms = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.READ_MEDIA_AUDIO)
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            perms.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    LaunchedEffect(Unit) {
        var hasPerm = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        } else {
            hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
        if (hasPerm) viewModel.autoSync(context) else requestPermissions()
    }

    val addMusicLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris -> viewModel.addFiles(uris, context, isVideo = false) }
    val addVideoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris -> viewModel.addFiles(uris, context, isVideo = true) }

    val bgColor = if (theme.isGradient) Color.Transparent else (if (viewModel.isDarkMode) BgDark else BgLight)
    val surfaceColor = if (theme.isGradient) theme.cardColor else (if (viewModel.isDarkMode) SurfaceDarker else SurfaceLight)
    val textColor = if (theme.isGradient) theme.textColor else (if (viewModel.isDarkMode) TextLight else TextDark)
    val dividerColor = if (theme.isGradient) Color.White.copy(alpha = 0.2f) else (if (viewModel.isDarkMode) Color(0xFF333333) else Color(0xFFF0F0F0))

    var showGlobalSettings by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }

    val isPlaying by AudioController.isPlaying.collectAsState()
    val sharedDiscAngle = rememberRotatingAngle(isPlaying = isPlaying, speedDegreesPerSec = 40f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (theme.isGradient && theme.backgroundBrush != null) Modifier.background(theme.backgroundBrush)
                else Modifier.background(if (viewModel.isDarkMode) BgDark else BgLight)
            )
    ) {
        // Floating iOS-style "Theme Applied!" animated pill toast
        AnimatedVisibility(
            visible = viewModel.showThemeToast,
            enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                    slideInVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy)) { -it } +
                    scaleIn(spring(dampingRatio = Spring.DampingRatioLowBouncy), initialScale = 0.85f),
            exit = fadeOut(tween(250)) + slideOutVertically { -it } + scaleOut(targetScale = 0.9f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 18.dp)
                .zIndex(999f)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFE84FA0).copy(alpha = 0.95f))
                    .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(50))
                    .padding(horizontal = 24.dp, vertical = 10.dp)
            ) {
                Text(
                    text = viewModel.themeToastMessage,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }

        // Full-screen iOS navigation slide transitions with Spring physics
        AnimatedContent(
            targetState = when {
                viewModel.showFullScreenPlayer -> "FULL_SCREEN_PLAYER"
                showGlobalSettings -> "SETTINGS"
                viewModel.showFavoritesPage -> "FAVORITES"
                else -> "MAIN"
            },
            transitionSpec = {
                if (targetState == "FULL_SCREEN_PLAYER") {
                    (slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { it } + fadeIn(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    ) + scaleIn(
                        initialScale = 0.88f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )).togetherWith(
                        slideOutVertically(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ) { it / 5 } + fadeOut(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ) + scaleOut(
                            targetScale = 0.94f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        )
                    )
                } else if (initialState == "FULL_SCREEN_PLAYER") {
                    (slideInVertically(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    ) { -it / 5 } + fadeIn(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    ) + scaleIn(
                        initialScale = 0.94f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    )).togetherWith(
                        slideOutVertically(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { it } + fadeOut(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ) + scaleOut(
                            targetScale = 0.88f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        )
                    )
                } else if (targetState == "SETTINGS" || targetState == "FAVORITES") {
                    (slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn())
                        .togetherWith(slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 3 } + fadeOut())
                } else {
                    (slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 3 } + fadeIn())
                        .togetherWith(slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it } + fadeOut())
                }
            },
            label = "screen_transition"
        ) { screen ->
            when (screen) {
                "FULL_SCREEN_PLAYER" -> {
                    FullScreenPlayer(
                        viewModel = viewModel,
                        theme = theme,
                        onClose = { viewModel.showFullScreenPlayer = false },
                        rotatingAngle = sharedDiscAngle
                    )
                }
                "SETTINGS" -> {
                    FullScreenSettings(
                        viewModel = viewModel,
                        theme = theme,
                        bgColor = bgColor,
                        surfaceColor = surfaceColor,
                        textColor = textColor,
                        dividerColor = dividerColor,
                        onClose = { showGlobalSettings = false }
                    )
                }
                "FAVORITES" -> {
                    BackHandler { viewModel.showFavoritesPage = false }
                    Scaffold(
                        containerColor = Color.Transparent,
                        topBar = {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { viewModel.showFavoritesPage = false }) {
                                    Icon(
                                        Icons.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = if (theme.isGradient) Color.White else textColor,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    "Favorites",
                                    color = if (theme.isGradient) Color.White else textColor,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        bottomBar = { BottomPlayer(viewModel, theme, surfaceColor, textColor, rotatingAngle = sharedDiscAngle) }
                    ) { padding ->
                        Box(modifier = Modifier.padding(padding)) {
                            SongList(viewModel, viewModel.allSongs.filter { it.isFavorite }, surfaceColor, textColor)
                        }
                    }
                }
                else -> {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = Color.Transparent,
                        bottomBar = { BottomPlayer(viewModel, theme, surfaceColor, textColor, rotatingAngle = sharedDiscAngle) }
                    ) { innerPadding ->
                        if (viewModel.selectedTab == 1) {
                            BackHandler { viewModel.selectedTab = 0 }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { viewModel.selectedTab = 0 }) {
                                        Icon(
                                            Icons.Filled.ArrowBack,
                                            contentDescription = "Back",
                                            tint = if (theme.isGradient) Color.White else textColor,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        "Moods",
                                        color = if (theme.isGradient) Color.White else textColor,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                MoodsView(viewModel, theme, surfaceColor, textColor)
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                // Top Bar
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { viewModel.showFavoritesPage = true }) {
                                        Icon(
                                            imageVector = if (viewModel.allSongs.any { it.isFavorite }) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = "Favorites",
                                            tint = if (theme.isGradient) Color.White else viewModel.primaryColor,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    // Centered pill search bar
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .clip(RoundedCornerShape(23.dp))
                                            .background(
                                                if (theme.isGradient) theme.searchBarColor
                                                else (if (viewModel.isDarkMode) Color(0xFF262626) else Color(0xFFF1F3F5))
                                            )
                                            .then(
                                                if (theme.isGradient) Modifier.border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(23.dp))
                                                else Modifier.border(1.dp, dividerColor, RoundedCornerShape(23.dp))
                                            )
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                Icons.Default.Search,
                                                contentDescription = "Search",
                                                tint = if (theme.isGradient) Color.White.copy(alpha = 0.8f) else TextGrey,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            BasicTextField(
                                                value = viewModel.searchQuery,
                                                onValueChange = { viewModel.searchQuery = it },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                                textStyle = TextStyle(
                                                    color = if (theme.isGradient) Color.White else textColor,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                decorationBox = { innerTextField ->
                                                    if (viewModel.searchQuery.isEmpty()) {
                                                        Text(
                                                            "Search Nexo...",
                                                            color = if (theme.isGradient) Color.White.copy(alpha = 0.75f) else TextGrey,
                                                            fontSize = 15.sp
                                                        )
                                                    }
                                                    innerTextField()
                                                }
                                            )
                                            if (viewModel.searchQuery.isNotEmpty()) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Clear",
                                                    tint = if (theme.isGradient) Color.White.copy(alpha = 0.8f) else TextGrey,
                                                    modifier = Modifier.size(18.dp).clickable { viewModel.searchQuery = "" }
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    IconButton(onClick = { showEqualizer = true }) {
                                        Icon(
                                            Icons.Default.Equalizer,
                                            contentDescription = "Equalizer",
                                            tint = if (theme.isGradient) Color.White else viewModel.primaryColor,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(2.dp))

                                    IconButton(onClick = { showGlobalSettings = true }) {
                                        Icon(
                                            Icons.Default.MoreVert,
                                            contentDescription = "Settings",
                                            tint = if (theme.isGradient) Color.White else viewModel.primaryColor,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }

                                // Tabs: Library, Moods, Convert
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    listOf("Library", "Moods", "Convert").forEachIndexed { index, title ->
                                        val isSelected = viewModel.selectedTab == index
                                        val tabColor = if (theme.isGradient) {
                                            if (isSelected) Color.White else Color.White.copy(alpha = 0.70f)
                                        } else {
                                            if (isSelected) viewModel.primaryColor else TextGrey
                                        }
                                        val indicatorColor = if (theme.isGradient) {
                                            if (isSelected) Color.White else Color.Transparent
                                        } else {
                                            if (isSelected) viewModel.primaryColor else Color.Transparent
                                        }

                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .clickable { viewModel.setTab(index) }
                                                .padding(horizontal = 16.dp)
                                        ) {
                                            Text(
                                                text = title,
                                                color = tabColor,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                modifier = Modifier.padding(vertical = 10.dp),
                                                fontSize = 16.sp
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(56.dp)
                                                    .height(3.dp)
                                                    .background(
                                                        color = indicatorColor,
                                                        shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                                                    )
                                            )
                                        }
                                    }
                                }

                                if (!theme.isGradient) {
                                    HorizontalDivider(color = dividerColor, thickness = 1.dp)
                                } else {
                                    Spacer(modifier = Modifier.height(4.dp))
                                }

                                AnimatedContent(
                                    targetState = viewModel.selectedTab,
                                    transitionSpec = {
                                        (fadeIn(tween(300)) + slideInHorizontally { if (targetState > initialState) it else -it }).togetherWith(
                                            fadeOut(tween(300)) + slideOutHorizontally { if (targetState > initialState) -it else it }
                                        )
                                    },
                                    label = "tab_transition"
                                ) { targetTab ->
                                    when (targetTab) {
                                        0 -> LibraryView(viewModel, theme, surfaceColor, textColor, addMusicLauncher, ::requestPermissions)
                                        2 -> ConvertView(viewModel, theme, surfaceColor, textColor, addVideoLauncher)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Equalizer Dialog
        if (showEqualizer) {
            NexoDialog(
                viewModel = viewModel,
                onDismiss = { showEqualizer = false }
            ) {
                EqualizerView(
                    viewModel = viewModel,
                    theme = theme,
                    surfaceColor = surfaceColor,
                    textColor = textColor,
                    onClose = { showEqualizer = false }
                )
            }
        }
    }
}

@Composable
fun FullScreenSettings(
    viewModel: MusicViewModel,
    theme: NexoTheme,
    bgColor: Color,
    surfaceColor: Color,
    textColor: Color,
    dividerColor: Color,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val playbackSpeed by AudioController.playbackSpeed.collectAsState()
    val themeRows = remember { AllAppThemes.chunked(2) }
    var newMoodNameInSettings by remember { mutableStateOf("") }
    var moodToRenameInSettings by remember { mutableStateOf<MoodEntity?>(null) }
    var showAddMoodDialogInSettings by remember { mutableStateOf(false) }
    val dialogTextColor = if (theme.isGradient) Color.White else (if (viewModel.isDarkMode) TextLight else TextDark)

    if (showAddMoodDialogInSettings) {
        NexoDialog(viewModel, onDismiss = { showAddMoodDialogInSettings = false }) {
            Text("Create New Mood", color = dialogTextColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = newMoodNameInSettings,
                onValueChange = { newMoodNameInSettings = it },
                placeholder = { Text("Mood name...", color = if (theme.isGradient) Color.White.copy(alpha = 0.6f) else TextGrey) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = viewModel.primaryColor,
                    unfocusedBorderColor = if (theme.isGradient) Color.White else Color(0xFFCCCCCC),
                    focusedTextColor = dialogTextColor,
                    unfocusedTextColor = dialogTextColor
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { showAddMoodDialogInSettings = false }) {
                    Text("Cancel", color = if (theme.isGradient) Color.White else TextGrey)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (newMoodNameInSettings.isNotBlank()) {
                            viewModel.addMood(newMoodNameInSettings)
                            newMoodNameInSettings = ""
                        }
                        showAddMoodDialogInSettings = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)
                ) {
                    Text("Create", color = Color.White)
                }
            }
        }
    }

    if (moodToRenameInSettings != null) {
        var renameText by remember { mutableStateOf(moodToRenameInSettings!!.name) }
        NexoDialog(viewModel, onDismiss = { moodToRenameInSettings = null }) {
            Text("Rename Mood", color = dialogTextColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = renameText,
                onValueChange = { renameText = it },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = viewModel.primaryColor,
                    unfocusedBorderColor = if (theme.isGradient) Color.White else Color(0xFFCCCCCC),
                    focusedTextColor = dialogTextColor,
                    unfocusedTextColor = dialogTextColor
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { moodToRenameInSettings = null }) {
                    Text("Cancel", color = if (theme.isGradient) Color.White else TextGrey)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (renameText.isNotBlank()) {
                            viewModel.updateMood(moodToRenameInSettings!!.copy(name = renameText))
                        }
                        moodToRenameInSettings = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)
                ) {
                    Text("Save", color = Color.White)
                }
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = if (theme.isGradient) Color.White else textColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Settings",
                    color = if (theme.isGradient) Color.White else textColor,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Card background styling for settings
            val cardBg = if (theme.isGradient) theme.cardColor else (if (viewModel.isDarkMode) SurfaceDarker else Color.White)
            val cardBorder = if (theme.isGradient) BorderStroke(1.2.dp, theme.cardBorderColor)
                             else BorderStroke(1.dp, if (viewModel.isDarkMode) Color(0xFF2E2E2E) else Color(0xFFEEEEEE))
            val headerTextColor = if (theme.isGradient) Color.White else textColor
            val subTextColor = if (theme.isGradient) Color.White.copy(alpha = 0.75f) else TextGrey

            // 1. Change UI Colour
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(20.dp),
                border = cardBorder,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = viewModel.primaryColor)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Change UI Colour", color = headerTextColor, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Select accent colour for highlights & controls:", color = subTextColor, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ThemeColors.forEach { color ->
                            val isSelected = viewModel.primaryColor == color
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .clickable { viewModel.setThemeColor(color) }
                                    .then(
                                        if (isSelected) Modifier.border(3.dp, if (theme.isGradient || viewModel.isDarkMode) Color.White else Color.Black.copy(alpha = 0.6f), CircleShape)
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 2. Dark Mode
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(20.dp),
                border = cardBorder,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            if (viewModel.isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = null,
                            tint = viewModel.primaryColor
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("DarkMode", color = headerTextColor, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(
                                if (viewModel.isDarkMode) "Dark theme enabled" else "Light theme enabled",
                                color = subTextColor,
                                fontSize = 13.sp
                            )
                        }
                    }
                    Switch(
                        checked = viewModel.isDarkMode,
                        onCheckedChange = { viewModel.toggleDarkMode() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = viewModel.primaryColor,
                            checkedTrackColor = viewModel.primaryColor.copy(alpha = 0.5f)
                        )
                    )
                }
            }

            // 3. App Theme (Directly under Dark Mode as requested)
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(20.dp),
                border = cardBorder,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ColorLens, contentDescription = null, tint = viewModel.primaryColor)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("App Theme", color = headerTextColor, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text("12+ gorgeous themes & full screenshot styles", color = subTextColor, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // RESET THEME BUTTON (Sabse Uper as requested by user)
                    Button(
                        onClick = { viewModel.resetTheme() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RedPrimary.copy(alpha = 0.12f),
                            contentColor = RedPrimary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, RedPrimary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(22.dp), tint = RedPrimary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text("Reset Theme (Red & White)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = RedPrimary)
                            Text("Default solid theme (Zero glassmorphism)", fontSize = 11.sp, color = RedPrimary.copy(alpha = 0.8f))
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 12 Themes in 2 columns
                    themeRows.forEach { rowThemes ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowThemes.forEach { appTheme ->
                                val isSelected = viewModel.currentThemeId == appTheme.id
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(76.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .then(
                                            if (appTheme.isGradient && appTheme.backgroundBrush != null) {
                                                Modifier.background(appTheme.backgroundBrush)
                                            } else if (appTheme.id == "midnight_oled") {
                                                Modifier.background(Color.Black)
                                            } else {
                                                Modifier.background(Color.White)
                                            }
                                        )
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) {
                                                if (appTheme.isGradient) Color.White else RedPrimary
                                            } else {
                                                if (appTheme.isGradient) Color.White.copy(alpha = 0.35f) else Color(0xFFDDDDDD)
                                            },
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable { viewModel.selectTheme(appTheme.id) }
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = appTheme.name,
                                            color = if (appTheme.isGradient || appTheme.id == "midnight_oled") Color.White else TextDark,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                        if (isSelected) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .background(
                                                        if (appTheme.isGradient) Color.White.copy(alpha = 0.95f) else RedPrimary,
                                                        CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = "Active",
                                                    tint = if (appTheme.isGradient) Color.Black else Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (rowThemes.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // 4. Sleep Timer
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(20.dp),
                border = cardBorder,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bedtime, contentDescription = null, tint = viewModel.primaryColor)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Sleep timer", color = headerTextColor, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (viewModel.sleepTimerLeft > 0) "Status: ${viewModel.sleepTimerLeft} mins remaining" else "Status: Off",
                                color = if (viewModel.sleepTimerLeft > 0) viewModel.primaryColor else subTextColor,
                                fontSize = 13.sp,
                                fontWeight = if (viewModel.sleepTimerLeft > 0) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Quick Presets:", color = subTextColor, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0 to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m").forEach { (mins, label) ->
                            val isSelected = (mins == 0 && viewModel.sleepTimerLeft == 0) || (mins > 0 && viewModel.sleepTimerLeft == mins)
                            Button(
                                onClick = { viewModel.startSleepTimer(mins) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) viewModel.primaryColor else surfaceColor,
                                    contentColor = if (isSelected) Color.White else headerTextColor
                                ),
                                border = BorderStroke(1.dp, if (isSelected) viewModel.primaryColor else dividerColor),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f).height(36.dp)
                            ) {
                                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    var timerSlider by remember { mutableStateOf(viewModel.sleepTimerLeft.toFloat()) }
                    Slider(
                        value = timerSlider,
                        onValueChange = { timerSlider = it },
                        valueRange = 0f..120f,
                        colors = SliderDefaults.colors(
                            thumbColor = if (theme.isGradient) Color.White else viewModel.primaryColor,
                            activeTrackColor = if (theme.isGradient) Color.White else viewModel.primaryColor
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${timerSlider.toInt()} Minutes", color = headerTextColor, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Button(
                            onClick = { viewModel.startSleepTimer(timerSlider.toInt()) },
                            colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Apply", color = Color.White)
                        }
                    }
                }
            }

            // 5. Edit Moods
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(20.dp),
                border = cardBorder,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Mood, contentDescription = null, tint = viewModel.primaryColor)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("EditMoods", color = headerTextColor, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { showAddMoodDialogInSettings = true }) {
                            Icon(Icons.Default.AddCircle, contentDescription = "Add Mood", tint = viewModel.primaryColor, modifier = Modifier.size(28.dp))
                        }
                    }
                    Text("Manage mood playlists, rename or delete tags:", color = subTextColor, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    if (viewModel.moods.isEmpty()) {
                        Text("No moods created yet. Tap + to add.", color = subTextColor, fontSize = 14.sp)
                    } else {
                        viewModel.moods.forEach { mood ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .background(
                                        if (theme.isGradient) Color.White.copy(alpha = 0.15f)
                                        else (if (viewModel.isDarkMode) Color(0xFF141414) else Color(0xFFF9FAFB)),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (theme.isGradient) Color.White.copy(alpha = 0.25f)
                                        else (if (viewModel.isDarkMode) Color(0xFF262626) else Color(0xFFE5E7EB)),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(mood.name, color = headerTextColor, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Row {
                                    IconButton(
                                        onClick = { moodToRenameInSettings = mood },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Rename", tint = headerTextColor, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IconButton(
                                        onClick = { viewModel.deleteMood(mood) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = viewModel.primaryColor, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Volume Step & Playback Speed
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(20.dp),
                border = cardBorder,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = viewModel.primaryColor)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Volume & Audio Tuning", color = headerTextColor, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Volume Step: ${(viewModel.volumeStep * 100).toInt()}%", color = headerTextColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Slider(
                        value = viewModel.volumeStep,
                        onValueChange = { viewModel.volumeStep = it; viewModel.savePrefs() },
                        valueRange = 0.01f..0.2f,
                        colors = SliderDefaults.colors(
                            thumbColor = if (theme.isGradient) Color.White else viewModel.primaryColor,
                            activeTrackColor = if (theme.isGradient) Color.White else viewModel.primaryColor
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Playback Speed: ${String.format("%.1fx", playbackSpeed)}", color = headerTextColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Slider(
                        value = playbackSpeed,
                        onValueChange = { AudioController.setSpeed(it); viewModel.savePrefs() },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = if (theme.isGradient) Color.White else viewModel.primaryColor,
                            activeTrackColor = if (theme.isGradient) Color.White else viewModel.primaryColor
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 7. App Version at the very bottom
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(50.dp).background(viewModel.primaryColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Nexo Music", color = headerTextColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Version 1.0.0 (Build 1)", color = viewModel.primaryColor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Offline Audio & Video-to-Audio Player", color = subTextColor, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun LibraryView(
    viewModel: MusicViewModel,
    theme: NexoTheme,
    surfaceColor: Color,
    textColor: Color,
    addMusicLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    requestSync: () -> Unit
) {
    val context = LocalContext.current
    val infiniteTransition = rememberInfiniteTransition(label = "sync")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(1000, easing = LinearEasing)),
        label = "rotation"
    )

    var displayedSongs = viewModel.allSongs
    if (viewModel.searchQuery.isNotEmpty()) {
        displayedSongs = displayedSongs.filter { it.title.contains(viewModel.searchQuery, true) }
    }

    if (viewModel.allSongs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.Sync,
                    contentDescription = null,
                    tint = if (theme.isGradient) Color.White else viewModel.primaryColor,
                    modifier = Modifier.size(64.dp).rotate(if (viewModel.isSyncing) rotation else 0f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.autoSync(context) },
                    colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor),
                    shape = RoundedCornerShape(32.dp),
                    contentPadding = PaddingValues(horizontal = 32.dp, vertical = 16.dp)
                ) {
                    Text("Sync Music Now", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            // Pinned top row: Center "+ Add Music" and Right "Sync" button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                // Add Music button placed EXACTLY in the center
                Button(
                    onClick = { addMusicLauncher.launch("audio/*") },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (theme.isGradient) theme.searchBarColor.copy(alpha = 0.85f) else viewModel.primaryColor,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 11.dp),
                    border = if (theme.isGradient) BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)) else null,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text("+ Add Music", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                // Sync button pinned at far right
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            if (theme.isGradient) Color.White.copy(alpha = 0.22f)
                            else viewModel.primaryColor.copy(alpha = 0.12f)
                        )
                        .clickable { viewModel.autoSync(context) }
                        .align(Alignment.CenterEnd),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Sync,
                        contentDescription = "Sync",
                        tint = if (theme.isGradient) Color.White else viewModel.primaryColor,
                        modifier = Modifier.size(22.dp).rotate(if (viewModel.isSyncing) rotation else 0f)
                    )
                }
            }

            // Songs scroll smoothly beneath sticky buttons
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                SongList(viewModel, displayedSongs, surfaceColor, textColor)
            }
        }
    }
}

@Composable
fun MoodsView(viewModel: MusicViewModel, theme: NexoTheme, surfaceColor: Color, textColor: Color) {
    var showAddMood by remember { mutableStateOf(false) }
    var selectedMood by remember { mutableStateOf<MoodEntity?>(null) }
    var moodToEdit by remember { mutableStateOf<MoodEntity?>(null) }
    var menuExpandedMoodId by remember { mutableStateOf<Long?>(null) }
    val dialogTextColor = if (theme.isGradient) Color.White else (if (viewModel.isDarkMode) TextLight else TextDark)

    if (showAddMood) {
        var newMoodName by remember { mutableStateOf("") }
        NexoDialog(viewModel, onDismiss = { showAddMood = false }) {
            Text("Create New Mood", color = dialogTextColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = newMoodName,
                onValueChange = { newMoodName = it },
                placeholder = { Text("Mood name...", color = if (theme.isGradient) Color.White.copy(alpha = 0.6f) else TextGrey) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = viewModel.primaryColor,
                    unfocusedBorderColor = if (theme.isGradient) Color.White else Color(0xFFCCCCCC),
                    focusedTextColor = dialogTextColor,
                    unfocusedTextColor = dialogTextColor
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { showAddMood = false }) {
                    Text("Cancel", color = if (theme.isGradient) Color.White else TextGrey)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (newMoodName.isNotBlank()) viewModel.addMood(newMoodName)
                        showAddMood = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)
                ) { Text("Create", color = Color.White) }
            }
        }
    }

    if (moodToEdit != null) {
        var editName by remember { mutableStateOf(moodToEdit!!.name) }
        NexoDialog(viewModel, onDismiss = { moodToEdit = null }) {
            Text("Rename Mood", color = dialogTextColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = editName,
                onValueChange = { editName = it },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = viewModel.primaryColor,
                    unfocusedBorderColor = if (theme.isGradient) Color.White else Color(0xFFCCCCCC),
                    focusedTextColor = dialogTextColor,
                    unfocusedTextColor = dialogTextColor
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        viewModel.deleteMood(moodToEdit!!)
                        moodToEdit = null
                        selectedMood = null
                    },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (theme.isGradient) Color.White else viewModel.primaryColor
                    )
                ) { Text("Delete") }
                Button(
                    onClick = {
                        if (editName.isNotBlank()) {
                            viewModel.updateMood(moodToEdit!!.copy(name = editName))
                        }
                        moodToEdit = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)
                ) { Text("Save", color = Color.White) }
            }
        }
    }

    if (selectedMood != null) {
        var moodSongs by remember { mutableStateOf(emptyList<SongEntity>()) }
        LaunchedEffect(selectedMood, viewModel.allSongs) { moodSongs = viewModel.getSongsForMoodSync(selectedMood!!.id) }
        Dialog(onDismissRequest = { selectedMood = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .fillMaxHeight(0.75f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(surfaceColor)
                    .border(1.dp, if (theme.isGradient) Color.White.copy(0.35f) else Color(0xFFEEEEEE), RoundedCornerShape(26.dp))
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(selectedMood!!.name, color = dialogTextColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { selectedMood = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = dialogTextColor)
                        }
                    }
                    if (moodSongs.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                "No songs in this mood yet.\nLong-press any song in Library to add it here!",
                                color = if (theme.isGradient) Color.White.copy(alpha = 0.7f) else TextGrey,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(32.dp)
                            )
                        }
                    } else {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            SongList(viewModel, moodSongs, surfaceColor, textColor)
                        }
                    }
                }
            }
        }
    }
    
    // Always render grid
    LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // First item: "+ Mood" with dashed border
            item {
                val addMoodBorderColor = if (theme.isGradient) Color.White.copy(alpha = 0.6f) else viewModel.primaryColor
                val addMoodTextColor = if (theme.isGradient) Color.White else viewModel.primaryColor
                val addMoodBg = if (theme.isGradient) theme.cardColor else (if (viewModel.isDarkMode) SurfaceDarker else Color.White)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(addMoodBg)
                        .dashedBorder(
                            width = 2.dp,
                            color = addMoodBorderColor,
                            cornerRadius = 22.dp
                        )
                        .clickable { showAddMood = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+ Mood",
                        color = addMoodTextColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
            }

            // Other items: Mood cards
            items(viewModel.moods, key = { it.id }) { mood ->
                val moodCardBg = if (theme.isGradient) theme.cardColor else (if (viewModel.isDarkMode) SurfaceDarker else Color.White)
                val moodBorderColor = if (theme.isGradient) theme.cardBorderColor else viewModel.primaryColor
                val moodTextColor = if (theme.isGradient) Color.White else viewModel.primaryColor

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(moodCardBg)
                        .border(
                            width = 1.5.dp,
                            color = moodBorderColor,
                            shape = RoundedCornerShape(22.dp)
                        )
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { selectedMood = mood },
                                onLongPress = { menuExpandedMoodId = mood.id }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mood.name,
                        color = moodTextColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    DropdownMenu(
                        expanded = menuExpandedMoodId == mood.id,
                        onDismissRequest = { menuExpandedMoodId = null },
                        modifier = Modifier
                            .background(if (viewModel.isDarkMode) SurfaceDarker else Color.White)
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        DropdownMenuItem(
                            text = { Text("Rename", color = if (viewModel.isDarkMode) TextLight else TextDark, fontWeight = FontWeight.Medium) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Edit, contentDescription = null, tint = if (viewModel.isDarkMode) TextLight else TextDark, modifier = Modifier.size(20.dp))
                            },
                            onClick = {
                                menuExpandedMoodId = null
                                moodToEdit = mood
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = viewModel.primaryColor, fontWeight = FontWeight.Medium) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Delete, contentDescription = null, tint = viewModel.primaryColor, modifier = Modifier.size(20.dp))
                            },
                            onClick = {
                                menuExpandedMoodId = null
                                viewModel.deleteMood(mood)
                            }
                        )
                    }
                }
            }
        }
}

@Composable
fun ConvertView(
    viewModel: MusicViewModel,
    theme: NexoTheme,
    surfaceColor: Color,
    textColor: Color,
    addVideoLauncher: androidx.activity.result.ActivityResultLauncher<String>
) {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(modifier = Modifier.height(40.dp))
        Button(
            onClick = { addVideoLauncher.launch("video/*") },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (theme.isGradient) theme.searchBarColor.copy(alpha = 0.9f) else viewModel.primaryColor
            ),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 16.dp),
            border = if (theme.isGradient) BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)) else null
        ) {
            Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Add Video (Convert to Audio)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            "Videos added will instantly play as audio tracks in your library.",
            color = if (theme.isGradient) Color.White.copy(alpha = 0.8f) else TextGrey,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
    }
}

@Composable
fun SongList(viewModel: MusicViewModel, songs: List<SongEntity>, surfaceColor: Color, textColor: Color) {
    val theme = getAppTheme(viewModel.currentThemeId)
    var longPressedSong by remember { mutableStateOf<SongEntity?>(null) }
    val currentSong by AudioController.currentSong.collectAsState()
    val isPlaying by AudioController.isPlaying.collectAsState()

    if (longPressedSong != null) {
        var showRename by remember { mutableStateOf(false) }
        var showMoodSelect by remember { mutableStateOf(false) }
        val dialogTextColor = if (theme.isGradient) Color.White else (if (viewModel.isDarkMode) TextLight else TextDark)

        NexoDialog(viewModel, onDismiss = { longPressedSong = null }) {
            if (showRename) {
                var newName by remember { mutableStateOf(longPressedSong!!.title) }
                Text("Rename Song", color = dialogTextColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = viewModel.primaryColor,
                        unfocusedBorderColor = if (theme.isGradient) Color.White.copy(alpha = 0.5f) else Color(0xFFCCCCCC),
                        focusedTextColor = dialogTextColor,
                        unfocusedTextColor = dialogTextColor
                    )
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { longPressedSong = null }) {
                        Text("Cancel", color = if (theme.isGradient) Color.White else TextGrey)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            viewModel.updateSong(longPressedSong!!.copy(title = newName))
                            longPressedSong = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)
                    ) { Text("Save", color = Color.White) }
                }
            } else if (showMoodSelect) {
                Text("Add to Mood", color = dialogTextColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                    itemsIndexed(viewModel.moods) { _, mood ->
                        Text(
                            text = mood.name,
                            color = dialogTextColor,
                            fontSize = 16.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.addSongToMood(longPressedSong!!.id, mood.id)
                                    longPressedSong = null
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp)
                        )
                    }
                }
            } else {
                Text(
                    longPressedSong!!.title,
                    color = if (theme.isGradient) Color.White else viewModel.primaryColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(16.dp))

                val options = listOf(
                    if (longPressedSong!!.isPinned) "Unpin" else "Pin",
                    "Rename",
                    "Add to Mood",
                    if (longPressedSong!!.isFavorite) "Remove Favourite" else "Add to Favourite",
                    "Delete"
                )
                options.forEach { opt ->
                    Text(
                        text = opt,
                        color = dialogTextColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when (opt) {
                                    "Pin", "Unpin" -> {
                                        viewModel.updateSong(longPressedSong!!.copy(isPinned = !longPressedSong!!.isPinned))
                                        longPressedSong = null
                                    }
                                    "Rename" -> showRename = true
                                    "Add to Mood" -> showMoodSelect = true
                                    "Add to Favourite", "Remove Favourite" -> {
                                        viewModel.updateSong(longPressedSong!!.copy(isFavorite = !longPressedSong!!.isFavorite))
                                        longPressedSong = null
                                    }
                                    "Delete" -> {
                                        viewModel.deleteSong(longPressedSong!!)
                                        longPressedSong = null
                                    }
                                }
                            }
                            .padding(vertical = 12.dp)
                    )
                }
            }
        }
    }

    if (songs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "Nothing here yet",
                color = if (theme.isGradient) Color.White.copy(alpha = 0.7f) else TextGrey,
                fontSize = 17.sp
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
        ) {
            itemsIndexed(songs, key = { _, s -> s.id }) { index, song ->
                val isSelected = currentSong?.id == song.id
                var albumArt by remember(song.uriString) { mutableStateOf<ImageBitmap?>(null) }
                val context = LocalContext.current
                LaunchedEffect(song.uriString) { albumArt = ArtCache.get(context, song.uriString) }

                // Card styling
                val cardShape = RoundedCornerShape(20.dp)
                val cardModifier = if (theme.isGradient) {
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .then(
                            if (theme.cardBrush != null) Modifier.background(theme.cardBrush, cardShape)
                            else Modifier.background(theme.cardColor, cardShape)
                        )
                        .border(1.2.dp, theme.cardBorderColor, cardShape)
                } else {
                    // Default Red & White: SOLID clean card, NO glassmorphism
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .background(
                            if (isSelected) RedPrimary.copy(alpha = 0.08f)
                            else (if (viewModel.isDarkMode) SurfaceDarker else Color.White),
                            RoundedCornerShape(16.dp)
                        )
                        .border(
                            1.dp,
                            if (isSelected) RedPrimary.copy(alpha = 0.5f)
                            else (if (viewModel.isDarkMode) Color(0xFF2E2E2E) else Color(0xFFEEEEEE)),
                            RoundedCornerShape(16.dp)
                        )
                }

                val isThisPlaying = isSelected && isPlaying

                Row(
                    modifier = cardModifier
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessLow
                            )
                        )
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onLongPress = { longPressedSong = song },
                                onTap = { AudioController.playSong(song, songs) }
                            )
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left circular index badge / logo with 50% transparent live waves when playing
                    Box(
                        modifier = Modifier.size(38.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (albumArt != null) {
                            Image(
                                bitmap = albumArt!!,
                                contentDescription = null,
                                modifier = Modifier.size(38.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            val badgeBg = if (theme.isGradient) Color.White else viewModel.primaryColor.copy(alpha = 0.12f)
                            val badgeText = if (theme.isGradient) Color(0xFF1E1E1E) else viewModel.primaryColor
                            val displayNum = if (song.id in 1..999) "${song.id}" else "${index + 1}"

                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(badgeBg, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (song.isPinned) {
                                    Icon(Icons.Default.PushPin, contentDescription = null, tint = badgeText, modifier = Modifier.size(16.dp))
                                } else {
                                    Text(
                                        text = displayNum,
                                        color = badgeText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        // User request 5: 50% transparent overlay with animated waves over playing song logo
                        if (isThisPlaying) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.50f)),
                                contentAlignment = Alignment.Center
                            ) {
                                PlayingAudioWaves(color = Color.White)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Text(
                        text = song.title,
                        color = if (theme.isGradient) Color.White else (if (isSelected) viewModel.primaryColor else textColor),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (song.isFavorite) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            Icons.Filled.Favorite,
                            contentDescription = "Favorite",
                            tint = if (theme.isGradient) Color.White else viewModel.primaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FullScreenPlayer(
    viewModel: MusicViewModel,
    theme: NexoTheme,
    onClose: () -> Unit,
    rotatingAngle: Float = 0f
) {
    BackHandler { onClose() }

    val isPlaying by AudioController.isPlaying.collectAsState()
    val currentSong by AudioController.currentSong.collectAsState()
    val currentPosition by AudioController.currentPosition.collectAsState()
    val duration by AudioController.duration.collectAsState()
    val repeatMode by AudioController.repeatMode.collectAsState()
    val volume by AudioController.volume.collectAsState()
    val playbackSpeed by AudioController.playbackSpeed.collectAsState()
    val playbackPitch by AudioController.playbackPitch.collectAsState()

    var showVolumeSettings by remember { mutableStateOf(false) }
    var showTrimSettings by remember { mutableStateOf(false) }
    var showSpeedSettings by remember { mutableStateOf(false) }
    val dialogTextColor = if (theme.isGradient) Color.White else (if (viewModel.isDarkMode) TextLight else TextDark)

    var discSpringEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { discSpringEntered = true }
    val discSpringScale by animateFloatAsState(
        targetValue = if (discSpringEntered) 1f else 0.5f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "disc_spring_scale"
    )

    var albumArt by remember(currentSong?.uriString) { mutableStateOf<ImageBitmap?>(null) }
    val context = LocalContext.current
    LaunchedEffect(currentSong?.uriString) {
        currentSong?.uriString?.let { albumArt = ArtCache.get(context, it) }
    }

    if (showVolumeSettings) {
        NexoDialog(viewModel, onDismiss = { showVolumeSettings = false }) {
            Text("Volume Step Setting", color = dialogTextColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Slider(
                value = viewModel.volumeStep,
                onValueChange = { viewModel.volumeStep = it; viewModel.savePrefs() },
                valueRange = 0.01f..0.2f,
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White)
            )
            Text("Step: ${(viewModel.volumeStep * 100).toInt()}%", color = dialogTextColor)
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { showVolumeSettings = false }, colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)) {
                Text("Done", color = Color.White)
            }
        }
    }

    if (showTrimSettings && currentSong != null) {
        var trimStart by remember { mutableFloatStateOf(currentSong!!.trimStart.toFloat()) }
        var trimEnd by remember { mutableFloatStateOf(if (currentSong!!.trimEnd > 0) currentSong!!.trimEnd.toFloat() else max(1f, duration.toFloat())) }

        NexoDialog(viewModel, onDismiss = { showTrimSettings = false }) {
            Text("Trim Song (Select Part to Keep)", color = dialogTextColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(16.dp))
            RangeSlider(
                value = trimStart..trimEnd,
                onValueChange = { range ->
                    trimStart = range.start
                    trimEnd = range.endInclusive
                },
                valueRange = 0f..max(1f, duration.toFloat()),
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White)
            )
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(formatTime(trimStart.toInt()), color = dialogTextColor)
                Text(formatTime(trimEnd.toInt()), color = dialogTextColor)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    viewModel.saveTrim(currentSong!!, trimStart.toInt(), trimEnd.toInt())
                    showTrimSettings = false
                },
                colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)
            ) { Text("Save Trim", color = Color.White) }
        }
    }

    if (showSpeedSettings) {
        NexoDialog(viewModel, onDismiss = { showSpeedSettings = false }) {
            Text("Playback Speed", color = dialogTextColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Slider(
                value = playbackSpeed,
                onValueChange = { AudioController.setSpeed(it); viewModel.savePrefs() },
                valueRange = 0.5f..2.0f,
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White)
            )
            Text("Speed: ${String.format("%.1fx", playbackSpeed)}", color = dialogTextColor)
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { showSpeedSettings = false }, colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)) {
                Text("Done", color = Color.White)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (theme.isGradient && theme.backgroundBrush != null) Modifier.background(theme.backgroundBrush)
                else Modifier.background(if (viewModel.isDarkMode) Color(0xFF101010) else RedPrimary)
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Top Header: Back Arrow, Title, Favorite Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "NOW PLAYING",
                        color = Color.White.copy(alpha = 0.70f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Text(
                        if (isPlaying) "Playing" else "Paused",
                        color = Color.White.copy(alpha = 0.50f),
                        fontSize = 11.sp
                    )
                }

                IconButton(
                    onClick = {
                        currentSong?.let {
                            viewModel.updateSong(it.copy(isFavorite = !it.isFavorite))
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (currentSong?.isFavorite == true) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (currentSong?.isFavorite == true) Color(0xFFFF4D4D) else Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // 2. Large Rotating Vinyl Record Art (smooth rotation, pauses at exact angle)
            var speedPitchOffset by remember { mutableFloatStateOf(0f) }

            Box(
                modifier = Modifier
                    .size(240.dp)
                    .scale(discSpringScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.20f), Color.Black.copy(alpha = 0.50f))
                        )
                    )
                    .border(2.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                    .rotate(rotatingAngle)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { AudioController.togglePlayPause() }
                        )
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = { speedPitchOffset = 0f }
                        ) { change, dragAmount ->
                            change.consume()
                            speedPitchOffset += dragAmount
                            if (Math.abs(speedPitchOffset) > 40f) { // Threshold for change
                                val increment = if (speedPitchOffset > 0) 0.05f else -0.05f
                                val newSpeed = (AudioController.playbackSpeed.value + increment).coerceIn(0.5f, 2.0f)
                                val newPitch = (AudioController.playbackPitch.value + increment).coerceIn(0.5f, 2.0f)
                                AudioController.setSpeedAndPitch(newSpeed, newPitch)
                                viewModel.savePrefs() // Optional: save if needed
                                speedPitchOffset = 0f
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // Vinyl Grooves
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(color = Color(0xFF141414))
                    drawCircle(color = Color(0xFF262626), radius = size.minDimension * 0.46f, style = Stroke(1.5f))
                    drawCircle(color = Color(0xFF333333), radius = size.minDimension * 0.40f, style = Stroke(1.5f))
                    drawCircle(color = Color(0xFF262626), radius = size.minDimension * 0.34f, style = Stroke(1.5f))
                    drawCircle(color = Color(0xFF363636), radius = size.minDimension * 0.28f, style = Stroke(1.5f))
                }

                // Center Artwork or App Label
                if (albumArt != null) {
                    Image(
                        bitmap = albumArt!!,
                        contentDescription = "Artwork",
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .background(viewModel.primaryColor)
                            .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                // Center Spindle
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE5E7EB))
                        .border(1.5.dp, Color.Black.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1F2937))
                    )
                }
            }

            // 3. Track Title & Nexo Details
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                Text(
                    text = currentSong?.title ?: "No Song Selected",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Nexo Audio Player",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                if (playbackSpeed != 1.0f || playbackPitch != 1.0f) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .clickable {
                                AudioController.setSpeedAndPitch(1.0f, 1.0f)
                                viewModel.savePrefs()
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (playbackSpeed < 1.0f) "◀ Mota & Slow (${String.format("%.2fx", playbackSpeed)})"
                                   else "▶ Fast Voice (${String.format("%.2fx", playbackSpeed)})",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Reset",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 4. Progress Seek Bar & Timers
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = currentPosition.toFloat(),
                    onValueChange = { AudioController.seekTo(it.toInt()) },
                    valueRange = 0f..max(1f, duration.toFloat()),
                    modifier = Modifier.fillMaxWidth(),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        formatTime(currentPosition),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        formatTime(duration),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // 5. Main Playback Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = { AudioController.toggleRepeat(); viewModel.savePrefs() }) {
                    Icon(
                        imageVector = when (repeatMode) {
                            RepeatMode.ALL -> Icons.Default.Repeat
                            RepeatMode.ONE -> Icons.Default.RepeatOne
                            RepeatMode.SHUFFLE -> Icons.Default.Shuffle
                        },
                        contentDescription = "Repeat",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }

                IconButton(onClick = { AudioController.playPrevious() }) {
                    Icon(
                        Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                // Large Glassmorphic Play/Pause Button
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.22f))
                            )
                        )
                        .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                        .clickable { AudioController.togglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                IconButton(onClick = { AudioController.playNext() }) {
                    Icon(
                        Icons.Default.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                IconButton(onClick = { showSpeedSettings = true }) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                            .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${String.format("%.1fx", playbackSpeed)}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 6. Bottom Volume Adjust Card (User explicit request: "aur full screen mein bhi Volume adjust show karna chahiye niche...")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.18f))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.ContentCut,
                        contentDescription = "Trim",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp).clickable { showTrimSettings = true }
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(
                        Icons.Default.Remove,
                        contentDescription = "Volume Down",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp).clickable {
                            AudioController.updateVolume(max(0f, volume - viewModel.volumeStep))
                            viewModel.savePrefs()
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Slider(
                        value = volume,
                        onValueChange = { AudioController.updateVolume(it); viewModel.savePrefs() },
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Volume Up",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp).clickable {
                            AudioController.updateVolume(min(1f, volume + viewModel.volumeStep))
                            viewModel.savePrefs()
                        }
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        "${(volume * 100).toInt()}%",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.width(36.dp),
                        textAlign = TextAlign.End
                    )
                }
            }
        }
    }
}

@Composable
fun BottomPlayer(
    viewModel: MusicViewModel,
    theme: NexoTheme,
    surfaceColor: Color,
    textColor: Color,
    rotatingAngle: Float = 0f
) {
    val isPlaying by AudioController.isPlaying.collectAsState()
    val currentSong by AudioController.currentSong.collectAsState()
    val currentPosition by AudioController.currentPosition.collectAsState()
    val duration by AudioController.duration.collectAsState()
    val repeatMode by AudioController.repeatMode.collectAsState()
    val volume by AudioController.volume.collectAsState()
    val playbackSpeed by AudioController.playbackSpeed.collectAsState()

    var showVolumeSettings by remember { mutableStateOf(false) }
    var showSpeedSettings by remember { mutableStateOf(false) }
    val dialogTextColor = if (theme.isGradient) Color.White else (if (viewModel.isDarkMode) TextLight else TextDark)

    var albumArt by remember(currentSong?.uriString) { mutableStateOf<ImageBitmap?>(null) }
    val context = LocalContext.current
    LaunchedEffect(currentSong?.uriString) {
        currentSong?.uriString?.let { albumArt = ArtCache.get(context, it) }
    }

    if (showVolumeSettings) {
        NexoDialog(viewModel, onDismiss = { showVolumeSettings = false }) {
            Text("Volume Step Setting", color = dialogTextColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Slider(
                value = viewModel.volumeStep,
                onValueChange = { viewModel.volumeStep = it; viewModel.savePrefs() },
                valueRange = 0.01f..0.2f,
                colors = SliderDefaults.colors(
                    thumbColor = if (theme.isGradient) Color.White else viewModel.primaryColor,
                    activeTrackColor = if (theme.isGradient) Color.White else viewModel.primaryColor
                )
            )
            Text("Step: ${(viewModel.volumeStep * 100).toInt()}%", color = dialogTextColor)
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { showVolumeSettings = false }, colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)) {
                Text("Done", color = Color.White)
            }
        }
    }

    if (showSpeedSettings) {
        NexoDialog(viewModel, onDismiss = { showSpeedSettings = false }) {
            Text("Playback Speed", color = dialogTextColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Slider(
                value = playbackSpeed,
                onValueChange = { AudioController.setSpeed(it); viewModel.savePrefs() },
                valueRange = 0.5f..2.0f,
                colors = SliderDefaults.colors(
                    thumbColor = if (theme.isGradient) Color.White else viewModel.primaryColor,
                    activeTrackColor = if (theme.isGradient) Color.White else viewModel.primaryColor
                )
            )
            Text("Speed: ${String.format("%.1fx", playbackSpeed)}", color = dialogTextColor)
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { showSpeedSettings = false }, colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)) {
                Text("Done", color = Color.White)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 6.dp)
    ) {
        // User request:
        // "Circle Baar hai use vahi rehne do aur Jahan per main remove likha hun use tum remove kardo
        // matlab jab music play ho to sirf uska Icon dikhna chahiye matlab Circle Baar sirf dikhna chahiye
        // uska text nahi dikhna chahiye Aur vo Circle ghoomte rahega jab tak music play hai jaise hi music
        // pause Kiya jaye turant Circle ko usi round mein ruk Jana cahiye Aur Circle per Tab karte hu Full screen
        // mein vo Song open ho jana chaiye"
        if (currentSong != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // CIRCLE BAAR: Rotating disc / icon, text is completely removed, taps open Full Screen Player
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            if (theme.isGradient) {
                                Brush.radialGradient(
                                    listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.15f))
                                )
                            } else {
                                Brush.radialGradient(
                                    listOf(viewModel.primaryColor.copy(alpha = 0.15f), Color.White)
                                )
                            }
                        )
                        .border(
                            1.5.dp,
                            if (theme.isGradient) Color.White.copy(alpha = 0.75f) else viewModel.primaryColor.copy(alpha = 0.7f),
                            CircleShape
                        )
                        .rotate(rotatingAngle)
                        .clickable { viewModel.showFullScreenPlayer = true },
                    contentAlignment = Alignment.Center
                ) {
                    if (albumArt != null) {
                        Image(
                            bitmap = albumArt!!,
                            contentDescription = "Circle Baar",
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        // Vinyl record icon
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(color = Color(0xFF161616))
                            drawCircle(color = Color(0xFF2A2A2A), radius = size.minDimension * 0.42f, style = Stroke(1.2f))
                            drawCircle(color = Color(0xFF383838), radius = size.minDimension * 0.30f, style = Stroke(1.2f))
                            drawCircle(color = viewModel.primaryColor, radius = size.minDimension * 0.20f)
                            drawCircle(color = Color.White, radius = size.minDimension * 0.08f)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // FLOW BAAR: "Sabse pehle flow baar ko halka sa niche karo"
        val playerBrush = theme.playerBrush
        val playerBg = if (theme.isGradient) theme.playerBackground else (if (viewModel.isDarkMode) SurfaceDarker else Color.White)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            color = if (playerBrush != null) Color.Transparent else playerBg,
            shadowElevation = if (theme.isGradient) 0.dp else 8.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (playerBrush != null) Modifier.background(playerBrush)
                        else Modifier.background(playerBg)
                    )
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Progress Slider & Timers
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            formatTime(currentPosition),
                            color = if (theme.isGradient) Color.White.copy(alpha = 0.85f) else textColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Slider(
                            value = currentPosition.toFloat(),
                            onValueChange = { AudioController.seekTo(it.toInt()) },
                            valueRange = 0f..max(1f, duration.toFloat()),
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = if (theme.isGradient) Color.White else viewModel.primaryColor,
                                activeTrackColor = if (theme.isGradient) Color.White else viewModel.primaryColor,
                                inactiveTrackColor = if (theme.isGradient) Color.White.copy(alpha = 0.35f) else Color(0xFFE0E0E0)
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            formatTime(duration),
                            color = if (theme.isGradient) Color.White.copy(alpha = 0.85f) else textColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Playback Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = { AudioController.toggleRepeat(); viewModel.savePrefs() },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, if (theme.isGradient) Color.White.copy(alpha = 0.6f) else TextGrey),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text(
                                repeatMode.name,
                                color = if (theme.isGradient) Color.White else TextGrey,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        IconButton(onClick = { AudioController.playPrevious() }) {
                            Icon(
                                Icons.Default.SkipPrevious,
                                contentDescription = "Previous",
                                tint = if (theme.isGradient) Color.White else textColor,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(
                                    if (theme.isGradient) {
                                        Brush.radialGradient(
                                            listOf(Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0.20f))
                                        )
                                    } else {
                                        Brush.radialGradient(
                                            listOf(viewModel.primaryColor, viewModel.primaryColor)
                                        )
                                    }
                                )
                                .border(1.5.dp, if (theme.isGradient) Color.White.copy(alpha = 0.75f) else Color.Transparent, CircleShape)
                                .clickable { AudioController.togglePlayPause() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        IconButton(onClick = { AudioController.playNext() }) {
                            Icon(
                                Icons.Default.SkipNext,
                                contentDescription = "Next",
                                tint = if (theme.isGradient) Color.White else textColor,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        IconButton(onClick = { showSpeedSettings = true }) {
                            Icon(
                                Icons.Default.Apps,
                                contentDescription = "Speed",
                                tint = if (theme.isGradient) Color.White else textColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Volume Controls
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = if (theme.isGradient) Color.White.copy(alpha = 0.65f) else Color(0xFFA0B2C6),
                            modifier = Modifier.size(18.dp).clickable { showVolumeSettings = true }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = "Volume Down",
                            tint = if (theme.isGradient) Color.White else viewModel.primaryColor,
                            modifier = Modifier.size(18.dp).clickable {
                                AudioController.updateVolume(max(0f, volume - viewModel.volumeStep))
                                viewModel.savePrefs()
                            }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Slider(
                            value = volume,
                            onValueChange = { AudioController.updateVolume(it); viewModel.savePrefs() },
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = if (theme.isGradient) Color.White else viewModel.primaryColor,
                                activeTrackColor = if (theme.isGradient) Color.White else viewModel.primaryColor,
                                inactiveTrackColor = if (theme.isGradient) Color.White.copy(alpha = 0.35f) else Color(0xFFE0E0E0)
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Volume Up",
                            tint = if (theme.isGradient) Color.White else viewModel.primaryColor,
                            modifier = Modifier.size(18.dp).clickable {
                                AudioController.updateVolume(min(1f, volume + viewModel.volumeStep))
                                viewModel.savePrefs()
                            }
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "${(volume * 100).toInt()}%",
                            color = if (theme.isGradient) Color.White else viewModel.primaryColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.width(34.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EqualizerView(
    viewModel: MusicViewModel,
    theme: NexoTheme,
    surfaceColor: Color,
    textColor: Color,
    onClose: (() -> Unit)? = null
) {
    val bands = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
    val defaultLevels = listOf(0.2f, 0.5f, 0.4f, 0.7f, 0.6f)
    var levels by remember { mutableStateOf(defaultLevels) }
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Equalizer",
                color = if (theme.isGradient) Color.White else textColor,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            if (onClose != null) {
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close",
                        tint = if (theme.isGradient) Color.White else textColor
                    )
                }
            }
        }
        Text(
            "Adjust frequencies for the perfect sound",
            color = if (theme.isGradient) Color.White.copy(alpha = 0.7f) else TextGrey,
            fontSize = 13.sp,
            modifier = Modifier.align(Alignment.Start)
        )
        
        Spacer(modifier = Modifier.height(48.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth().height(250.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            bands.forEachIndexed { index, bandName ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "${(levels[index] * 100).toInt()}%",
                        color = if (theme.isGradient) Color.White.copy(alpha = 0.9f) else textColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .width(40.dp)
                    ) {
                        Slider(
                            value = levels[index],
                            onValueChange = { newValue ->
                                val newLevels = levels.toMutableList()
                                newLevels[index] = newValue
                                levels = newLevels
                            },
                            modifier = Modifier
                                .graphicsLayer {
                                    rotationZ = -90f
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                                }
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(
                                        androidx.compose.ui.unit.Constraints(
                                            minWidth = constraints.minHeight,
                                            maxWidth = constraints.maxHeight,
                                            minHeight = constraints.minWidth,
                                            maxHeight = constraints.maxWidth,
                                        )
                                    )
                                    layout(placeable.height, placeable.width) {
                                        placeable.place(-placeable.width, 0)
                                    }
                                },
                            colors = SliderDefaults.colors(
                                thumbColor = if (theme.isGradient) Color.White else viewModel.primaryColor,
                                activeTrackColor = if (theme.isGradient) Color.White.copy(alpha = 0.8f) else viewModel.primaryColor.copy(alpha = 0.8f),
                                inactiveTrackColor = if (theme.isGradient) Color.White.copy(alpha = 0.3f) else TextGrey.copy(alpha = 0.3f)
                            )
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        bandName,
                        color = if (theme.isGradient) Color.White.copy(alpha = 0.7f) else TextGrey,
                        fontSize = 12.sp
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(48.dp))
        
        Button(
            onClick = { levels = defaultLevels },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (theme.isGradient) Color.White.copy(alpha = 0.2f) else surfaceColor,
                contentColor = if (theme.isGradient) Color.White else textColor
            ),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .bounceClick()
                .border(
                    1.dp,
                    if (theme.isGradient) Color.White.copy(alpha = 0.4f) else TextGrey.copy(alpha = 0.2f),
                    RoundedCornerShape(20.dp)
                )
        ) {
            Text("Reset to Default", modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
    }
}
