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
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.PlaybackStateCompat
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
import androidx.compose.ui.platform.testTag
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import java.util.Collections
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import android.media.audiofx.Equalizer
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.Icons
import androidx.compose.ui.composed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt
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
    val isVideo: Boolean = false,
    val lyrics: String? = null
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

    @Query("SELECT * FROM songs WHERE title = :title LIMIT 1")
    suspend fun getSongByTitle(title: String): SongEntity?

    @Query("SELECT * FROM songs WHERE title LIKE '%Pal Pal%'")
    suspend fun getPalPalSongs(): List<SongEntity>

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

    @Query("DELETE FROM MoodSongCrossRef WHERE moodId = :moodId AND songId = :songId")
    suspend fun deleteMoodSongCrossRef(moodId: Long, songId: Long)

    @Query("SELECT songs.* FROM songs INNER JOIN MoodSongCrossRef ON songs.id = MoodSongCrossRef.songId WHERE MoodSongCrossRef.moodId = :moodId ORDER BY songs.isPinned DESC, songs.id DESC")
    fun getSongsForMood(moodId: Long): Flow<List<SongEntity>>
}

@Database(entities = [SongEntity::class, MoodEntity::class, MoodSongCrossRef::class], version = 2, exportSchema = false)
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
    val cardBorderColor: Color = Color.White.copy(alpha = 0.85f),
    val primaryColor: Color = RedPrimary,
    val textColor: Color = TextDark,
    val secondaryTextColor: Color = TextGrey,
    val searchBarColor: Color = Color.White.copy(alpha = 0.75f),
    val playerBackground: Color = Color.White.copy(alpha = 0.90f),
    val playerBrush: Brush? = null,
    val previewGradient: List<Color>
)

val FrostedGlassLightBrush = Brush.verticalGradient(
    listOf(
        Color(0xFFE4E7F2), // Soft pastel ambient glow (IMG_1189)
        Color(0xFFEDEAF4),
        Color(0xFFF4F1F7),
        Color(0xFFEAF0F8)
    )
)

val FrostedGlassDarkBrush = Brush.verticalGradient(
    listOf(
        Color(0xFF10121B),
        Color(0xFF161522),
        Color(0xFF11131E)
    )
)

// Rose Blossom Theme Brush (blush pink pastels)
val RoseBlossomLightBrush = Brush.verticalGradient(
    listOf(
        Color(0xFFFFF0F2), // Soft Rose petal blush
        Color(0xFFFFE3E7), // Romantic pastel pink
        Color(0xFFFFF5F6)
    )
)

val RoseBlossomDarkBrush = Brush.verticalGradient(
    listOf(
        Color(0xFF2B1015), // Deep velvety dark rose
        Color(0xFF1E0A0D),
        Color(0xFF1A080A)
    )
)

// Sunset Horizon Theme Brush
val SunsetHorizonLightBrush = Brush.verticalGradient(
    listOf(
        Color(0xFFFFF1EB), // Soft warm peach glow
        Color(0xFFFFE1DF), // Sunset pastel pink
        Color(0xFFECE5F0)  // Golden hour lavender
    )
)

val SunsetHorizonDarkBrush = Brush.verticalGradient(
    listOf(
        Color(0xFF231123), // Deep violet sky
        Color(0xFF1E0B11), // Dusky velvet rose
        Color(0xFF12050E)  // Abyssal deep night plum
    )
)

// Midnight Aurora Theme Brush
val MidnightAuroraLightBrush = Brush.verticalGradient(
    listOf(
        Color(0xFFE0F7FA), // Soft icy mint
        Color(0xFFE8F5E9), // Gentle boreal green
        Color(0xFFECEFF1)  // Arctic white grey
    )
)

val MidnightAuroraDarkBrush = Brush.verticalGradient(
    listOf(
        Color(0xFF071B1E), // Abyssal dark teal-black
        Color(0xFF041217), // Deep boreal sky
        Color(0xFF01060A)  // Dark polar cosmic night
    )
)

// Single Default Theme based on IMG_1188, IMG_1189, IMG_1190
val FrostedGlassTheme = NexoTheme(
    id = "frosted_glass",
    name = "Default",
    isGradient = false,
    backgroundBrush = FrostedGlassLightBrush,
    cardColor = Color.White.copy(alpha = 0.82f),
    cardBorderColor = Color.White.copy(alpha = 0.90f),
    primaryColor = Color(0xFF007AFF), // iOS Vibrant Blue
    textColor = Color(0xFF1C1C1E),
    secondaryTextColor = Color(0xFF8E8E93),
    searchBarColor = Color.White.copy(alpha = 0.75f),
    playerBackground = Color.White.copy(alpha = 0.92f),
    playerBrush = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.95f), Color(0xFFF2F2F7).copy(alpha = 0.95f))
    ),
    previewGradient = listOf(Color(0xFFE4E7F2), Color(0xFFF4F1F7))
)

val RoseBlossomTheme = NexoTheme(
    id = "rose_blossom",
    name = "Rose Blossom",
    isGradient = false,
    backgroundBrush = RoseBlossomLightBrush,
    cardColor = Color(0xFFFFF0F2).copy(alpha = 0.82f),
    cardBorderColor = Color(0xFFFF2D55).copy(alpha = 0.15f),
    primaryColor = Color(0xFFFF2D55), // Rose blossom pink
    textColor = Color(0xFF4A1521),
    secondaryTextColor = Color(0xFF8C5C64),
    searchBarColor = Color(0xFFFFECEF).copy(alpha = 0.75f),
    playerBackground = Color(0xFFFFF2F4).copy(alpha = 0.92f),
    playerBrush = Brush.verticalGradient(
        listOf(Color(0xFFFFF5F7).copy(alpha = 0.95f), Color(0xFFFFEBF0).copy(alpha = 0.95f))
    ),
    previewGradient = listOf(Color(0xFFFFF0F2), Color(0xFFFFE3E7))
)

val SunsetHorizonTheme = NexoTheme(
    id = "sunset_horizon",
    name = "Sunset Horizon",
    isGradient = false,
    backgroundBrush = SunsetHorizonLightBrush,
    cardColor = Color(0xFFFFF1EB).copy(alpha = 0.82f),
    cardBorderColor = Color(0xFFFF5E62).copy(alpha = 0.15f),
    primaryColor = Color(0xFFFF5E62), // Sunset coral orange
    textColor = Color(0xFF3B0B11),
    secondaryTextColor = Color(0xFF82545A),
    searchBarColor = Color(0xFFFFF5F1).copy(alpha = 0.75f),
    playerBackground = Color(0xFFFFF2EE).copy(alpha = 0.92f),
    playerBrush = Brush.verticalGradient(
        listOf(Color(0xFFFFF7F5).copy(alpha = 0.95f), Color(0xFFFFE6E3).copy(alpha = 0.95f))
    ),
    previewGradient = listOf(Color(0xFFFFF1EB), Color(0xFFFFE1DF))
)

val MidnightAuroraTheme = NexoTheme(
    id = "midnight_aurora",
    name = "Midnight Aurora",
    isGradient = false,
    backgroundBrush = MidnightAuroraLightBrush,
    cardColor = Color(0xFFE0F7FA).copy(alpha = 0.82f),
    cardBorderColor = Color(0xFF00B4D8).copy(alpha = 0.15f),
    primaryColor = Color(0xFF00B4D8), // Aurora teal blue
    textColor = Color(0xFF003049),
    secondaryTextColor = Color(0xFF4A7C59),
    searchBarColor = Color(0xFFE8FCFF).copy(alpha = 0.75f),
    playerBackground = Color(0xFFE6F9FC).copy(alpha = 0.92f),
    playerBrush = Brush.verticalGradient(
        listOf(Color(0xFFEDFCFD).copy(alpha = 0.95f), Color(0xFFDBF6F9).copy(alpha = 0.95f))
    ),
    previewGradient = listOf(Color(0xFFE0F7FA), Color(0xFFE8F5E9))
)

val IOSVisionTheme = NexoTheme(
    id = "ios_vision",
    name = "IOS VISSION",
    isGradient = false,
    backgroundBrush = Brush.verticalGradient(
        listOf(Color(0xFFF2F2F7), Color(0xFFE5E5EA), Color(0xFFD1D1D6))
    ),
    cardColor = Color.White.copy(alpha = 0.45f),
    cardBorderColor = Color.White.copy(alpha = 0.65f),
    primaryColor = Color(0xFF007AFF),
    textColor = Color.Black,
    secondaryTextColor = Color(0xFF3C3C43).copy(alpha = 0.6f),
    searchBarColor = Color.White.copy(alpha = 0.40f),
    playerBackground = Color.White.copy(alpha = 0.55f),
    playerBrush = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.45f))
    ),
    previewGradient = listOf(Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0.3f))
)

val AllAppThemes = listOf(FrostedGlassTheme, IOSVisionTheme, RoseBlossomTheme, SunsetHorizonTheme, MidnightAuroraTheme)

fun getAppTheme(id: String = "frosted_glass"): NexoTheme {
    return when (id) {
        "ios_vision" -> IOSVisionTheme
        "rose_blossom" -> RoseBlossomTheme
        "sunset_horizon" -> SunsetHorizonTheme
        "midnight_aurora" -> MidnightAuroraTheme
        else -> FrostedGlassTheme
    }
}

val ThemeColors = listOf(
    Color(0xFF007AFF),     // iOS Vibrant Blue
    Color(0xFFFF2D55),     // Rose Red / Pink
    Color(0xFFAF52DE),     // Royal Purple
    Color(0xFF34C759),     // Mint Green
    Color(0xFFFF9500),     // Sunset Orange
    Color(0xFF5856D6),     // Indigo Violet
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NexoSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors(),
    thumbColor: Color = Color.White
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors,
        thumb = {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .background(thumbColor, CircleShape)
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NexoRangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors(),
    thumbColor: Color = Color.White
) {
    RangeSlider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors,
        startThumb = {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .background(thumbColor, CircleShape)
            )
        },
        endThumb = {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .background(thumbColor, CircleShape)
            )
        }
    )
}

// --- Album Art Cache ---
object ArtCache {
    private val thumbCache = android.util.LruCache<String, ImageBitmap>(80)
    private val fullCache = android.util.LruCache<String, Bitmap>(8)
    private val noArtUris = Collections.synchronizedSet(HashSet<String>())

    suspend fun get(context: Context, uriString: String): ImageBitmap? {
        if (noArtUris.contains(uriString)) return null
        thumbCache.get(uriString)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val mmr = MediaMetadataRetriever()
                try {
                    mmr.setDataSource(context, Uri.parse(uriString))
                    val data = mmr.embeddedPicture
                    if (data != null && data.isNotEmpty()) {
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(data, 0, data.size, opts)
                        val targetSize = 128
                        var sampleSize = 1
                        if (opts.outHeight > targetSize || opts.outWidth > targetSize) {
                            val halfH = opts.outHeight / 2
                            val halfW = opts.outWidth / 2
                            while ((halfH / sampleSize) >= targetSize && (halfW / sampleSize) >= targetSize) {
                                sampleSize *= 2
                            }
                        }
                        val decodeOpts = BitmapFactory.Options().apply {
                            inSampleSize = sampleSize
                            inPreferredConfig = Bitmap.Config.RGB_565
                        }
                        val bmp = BitmapFactory.decodeByteArray(data, 0, data.size, decodeOpts)
                        if (bmp != null) {
                            val imgBmp = bmp.asImageBitmap()
                            thumbCache.put(uriString, imgBmp)
                            imgBmp
                        } else {
                            noArtUris.add(uriString)
                            null
                        }
                    } else {
                        noArtUris.add(uriString)
                        null
                    }
                } finally {
                    try { mmr.release() } catch (e: Exception) {}
                }
            } catch (e: Exception) {
                noArtUris.add(uriString)
                null
            }
        }
    }

    suspend fun getFullBitmap(context: Context, uriString: String?): Bitmap? {
        if (uriString.isNullOrEmpty() || noArtUris.contains(uriString)) return null
        fullCache.get(uriString)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val mmr = MediaMetadataRetriever()
                try {
                    mmr.setDataSource(context, Uri.parse(uriString))
                    val data = mmr.embeddedPicture
                    if (data != null && data.isNotEmpty()) {
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(data, 0, data.size, opts)
                        var sampleSize = 1
                        val targetSize = 512
                        if (opts.outHeight > targetSize || opts.outWidth > targetSize) {
                            val halfH = opts.outHeight / 2
                            val halfW = opts.outWidth / 2
                            while ((halfH / sampleSize) >= targetSize && (halfW / sampleSize) >= targetSize) {
                                sampleSize *= 2
                            }
                        }
                        val decodeOpts = BitmapFactory.Options().apply {
                            inSampleSize = sampleSize
                        }
                        val bmp = BitmapFactory.decodeByteArray(data, 0, data.size, decodeOpts)
                        if (bmp != null) {
                            fullCache.put(uriString, bmp)
                            bmp
                        } else null
                    } else null
                } finally {
                    try { mmr.release() } catch (e: Exception) {}
                }
            } catch (e: Exception) {
                null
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
    var activePlayer: MediaPlayer? = null
    var inactivePlayer: MediaPlayer? = null
    var equalizer: Equalizer? = null
    
    val isPlaying = MutableStateFlow(false)
    val currentSong = MutableStateFlow<SongEntity?>(null)
    val currentPosition = MutableStateFlow(0)
    val duration = MutableStateFlow(0)
    val repeatMode = MutableStateFlow(RepeatMode.ALL)
    val playbackSpeed = MutableStateFlow(1.0f)
    val playbackPitch = MutableStateFlow(1.0f)
    val volume = MutableStateFlow(1.0f)
    val crossfadeEnabled = MutableStateFlow(true)
    val crossfadeDuration = 3000 // 3 seconds
    
    var currentPlaylist = listOf<SongEntity>()
    var trimData = mutableMapOf<Long, Pair<Int, Int>>()
    
    var appContext: Context? = null
    private val scope = CoroutineScope(Dispatchers.Main)
    
    init {
        scope.launch {
            while (true) {
                if (isPlaying.value && activePlayer != null) {
                    try {
                        val pos = activePlayer!!.currentPosition
                        currentPosition.value = pos
                        val dur = activePlayer!!.duration
                        duration.value = dur

                        // Crossfade logic: Trigger 3s before end
                        if (crossfadeEnabled.value && dur > 0 && pos >= (dur - crossfadeDuration) && inactivePlayer == null) {
                            playNext(isCrossfade = true)
                        }

                        currentSong.value?.let { song ->
                            val trim = trimData[song.id]
                            if (trim != null) {
                                if (trim.second > 0 && pos >= trim.second) playNext()
                                else if (trim.first > 0 && pos < trim.first) activePlayer!!.seekTo(trim.first)
                            }
                        }
                    } catch (e: Exception) {}
                }
                delay(100)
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
            } catch (e: Exception) { e.printStackTrace() }
            initEqualizer()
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
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun initEqualizer() {
        try {
            equalizer = Equalizer(0, 0)
            equalizer?.enabled = true
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun getNextSong(): SongEntity? {
        if (currentPlaylist.isEmpty()) return null
        val currentIndex = currentPlaylist.indexOfFirst { it.id == currentSong.value?.id }
        return when (repeatMode.value) {
            RepeatMode.ONE -> currentSong.value
            RepeatMode.SHUFFLE -> currentPlaylist.random()
            RepeatMode.ALL -> if (currentIndex < currentPlaylist.size - 1 && currentIndex != -1) currentPlaylist[currentIndex + 1] else currentPlaylist.firstOrNull()
        }
    }

    private fun preparePlayerForSong(player: MediaPlayer, song: SongEntity): Boolean {
        return try {
            applyAudioAttributes(player)
            val isPalPal = song.title.trim().equals("Pal Pal", ignoreCase = true) ||
                song.uriString.startsWith("android.resource://") ||
                song.uriString.contains("raw/pal_pal") ||
                song.uriString.contains("pal_pal", ignoreCase = true)
            if (isPalPal && appContext != null) {
                // Strategy 1: Local File Cache Extraction (100% reliable)
                try {
                    val cacheFile = java.io.File(appContext!!.cacheDir, "pal_pal_offline.mp3")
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
                } catch (e: Exception) {
                    e.printStackTrace()
                }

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
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                // Strategy 3: android.resource:// URI
                try {
                    player.reset()
                    applyAudioAttributes(player)
                    val resUri = Uri.parse("android.resource://${appContext!!.packageName}/${R.raw.pal_pal}")
                    player.setDataSource(appContext!!, resUri)
                    player.prepare()
                    return true
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            player.reset()
            applyAudioAttributes(player)
            player.setDataSource(appContext!!, Uri.parse(song.uriString))
            player.prepare()
            true
        } catch (e: Exception) {
            e.printStackTrace()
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
        
        if (isCrossfade && activePlayer != null && activePlayer?.isPlaying == true) {
            val oldPlayer = activePlayer
            val newPlayer = MediaPlayer()
            val prepared = preparePlayerForSong(newPlayer, song)
            if (!prepared) {
                safeStopRelease(newPlayer)
                return
            }
            try {
                val trim = trimData[song.id]
                if (trim != null && trim.first > 0) newPlayer.seekTo(trim.first)
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    try {
                        newPlayer.playbackParams = newPlayer.playbackParams.setSpeed(playbackSpeed.value).setPitch(playbackPitch.value)
                    } catch (e: Exception) {}
                }

                newPlayer.setVolume(0f, 0f)
                newPlayer.start()
                inactivePlayer = newPlayer
                
                // Crossfade animation
                scope.launch {
                    val steps = 20
                    val delayMs = (crossfadeDuration / steps).toLong()
                    for (i in 1..steps) {
                        val vol = i.toFloat() / steps
                        try {
                            oldPlayer?.setVolume((1f - vol) * volume.value, (1f - vol) * volume.value)
                            newPlayer.setVolume(vol * volume.value, vol * volume.value)
                        } catch (e: Exception) {}
                        delay(delayMs)
                    }
                    safeStopRelease(oldPlayer)
                    activePlayer = newPlayer
                    inactivePlayer = null
                    currentSong.value = song
                    duration.value = activePlayer?.duration ?: 0
                    
                    activePlayer?.setOnCompletionListener {
                        if (!crossfadeEnabled.value) playNext()
                    }
                    activePlayer?.setOnErrorListener { _, _, _ -> 
                        playNext()
                        true
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                safeStopRelease(newPlayer)
            }
        } else {
            safeStopRelease(activePlayer)
            val newPlayer = MediaPlayer()
            val prepared = preparePlayerForSong(newPlayer, song)
            if (!prepared) {
                safeStopRelease(newPlayer)
                return
            }
            try {
                val trim = trimData[song.id]
                if (trim != null && trim.first > 0) newPlayer.seekTo(trim.first)
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    try {
                        newPlayer.playbackParams = newPlayer.playbackParams.setSpeed(playbackSpeed.value).setPitch(playbackPitch.value)
                    } catch (e: Exception) {}
                }

                newPlayer.setVolume(volume.value, volume.value)
                newPlayer.start()
                activePlayer = newPlayer
                isPlaying.value = true
                currentSong.value = song
                duration.value = newPlayer.duration
                
                newPlayer.setOnCompletionListener {
                    if (!crossfadeEnabled.value) playNext()
                }
                newPlayer.setOnErrorListener { _, _, _ ->
                    isPlaying.value = false
                    true
                }
            } catch (e: Exception) {
                e.printStackTrace()
                safeStopRelease(newPlayer)
            }
        }
        updateNotification()
    }

    fun togglePlayPause() {
        if (activePlayer == null && currentPlaylist.isNotEmpty()) {
            playSong(currentPlaylist.first())
            return
        }
        if (activePlayer?.isPlaying == true) activePlayer?.pause() else activePlayer?.start()
        isPlaying.value = activePlayer?.isPlaying == true
        updateNotification()
    }

    fun playNext(isCrossfade: Boolean = false) {
        if (currentPlaylist.isEmpty()) return
        val currentIndex = currentPlaylist.indexOfFirst { it.id == currentSong.value?.id }
        val nextSong = when (repeatMode.value) {
            RepeatMode.ONE -> currentSong.value
            RepeatMode.SHUFFLE -> currentPlaylist.random()
            RepeatMode.ALL -> if (currentIndex < currentPlaylist.size - 1 && currentIndex != -1) currentPlaylist[currentIndex + 1] else currentPlaylist.firstOrNull()
        }
        nextSong?.let { playSong(it, isCrossfade = isCrossfade) }
    }

    fun playPrevious() {
        if (currentPlaylist.isEmpty()) return
        val currentIndex = currentPlaylist.indexOfFirst { it.id == currentSong.value?.id }
        val prevSong = when (repeatMode.value) {
            RepeatMode.ONE -> currentSong.value
            RepeatMode.SHUFFLE -> currentPlaylist.random()
            RepeatMode.ALL -> if (currentIndex > 0) currentPlaylist[currentIndex - 1] else currentPlaylist.lastOrNull()
        }
        prevSong?.let { playSong(it, isCrossfade = crossfadeEnabled.value) }
    }

    fun seekTo(position: Int) {
        activePlayer?.seekTo(position)
        currentPosition.value = position
    }

    fun forward15s() {
        val player = activePlayer ?: return
        val target = (player.currentPosition + 15000).coerceAtMost(player.duration)
        seekTo(target)
        updateNotification()
    }

    fun rewind15s() {
        val player = activePlayer ?: return
        val target = (player.currentPosition - 15000).coerceAtLeast(0)
        seekTo(target)
        updateNotification()
    }

    fun updateVolume(vol: Float) {
        volume.value = vol
        activePlayer?.setVolume(vol, vol)
    }

    fun setSpeed(speed: Float) {
        playbackSpeed.value = speed
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            activePlayer?.let {
                try { if (it.isPlaying) it.playbackParams = it.playbackParams.setSpeed(speed).setPitch(playbackPitch.value) } catch (e: Exception) {}
            }
        }
    }
    
    fun setSpeedAndPitch(speed: Float, pitch: Float) {
        playbackSpeed.value = speed
        playbackPitch.value = pitch
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            activePlayer?.let {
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
        updateNotification()
    }

    var onToggleFavorite: (() -> Unit)? = null
    fun toggleCurrentFavorite() {
        val song = currentSong.value ?: return
        val updated = song.copy(isFavorite = !song.isFavorite)
        currentSong.value = updated
        onToggleFavorite?.invoke()
        updateNotification()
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
    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    override fun onCreate() {
        super.onCreate()
        mediaSession = MediaSessionCompat(this, "NexoMusicService").apply {
            isActive = true
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() { AudioController.togglePlayPause() }
                override fun onPause() { AudioController.togglePlayPause() }
                override fun onSkipToNext() { AudioController.playNext() }
                override fun onSkipToPrevious() { AudioController.playPrevious() }
                override fun onSeekTo(pos: Long) { AudioController.seekTo(pos.toInt()) }
                override fun onFastForward() { AudioController.forward15s() }
                override fun onRewind() { AudioController.rewind15s() }
                override fun onCustomAction(action: String?, extras: Bundle?) {
                    when (action) {
                        "SHUFFLE" -> AudioController.toggleRepeat()
                        "FAVORITE" -> AudioController.toggleCurrentFavorite()
                    }
                }
            })
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel("NEXO_MUSIC", "Nexo Music", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
            val notifManager = getSystemService(NotificationManager::class.java)
            notifManager?.cancel(1)
            mediaSession?.isActive = false
            stopSelf()
            return START_NOT_STICKY
        }
        showNotification()
        return START_STICKY
    }

    private fun showNotification() {
        val song = AudioController.currentSong.value ?: return

        serviceScope.launch {
            val finalBitmap = withContext(Dispatchers.IO) {
                ArtCache.getFullBitmap(this@MusicService, song.uriString)
                    ?: try {
                        BitmapFactory.decodeResource(resources, R.drawable.nexo_music_logo_1789546297425)
                    } catch (e: Exception) {
                        null
                    }
            }

            mediaSession?.isActive = true

            // Update MediaSession Metadata for modern notification system control bars (Android 11, 12, 13, 14, 15)
            val metadataBuilder = MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, song.title)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, "Nexo Audio")
                .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, "Nexo Music")
                .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, song.title)
                .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE, "Nexo Audio • Nexo Music")
                .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_DESCRIPTION, "Playing on Nexo Music")
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, AudioController.duration.value.toLong())

            if (finalBitmap != null) {
                metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, finalBitmap)
                metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ART, finalBitmap)
                metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON, finalBitmap)
            }
            mediaSession?.setMetadata(metadataBuilder.build())

            // Update active playback status so wavy seeker bar and scrubbing work smoothly
            val state = if (AudioController.isPlaying.value) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED
            val playbackState = PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or
                    PlaybackStateCompat.ACTION_PAUSE or
                    PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                    PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                    PlaybackStateCompat.ACTION_FAST_FORWARD or
                    PlaybackStateCompat.ACTION_REWIND or
                    PlaybackStateCompat.ACTION_SEEK_TO or
                    PlaybackStateCompat.ACTION_SET_SHUFFLE_MODE
                )
                .setState(state, AudioController.currentPosition.value.toLong(), 1.0f)
                .build()
            mediaSession?.setPlaybackState(playbackState)

            // Dynamic Pending Intent to open/tap notification to open app
            val clickIntent = Intent(this@MusicService, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val contentIntent = PendingIntent.getActivity(
                this@MusicService,
                99,
                clickIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            // Control Intent Receivers: Spotify 5-action layout: [Shuffle/Repeat] [Prev] [Play/Pause] [Next] [Close (X)]
            val shuffleIntent = PendingIntent.getBroadcast(this@MusicService, 10, Intent(this@MusicService, MusicActionReceiver::class.java).setAction("SHUFFLE"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val prevIntent = PendingIntent.getBroadcast(this@MusicService, 3, Intent(this@MusicService, MusicActionReceiver::class.java).setAction("PREV"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val playIntent = PendingIntent.getBroadcast(this@MusicService, 1, Intent(this@MusicService, MusicActionReceiver::class.java).setAction("PLAY_PAUSE"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val nextIntent = PendingIntent.getBroadcast(this@MusicService, 2, Intent(this@MusicService, MusicActionReceiver::class.java).setAction("NEXT"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val closeIntent = PendingIntent.getBroadcast(this@MusicService, 12, Intent(this@MusicService, MusicActionReceiver::class.java).setAction("STOP"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

            val repeatIcon = when (AudioController.repeatMode.value) {
                RepeatMode.ONE -> R.drawable.ic_notif_repeat_one
                RepeatMode.ALL -> R.drawable.ic_notif_repeat
                RepeatMode.SHUFFLE -> R.drawable.ic_notif_shuffle
            }
            val repeatTitle = when (AudioController.repeatMode.value) {
                RepeatMode.ONE -> "Repeat One"
                RepeatMode.ALL -> "Repeat All"
                RepeatMode.SHUFFLE -> "Shuffle"
            }
            val playPauseIcon = if (AudioController.isPlaying.value) R.drawable.ic_notif_pause else R.drawable.ic_notif_play
            val playPauseTitle = if (AudioController.isPlaying.value) "Pause" else "Play"

            val notif = NotificationCompat.Builder(this@MusicService, "NEXO_MUSIC")
                .setContentTitle(song.title)
                .setContentText("Nexo Audio • Nexo Music")
                .setSubText("Nexo Music")
                .setSmallIcon(R.drawable.ic_nexo_notif)
                .setLargeIcon(finalBitmap)
                .setContentIntent(contentIntent)
                // 5 Spotify-style actions (with Close "X" button and Dynamic Repeat Mode)
                .addAction(repeatIcon, repeatTitle, shuffleIntent)                 // 0
                .addAction(R.drawable.ic_notif_prev, "Previous", prevIntent)       // 1
                .addAction(playPauseIcon, playPauseTitle, playIntent)              // 2
                .addAction(R.drawable.ic_notif_next, "Next", nextIntent)           // 3
                .addAction(R.drawable.ic_notif_close, "Close", closeIntent)        // 4
                // Format card layout as system Media Style widget
                .setStyle(androidx.media.app.NotificationCompat.MediaStyle()
                    .setMediaSession(mediaSession?.sessionToken)
                    // Display standard control buttons (Prev, Play/Pause, Next) in compact view
                    .setShowActionsInCompactView(1, 2, 3)
                )
                .setOngoing(AudioController.isPlaying.value)
                .build()

            if (AudioController.isPlaying.value) {
                startForeground(1, notif)
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_DETACH)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(false)
                }
                val notifManager = getSystemService(NotificationManager::class.java)
                notifManager?.notify(1, notif)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
        mediaSession?.release()
    }
}

class MusicActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when(intent.action) {
            "PLAY_PAUSE" -> AudioController.togglePlayPause()
            "NEXT" -> AudioController.playNext()
            "PREV" -> AudioController.playPrevious()
            "FORWARD" -> AudioController.forward15s()
            "REWIND" -> AudioController.rewind15s()
            "SHUFFLE" -> AudioController.toggleRepeat()
            "FAVORITE" -> AudioController.toggleCurrentFavorite()
            "STOP" -> {
                if (!AudioController.isPlaying.value) {
                    val stopIntent = Intent(context, MusicService::class.java).apply { action = "STOP" }
                    context.startService(stopIntent)
                }
            }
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
    var selectedMoodDetail by mutableStateOf<MoodEntity?>(null)
    var showFullScreenPlayer by mutableStateOf(false)
    var isSyncing by mutableStateOf(false)
    var sleepTimerLeft by mutableStateOf(0)
    private var sleepTimerJob: Job? = null
    
    var currentThemeId by mutableStateOf("frosted_glass")
    var showThemeToast by mutableStateOf(false)
    var themeToastMessage by mutableStateOf("Theme Applied!")
    private var toastJob: Job? = null
    
    init {
        AudioController.initContext(application)
        
        // Load Prefs
        currentThemeId = prefs.getString("current_theme_id", "frosted_glass") ?: "frosted_glass"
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
            val title = " Pal Pal "
            val context = getApplication<Application>().applicationContext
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

            val existing = dao.getPalPalSongs()
            if (existing.isEmpty()) {
                dao.insertSong(SongEntity(
                    title = title,
                    uriString = resUri,
                    isPinned = true,
                    lyrics = palPalLyrics
                ))
            } else {
                val first = existing.first()
                dao.updateSong(first.copy(
                    title = title,
                    uriString = resUri,
                    isPinned = true,
                    lyrics = palPalLyrics
                ))
                if (existing.size > 1) {
                    for (i in 1 until existing.size) {
                        dao.deleteSong(existing[i])
                    }
                }
            }
        }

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
        triggerThemeToast("${theme.name} Theme Applied!")
    }

    fun resetTheme() {
        currentThemeId = "frosted_glass"
        isDarkMode = false
        primaryColor = Color(0xFF007AFF)
        savePrefs()
        triggerThemeToast("Default Theme Applied!")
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
                AudioController.activePlayer?.release()
                AudioController.activePlayer = null
                AudioController.isPlaying.value = false
                AudioController.currentSong.value = null
            }
        }
    }

    fun deleteSongFromDevice(context: Context, song: SongEntity) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val uri = Uri.parse(song.uriString)
                    if (uri.scheme == "content") {
                        context.contentResolver.delete(uri, null, null)
                    } else {
                        val file = java.io.File(uri.path ?: "")
                        if (file.exists()) {
                            file.delete()
                        }
                    }
                } catch (e: SecurityException) {
                    // Fail silently or handle SecurityException on Android 10+
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            deleteSong(song)
        }
    }
    
    fun addMood(name: String) { viewModelScope.launch { if (name.isNotBlank()) dao.insertMood(MoodEntity(name = name)) } }
    fun deleteMood(mood: MoodEntity) {
        viewModelScope.launch {
            if (selectedMoodDetail?.id == mood.id) {
                selectedMoodDetail = null
            }
            dao.deleteMood(mood)
        }
    }
    fun updateMood(mood: MoodEntity) {
        viewModelScope.launch {
            if (selectedMoodDetail?.id == mood.id) {
                selectedMoodDetail = mood
            }
            dao.updateMood(mood)
        }
    }
    fun addSongToMood(songId: Long, moodId: Long) { viewModelScope.launch { dao.insertMoodSongCrossRef(MoodSongCrossRef(moodId, songId)) } }
    fun removeSongFromMood(songId: Long, moodId: Long) { viewModelScope.launch { dao.deleteMoodSongCrossRef(moodId, songId) } }
    fun getSongsForMood(moodId: Long): Flow<List<SongEntity>> = dao.getSongsForMood(moodId)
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

    fun autoSyncIfNeeded(context: Context) {
        val hasSynced = prefs.getBoolean("has_done_first_sync", false)
        if (!hasSynced) {
            autoSync(context)
            prefs.edit().putBoolean("has_done_first_sync", true).apply()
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
        AudioController.initContext(applicationContext)
        enableEdgeToEdge()
        setContent { MyApplicationTheme { NexoMusicApp() } }
    }
}

// ==========================================================
// GLASSMORPHISM UI COMPONENTS (IMG_1188, IMG_1189, IMG_1190)
// ==========================================================

/**
 * Circular Frosted Glass Button (IMG_1189)
 * Circular button with translucent frosted glass fill and crisp border.
 */
@Composable
fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 40.dp,
    iconSize: androidx.compose.ui.unit.Dp = 22.dp,
    tint: Color = Color.White,
    glassColor: Color = Color.White.copy(alpha = 0.35f),
    borderColor: Color = Color.White.copy(alpha = 0.60f),
    shadowElevation: androidx.compose.ui.unit.Dp = 3.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = shadowElevation,
                shape = CircleShape,
                ambientColor = Color(0x25000000),
                spotColor = Color(0x35000000)
            )
            .clip(CircleShape)
            .background(glassColor)
            .border(1.2.dp, borderColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Pill Frosted Glass Button (IMG_1189)
 * Rounded pill button with frosted glass background, border and bold label.
 */
@Composable
fun GlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    textColor: Color = Color.White,
    glassColor: Color = Color.White.copy(alpha = 0.35f),
    borderColor: Color = Color.White.copy(alpha = 0.60f),
    shadowElevation: androidx.compose.ui.unit.Dp = 3.dp
) {
    Row(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = RoundedCornerShape(percent = 50),
                ambientColor = Color(0x25000000),
                spotColor = Color(0x35000000)
            )
            .clip(RoundedCornerShape(percent = 50))
            .background(glassColor)
            .border(1.2.dp, borderColor, RoundedCornerShape(percent = 50))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = textColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Glass Grouped Card Container (IMG_1190)
 * Frosted glass card with 18.dp corner radius and subtle hairline border.
 */
@Composable
fun GlassGroupCard(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    isRoseTheme: Boolean = false,
    themeId: String = if (isRoseTheme) "rose_blossom" else "frosted_glass",
    content: @Composable ColumnScope.() -> Unit
) {
    val actualThemeId = if (themeId != "frosted_glass") themeId else (if (isRoseTheme) "rose_blossom" else "frosted_glass")
    val cardBg = if (isDark) {
        when (actualThemeId) {
            "ios_vision" -> Color(0xFF1C1C1E).copy(alpha = 0.50f)
            "rose_blossom" -> Color(0xFF2E1A1E).copy(alpha = 0.85f)
            "sunset_horizon" -> Color(0xFF2C151B).copy(alpha = 0.85f)
            "midnight_aurora" -> Color(0xFF0C2428).copy(alpha = 0.85f)
            else -> Color(0xFF1C1E26).copy(alpha = 0.88f)
        }
    } else {
        when (actualThemeId) {
            "ios_vision" -> Color.White.copy(alpha = 0.45f)
            "rose_blossom" -> Color(0xFFFFF0F2).copy(alpha = 0.85f)
            "sunset_horizon" -> Color(0xFFFFF1EB).copy(alpha = 0.85f)
            "midnight_aurora" -> Color(0xFFE0F7FA).copy(alpha = 0.85f)
            else -> Color.White.copy(alpha = 0.90f)
        }
    }
    val cardBorder = if (isDark) {
        when (actualThemeId) {
            "ios_vision" -> Color.White.copy(alpha = 0.25f)
            "rose_blossom" -> Color(0xFFFF2D55).copy(alpha = 0.20f)
            "sunset_horizon" -> Color(0xFFFF5E62).copy(alpha = 0.20f)
            "midnight_aurora" -> Color(0xFF00B4D8).copy(alpha = 0.20f)
            else -> Color.White.copy(alpha = 0.12f)
        }
    } else {
        when (actualThemeId) {
            "ios_vision" -> Color.White.copy(alpha = 0.65f)
            "rose_blossom" -> Color(0xFFFF2D55).copy(alpha = 0.15f)
            "sunset_horizon" -> Color(0xFFFF5E62).copy(alpha = 0.15f)
            "midnight_aurora" -> Color(0xFF00B4D8).copy(alpha = 0.15f)
            else -> Color.White.copy(alpha = 0.95f)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = if (isDark) Color.Black else Color(0x18000000),
                spotColor = if (isDark) Color.Black else Color(0x25000000)
            )
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(18.dp))
            .padding(vertical = 4.dp),
        content = content
    )
}

/**
 * Glass Group Row Item (IMG_1190)
 * Squircle colorful badge + title + value/subtitle + chevron/trailing + indented divider.
 */
@Composable
fun GlassGroupItem(
    title: String,
    icon: ImageVector,
    badgeColor: Color,
    isDark: Boolean,
    onClick: (() -> Unit)? = null,
    valueText: String? = null,
    showChevron: Boolean = true,
    showDivider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null
) {
    val textColor = if (isDark) Color(0xFFF4F6FA) else Color(0xFF1C1C1E)
    val subTextColor = if (isDark) Color(0xFF989AA6) else Color(0xFF8E8E93)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E5EA).copy(alpha = 0.7f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Squircle icon badge (like IMG_1190)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Text(
                text = title,
                color = textColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )

            if (valueText != null) {
                Text(
                    text = valueText,
                    color = subTextColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal
                )
                Spacer(modifier = Modifier.width(6.dp))
            }

            if (trailing != null) {
                trailing()
            } else if (showChevron) {
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = subTextColor.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 64.dp),
                color = dividerColor,
                thickness = 0.8.dp
            )
        }
    }
}

/**
 * Glass Popup Action Row (IMG_1188)
 * Clean outline icon on the left, clear typography, ripple, and subtle divider.
 */
@Composable
fun GlassPopupActionRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    isDark: Boolean,
    tint: Color? = null,
    showDivider: Boolean = true
) {
    val primaryColor = tint ?: (if (isDark) Color(0xFFF4F6FA) else Color(0xFF1C1C1E))
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E5EA).copy(alpha = 0.7f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = primaryColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = title,
                color = primaryColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 58.dp),
                color = dividerColor,
                thickness = 0.8.dp
            )
        }
    }
}

/**
 * NexoDialog Pop-Up (IMG_1188)
 * Frosted glass card with 22.dp rounded corners, subtle border and smooth spring popup animation.
 */
@Composable
fun NexoDialog(
    viewModel: MusicViewModel,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = viewModel.isDarkMode
    val currentThemeId = viewModel.currentThemeId
    val theme = getAppTheme(currentThemeId)
    val dialogBg = if (isDark) {
        when (currentThemeId) {
            "ios_vision" -> Color(0xFF1C1C1E).copy(alpha = 0.70f)
            "rose_blossom" -> Color(0xFF2E151A).copy(alpha = 0.96f)
            "sunset_horizon" -> Color(0xFF231123).copy(alpha = 0.96f)
            "midnight_aurora" -> Color(0xFF071B1E).copy(alpha = 0.96f)
            else -> Color(0xFF1E2028).copy(alpha = 0.96f)
        }
    } else {
        when (currentThemeId) {
            "ios_vision" -> Color.White.copy(alpha = 0.70f)
            else -> theme.cardColor.copy(alpha = 0.95f)
        }
    }
    val dialogBorderColor = if (isDark) {
        theme.primaryColor.copy(alpha = 0.20f)
    } else {
        theme.primaryColor.copy(alpha = 0.25f)
    }
    val dialogBorder = BorderStroke(1.dp, dialogBorderColor)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var visible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { visible = true }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onDismiss() }
                .background(Color.Black.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(250)) + scaleIn(spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.85f),
                exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.92f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(22.dp),
                            ambientColor = Color(0x35000000),
                            spotColor = Color(0x45000000)
                        )
                        .clip(RoundedCornerShape(22.dp))
                        .background(dialogBg)
                        .border(dialogBorder, RoundedCornerShape(22.dp))
                        .clickable(enabled = false) {}
                        .padding(vertical = 16.dp, horizontal = 14.dp),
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
                insetsController.isAppearanceLightStatusBars = !viewModel.isDarkMode
                insetsController.isAppearanceLightNavigationBars = !viewModel.isDarkMode
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { map ->
        if (map.values.any { it }) viewModel.autoSyncIfNeeded(context)
    }

    val requestPermissions: () -> Unit = {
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
        AudioController.onToggleFavorite = {
            AudioController.currentSong.value?.let { viewModel.updateSong(it) }
        }
        var hasPerm = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        } else {
            hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
        if (hasPerm) viewModel.autoSyncIfNeeded(context) else requestPermissions()
    }

    val addMusicLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris -> viewModel.addFiles(uris, context, isVideo = false) }
    val addVideoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris -> viewModel.addFiles(uris, context, isVideo = true) }

    val currentThemeId = theme.id
    val bgColor = if (theme.isGradient) Color.Transparent else {
        if (viewModel.isDarkMode) {
            when (currentThemeId) {
                "ios_vision" -> Color(0xFF1C1C1E)
                "rose_blossom" -> Color(0xFF1E0A0D)
                "sunset_horizon" -> Color(0xFF1E0B11)
                "midnight_aurora" -> Color(0xFF041217)
                else -> BgDark
            }
        } else {
            when (currentThemeId) {
                "ios_vision" -> Color.White
                "rose_blossom" -> Color(0xFFFFF0F2)
                "sunset_horizon" -> Color(0xFFFFF1EB)
                "midnight_aurora" -> Color(0xFFE0F7FA)
                else -> BgLight
            }
        }
    }
    val surfaceColor = if (viewModel.isDarkMode) {
        when (currentThemeId) {
            "ios_vision" -> Color(0xFF1C1C1E).copy(alpha = 0.50f)
            "rose_blossom" -> Color(0xFF2E1A1E).copy(alpha = 0.85f)
            "sunset_horizon" -> Color(0xFF2C151B).copy(alpha = 0.85f)
            "midnight_aurora" -> Color(0xFF0C2428).copy(alpha = 0.85f)
            else -> SurfaceDarker
        }
    } else {
        when (currentThemeId) {
            "ios_vision" -> Color.White.copy(alpha = 0.45f)
            "rose_blossom" -> Color(0xFFFFF0F2).copy(alpha = 0.85f)
            "sunset_horizon" -> Color(0xFFFFF1EB).copy(alpha = 0.85f)
            "midnight_aurora" -> Color(0xFFE0F7FA).copy(alpha = 0.85f)
            else -> SurfaceLight
        }
    }
    val textColor = if (viewModel.isDarkMode) {
        when (currentThemeId) {
            "ios_vision" -> Color.White
            "rose_blossom" -> Color(0xFFFFD1D8)
            "sunset_horizon" -> Color(0xFFFFE0D9)
            "midnight_aurora" -> Color(0xFFE0FCFF)
            else -> TextLight
        }
    } else {
        theme.textColor
    }
    val dividerColor = if (viewModel.isDarkMode) {
        theme.primaryColor.copy(alpha = 0.20f)
    } else {
        theme.primaryColor.copy(alpha = 0.15f)
    }

    var showGlobalSettings by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }

    val isPlaying by AudioController.isPlaying.collectAsState()
    val currentSong by AudioController.currentSong.collectAsState()

    val rootBgBrush = when (currentThemeId) {
        "rose_blossom" -> if (viewModel.isDarkMode) RoseBlossomDarkBrush else RoseBlossomLightBrush
        "sunset_horizon" -> if (viewModel.isDarkMode) SunsetHorizonDarkBrush else SunsetHorizonLightBrush
        "midnight_aurora" -> if (viewModel.isDarkMode) MidnightAuroraDarkBrush else MidnightAuroraLightBrush
        else -> if (viewModel.isDarkMode) FrostedGlassDarkBrush else FrostedGlassLightBrush
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(rootBgBrush)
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
                viewModel.selectedMoodDetail != null -> "MOOD_DETAIL"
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
                } else if (targetState == "SETTINGS" || targetState == "FAVORITES" || targetState == "MOOD_DETAIL") {
                    (slideInHorizontally(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { it } + fadeIn(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    ) + scaleIn(
                        initialScale = 0.95f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )).togetherWith(
                        slideOutHorizontally(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ) { -it / 4 } + fadeOut(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ) + scaleOut(
                            targetScale = 0.98f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        )
                    )
                } else {
                    (slideInHorizontally(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    ) { -it / 4 } + fadeIn(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    ) + scaleIn(
                        initialScale = 0.98f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    )).togetherWith(
                        slideOutHorizontally(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { it } + fadeOut(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ) + scaleOut(
                            targetScale = 0.95f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        )
                    )
                }
            },
            label = "screen_transition"
        ) { screen ->
            when (screen) {
                "FULL_SCREEN_PLAYER" -> {
                    FullScreenPlayer(
                        viewModel = viewModel,
                        theme = theme,
                        onClose = { viewModel.showFullScreenPlayer = false }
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
                "MOOD_DETAIL" -> {
                    viewModel.selectedMoodDetail?.let { mood ->
                        FullScreenMoodDetail(
                            viewModel = viewModel,
                            mood = mood,
                            theme = theme,
                            surfaceColor = surfaceColor,
                            textColor = textColor,
                            onClose = { viewModel.selectedMoodDetail = null }
                        )
                    }
                }
                "FAVORITES" -> {
                    BackHandler { viewModel.showFavoritesPage = false }
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        topBar = {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .shadow(
                                        elevation = 6.dp,
                                        shape = RoundedCornerShape(26.dp),
                                        ambientColor = if (viewModel.isDarkMode) Color.Black else Color(0x22000000),
                                        spotColor = if (viewModel.isDarkMode) Color.Black else Color(0x30000000)
                                    ),
                                shape = RoundedCornerShape(26.dp),
                                color = if (viewModel.isDarkMode) Color(0xFF1B1D28).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, if (viewModel.isDarkMode) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.95f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GlassCircleButton(
                                        icon = Icons.Filled.ChevronLeft,
                                        contentDescription = "Back",
                                        onClick = { viewModel.showFavoritesPage = false },
                                        glassColor = if (viewModel.isDarkMode) Color(0xFF282B3A).copy(alpha = 0.85f) else Color(0xFFF3F4F8),
                                        borderColor = if (viewModel.isDarkMode) Color.White.copy(alpha = 0.18f) else Color.White,
                                        tint = textColor,
                                        size = 40.dp,
                                        iconSize = 22.dp,
                                        shadowElevation = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        "Favorites",
                                        color = textColor,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        },
                        bottomBar = {
                            AnimatedVisibility(
                                visible = currentSong != null,
                                enter = slideInVertically { it } + fadeIn(),
                                exit = slideOutVertically { it } + fadeOut()
                            ) {
                                BottomPlayer(viewModel, theme, surfaceColor, textColor)
                            }
                        }
                    ) { padding ->
                        Box(modifier = Modifier.padding(padding)) {
                            SongList(viewModel, viewModel.allSongs.filter { it.isFavorite }, surfaceColor, textColor)
                        }
                    }
                }
                else -> {
                    val pagerState = rememberPagerState(initialPage = viewModel.selectedTab) { 3 }
                    val coroutineScope = rememberCoroutineScope()

                    LaunchedEffect(pagerState.currentPage) {
                        if (viewModel.selectedTab != pagerState.currentPage) {
                            viewModel.setTab(pagerState.currentPage)
                        }
                    }
                    LaunchedEffect(viewModel.selectedTab) {
                        if (pagerState.currentPage != viewModel.selectedTab) {
                            pagerState.animateScrollToPage(viewModel.selectedTab)
                        }
                    }

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            AnimatedVisibility(
                                visible = currentSong != null,
                                enter = slideInVertically { it } + fadeIn(),
                                exit = slideOutVertically { it } + fadeOut()
                            ) {
                                BottomPlayer(viewModel, theme, surfaceColor, textColor)
                            }
                        }
                    ) { innerPadding ->
                        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            // Top Bar with Frosted Glass Container & Drop Shadow (User: "top bar shadow add karo")
                            Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                        .shadow(
                                            elevation = 6.dp,
                                            shape = RoundedCornerShape(26.dp),
                                            ambientColor = if (viewModel.isDarkMode) Color.Black else Color(0x22000000),
                                            spotColor = if (viewModel.isDarkMode) Color.Black else Color(0x30000000)
                                        ),
                                    shape = RoundedCornerShape(26.dp),
                                    color = if (viewModel.isDarkMode) Color(0xFF1B1D28).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f),
                                    border = BorderStroke(1.dp, if (viewModel.isDarkMode) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.95f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val topBtnBg = if (viewModel.isDarkMode) Color(0xFF282B3A).copy(alpha = 0.85f) else Color(0xFFF3F4F8)
                                        val topBtnBorder = if (viewModel.isDarkMode) Color.White.copy(alpha = 0.18f) else Color.White

                                        GlassCircleButton(
                                            icon = if (viewModel.allSongs.any { it.isFavorite }) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = "Favorites",
                                            onClick = { viewModel.showFavoritesPage = true },
                                            tint = if (viewModel.allSongs.any { it.isFavorite }) Color(0xFFFF2D55) else textColor,
                                            glassColor = Color.Transparent,
                                            borderColor = Color.Transparent,
                                            size = 40.dp,
                                            iconSize = 22.dp,
                                            shadowElevation = 0.dp
                                        )

                                        Spacer(modifier = Modifier.width(8.dp))

                                        // Centered translucent frosted pill search bar with drop shadow
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(
                                                    Icons.Filled.Search,
                                                    contentDescription = "Search",
                                                    tint = if (viewModel.isDarkMode) Color(0xFF989AA6) else Color(0xFF6C6C70),
                                                    modifier = Modifier.size(19.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                BasicTextField(
                                                    value = viewModel.searchQuery,
                                                    onValueChange = { viewModel.searchQuery = it },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f),
                                                    textStyle = TextStyle(
                                                        color = textColor,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Medium
                                                    ),
                                                    decorationBox = { innerTextField ->
                                                        if (viewModel.searchQuery.isEmpty()) {
                                                            Text(
                                                                "Search Nexo...",
                                                                color = if (viewModel.isDarkMode) Color(0xFF8E92A2) else Color(0xFF8E8E93),
                                                                fontSize = 14.sp
                                                            )
                                                        }
                                                        innerTextField()
                                                    }
                                                )
                                                if (viewModel.searchQuery.isNotEmpty()) {
                                                    Icon(
                                                        Icons.Filled.Close,
                                                        contentDescription = "Clear",
                                                        tint = if (viewModel.isDarkMode) Color(0xFF989AA6) else Color(0xFF6C6C70),
                                                        modifier = Modifier.size(18.dp).clickable { viewModel.searchQuery = "" }
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        GlassCircleButton(
                                            icon = Icons.Filled.Equalizer,
                                            contentDescription = "Equalizer",
                                            onClick = { showEqualizer = true },
                                            tint = textColor,
                                            glassColor = Color.Transparent,
                                            borderColor = Color.Transparent,
                                            size = 40.dp,
                                            iconSize = 22.dp,
                                            shadowElevation = 0.dp
                                        )

                                        Spacer(modifier = Modifier.width(8.dp))

                                        GlassCircleButton(
                                            icon = Icons.Filled.Settings,
                                            contentDescription = "Settings",
                                            onClick = { showGlobalSettings = true },
                                            tint = textColor,
                                            glassColor = Color.Transparent,
                                            borderColor = Color.Transparent,
                                            size = 40.dp,
                                            iconSize = 22.dp,
                                            shadowElevation = 0.dp
                                        )
                                    }
                                }

                                // Button Selection Bubble Segmented Control (iOS style)
                                ButtonSelectionBubbleSegmentedControl(
                                    selectedTab = viewModel.selectedTab,
                                    pagerState = pagerState,
                                    onTabSelected = { index ->
                                        viewModel.setTab(index)
                                    },
                                    primaryColor = viewModel.primaryColor,
                                    isDarkMode = viewModel.isDarkMode
                                )

                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) { page ->
                                    when (page) {
                                        0 -> LibraryView(viewModel, theme, surfaceColor, textColor, addMusicLauncher, requestPermissions)
                                        1 -> MoodsView(viewModel, theme, surfaceColor, textColor)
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

    val context = LocalContext.current
    val isDark = viewModel.isDarkMode
    val playbackSpeed by AudioController.playbackSpeed.collectAsState()

    var showColorPicker by remember { mutableStateOf(false) }
    var showEqualizerDialog by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showVolumeStepDialog by remember { mutableStateOf(false) }
    var showMoodsManagerDialog by remember { mutableStateOf(false) }
    var showThemeSelector by remember { mutableStateOf(false) }

    val sectionHeaderColor = if (isDark) Color(0xFF8E92A2) else Color(0xFF6E6E73)

    // Sub-Dialog 1: Accent Color Picker (IMG_1188 popup)
    if (showColorPicker) {
        NexoDialog(viewModel, onDismiss = { showColorPicker = false }) {
            Text("Select Accent Color", color = if (isDark) Color.White else Color(0xFF1C1C1E), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Personalize highlights and buttons", color = if (isDark) Color(0xFF989AA6) else Color(0xFF8E8E93), fontSize = 13.sp)
            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ThemeColors.forEach { color ->
                    val isSelected = viewModel.primaryColor == color
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(color)
                            .then(
                                if (isSelected) Modifier.border(2.5.dp, Color.White, CircleShape)
                                else Modifier
                            )
                            .clickable {
                                viewModel.primaryColor = color
                                viewModel.savePrefs()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            GlassPillButton(
                text = "Done",
                onClick = { showColorPicker = false },
                glassColor = viewModel.primaryColor,
                borderColor = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(0.5f)
            )
        }
    }

    // Sub-Dialog 2: Equalizer Dialog (IMG_1188 popup)
    if (showEqualizerDialog) {
        NexoDialog(viewModel, onDismiss = { showEqualizerDialog = false }) {
            EqualizerView(
                viewModel = viewModel,
                theme = theme,
                surfaceColor = surfaceColor,
                textColor = textColor,
                onClose = { showEqualizerDialog = false }
            )
        }
    }

    // Sub-Dialog 3: Sleep Timer Dialog (IMG_1188 popup)
    if (showSleepTimerDialog) {
        NexoDialog(viewModel, onDismiss = { showSleepTimerDialog = false }) {
            Text("Sleep Timer", color = if (isDark) Color.White else Color(0xFF1C1C1E), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                if (viewModel.sleepTimerLeft > 0) "Turning off in ${viewModel.sleepTimerLeft} minutes" else "Playback will stop automatically",
                color = if (isDark) Color(0xFF989AA6) else Color(0xFF8E8E93),
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(18.dp))

            val presets = listOf(0, 15, 30, 45, 60)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                presets.forEach { mins ->
                    val isCurrent = (mins == 0 && viewModel.sleepTimerLeft == 0) || (mins > 0 && viewModel.sleepTimerLeft == mins)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isCurrent) viewModel.primaryColor else (if (isDark) Color(0xFF2B2E3C) else Color(0xFFE8EAF0)))
                            .clickable {
                                if (mins == 0) viewModel.startSleepTimer(0) else viewModel.startSleepTimer(mins)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            if (mins == 0) "Off" else "${mins}m",
                            color = if (isCurrent) Color.White else (if (isDark) Color.White else Color(0xFF1C1C1E)),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            GlassPillButton(
                text = "Close",
                onClick = { showSleepTimerDialog = false },
                glassColor = viewModel.primaryColor,
                borderColor = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(0.5f)
            )
        }
    }

    // Sub-Dialog 4: Playback Speed Dialog (IMG_1188 popup)
    if (showSpeedDialog) {
        NexoDialog(viewModel, onDismiss = { showSpeedDialog = false }) {
            Text("Playback Speed", color = if (isDark) Color.White else Color(0xFF1C1C1E), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Current: ${String.format("%.1fx", playbackSpeed)}",
                color = viewModel.primaryColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Slider(
                value = playbackSpeed,
                onValueChange = { AudioController.setSpeed(it); viewModel.savePrefs() },
                valueRange = 0.5f..2.0f,
                colors = SliderDefaults.colors(
                    thumbColor = viewModel.primaryColor,
                    activeTrackColor = viewModel.primaryColor
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                GlassPillButton(
                    text = "1.0x Normal",
                    onClick = { AudioController.setSpeed(1.0f); viewModel.savePrefs() },
                    textColor = if (isDark) Color.White else Color(0xFF1C1C1E),
                    glassColor = if (isDark) Color(0xFF2B2E3C) else Color(0xFFE8EAF0),
                    borderColor = Color.Transparent
                )
                GlassPillButton(
                    text = "Done",
                    onClick = { showSpeedDialog = false },
                    glassColor = viewModel.primaryColor,
                    borderColor = Color.White.copy(alpha = 0.5f)
                )
            }
        }
    }

    // Sub-Dialog 5: Volume Step Dialog (IMG_1188 popup)
    if (showVolumeStepDialog) {
        NexoDialog(viewModel, onDismiss = { showVolumeStepDialog = false }) {
            Text("Volume Step Tuning", color = if (isDark) Color.White else Color(0xFF1C1C1E), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Volume Change: ${(viewModel.volumeStep * 100).toInt()}% per click",
                color = viewModel.primaryColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Slider(
                value = viewModel.volumeStep,
                onValueChange = { viewModel.volumeStep = it; viewModel.savePrefs() },
                valueRange = 0.01f..0.2f,
                colors = SliderDefaults.colors(
                    thumbColor = viewModel.primaryColor,
                    activeTrackColor = viewModel.primaryColor
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            GlassPillButton(
                text = "Done",
                onClick = { showVolumeStepDialog = false },
                glassColor = viewModel.primaryColor,
                borderColor = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(0.5f)
            )
        }
    }

    // Sub-Dialog 6: Moods Manager Dialog
    if (showMoodsManagerDialog) {
        var newMoodText by remember { mutableStateOf("") }
        NexoDialog(viewModel, onDismiss = { showMoodsManagerDialog = false }) {
            Text("Manage Moods", color = if (isDark) Color.White else Color(0xFF1C1C1E), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newMoodText,
                    onValueChange = { newMoodText = it },
                    placeholder = { Text("New mood name...", fontSize = 14.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = viewModel.primaryColor,
                        unfocusedBorderColor = Color.LightGray
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                GlassPillButton(
                    text = "Add",
                    onClick = {
                        if (newMoodText.isNotBlank()) {
                            viewModel.addMood(newMoodText)
                            newMoodText = ""
                        }
                    },
                    glassColor = viewModel.primaryColor,
                    borderColor = Color.White.copy(alpha = 0.4f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                itemsIndexed(viewModel.moods, key = { _, mood -> mood.id }) { _, mood ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Mood, contentDescription = null, tint = viewModel.primaryColor, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(mood.name, color = if (isDark) Color.White else Color(0xFF1C1C1E), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                        IconButton(onClick = { viewModel.deleteMood(mood) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color(0xFFFF3B30), modifier = Modifier.size(20.dp))
                        }
                    }
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 0.6.dp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            GlassPillButton(
                text = "Close",
                onClick = { showMoodsManagerDialog = false },
                glassColor = if (isDark) Color(0xFF2B2E3C) else Color(0xFFE8EAF0),
                textColor = if (isDark) Color.White else Color(0xFF1C1C1E),
                borderColor = Color.Transparent,
                modifier = Modifier.fillMaxWidth(0.5f)
            )
        }
    }

    // Sub-Dialog 7: App Theme Selector popup
    if (showThemeSelector) {
        NexoDialog(viewModel, onDismiss = { showThemeSelector = false }) {
            Text("Select App Theme", color = if (isDark) Color.White else Color(0xFF1C1C1E), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(18.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                val themesList = AllAppThemes.map { Pair(it.id, it.name) }
                themesList.forEach { (id, name) ->
                    val isSelected = viewModel.currentThemeId == id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) viewModel.primaryColor.copy(alpha = 0.15f) else Color.Transparent)
                            .clickable {
                                viewModel.selectTheme(id)
                                showThemeSelector = false
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(name, color = if (isDark) Color.White else Color(0xFF1C1C1E), fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                        if (isSelected) {
                            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = viewModel.primaryColor)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            GlassPillButton(
                text = "Close",
                onClick = { showThemeSelector = false },
                glassColor = if (isDark) Color(0xFF2B2E3C) else Color(0xFFE8EAF0),
                textColor = if (isDark) Color.White else Color(0xFF1C1C1E),
                borderColor = Color.Transparent,
                modifier = Modifier.fillMaxWidth(0.5f)
            )
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            // Header Bar with circular back button and pill Done button (IMG_1189)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassCircleButton(
                    icon = Icons.Filled.ChevronLeft,
                    contentDescription = "Back",
                    onClick = onClose,
                    glassColor = if (isDark) Color(0xFF242735).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.75f),
                    borderColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.90f),
                    tint = textColor
                )

                Text(
                    text = "Settings",
                    color = textColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                GlassPillButton(
                    text = "Done",
                    onClick = onClose,
                    glassColor = if (isDark) Color(0xFF242735).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.75f),
                    borderColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.90f),
                    textColor = textColor
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            val themeId = viewModel.currentThemeId
            val activeTheme = getAppTheme(themeId)

            // App Banner Header Card (IMG_1190 style)
            GlassGroupCard(isDark = isDark, themeId = themeId) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(viewModel.primaryColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Nexo Music Player",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = textColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "High-Fidelity Audio • Glassmorphic UI",
                            fontSize = 13.sp,
                            color = if (isDark) Color(0xFF989AA6) else Color(0xFF8E8E93)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 1: Appearance & Theme
            Text(
                "APPEARANCE & THEME",
                color = sectionHeaderColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
            )

            GlassGroupCard(isDark = isDark, themeId = themeId) {
                GlassGroupItem(
                    title = "App Theme",
                    icon = Icons.Filled.AutoAwesome,
                    badgeColor = Color(0xFF007AFF),
                    isDark = isDark,
                    valueText = activeTheme.name,
                    onClick = { showThemeSelector = true },
                    showChevron = true,
                    showDivider = true
                )

                GlassGroupItem(
                    title = "Accent Color",
                    icon = Icons.Filled.Palette,
                    badgeColor = Color(0xFFFF2D55),
                    isDark = isDark,
                    valueText = "Customize",
                    onClick = { showColorPicker = true },
                    showDivider = true
                )

                GlassGroupItem(
                    title = "Dark Mode",
                    icon = Icons.Filled.DarkMode,
                    badgeColor = Color(0xFF5856D6),
                    isDark = isDark,
                    showChevron = false,
                    showDivider = false,
                    trailing = {
                        Switch(
                            checked = viewModel.isDarkMode,
                            onCheckedChange = { viewModel.toggleDarkMode() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = viewModel.primaryColor
                            )
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 2: Sound & Playback
            Text(
                "AUDIO & CONTROLS",
                color = sectionHeaderColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
            )

            GlassGroupCard(isDark = isDark, themeId = themeId) {
                GlassGroupItem(
                    title = "Equalizer",
                    icon = Icons.Filled.Equalizer,
                    badgeColor = Color(0xFFAF52DE),
                    isDark = isDark,
                    valueText = "5-Band & Bass",
                    onClick = { showEqualizerDialog = true },
                    showDivider = true
                )

                GlassGroupItem(
                    title = "Sleep Timer",
                    icon = Icons.Filled.Bedtime,
                    badgeColor = Color(0xFFFF9500),
                    isDark = isDark,
                    valueText = if (viewModel.sleepTimerLeft > 0) "${viewModel.sleepTimerLeft}m" else "Off",
                    onClick = { showSleepTimerDialog = true },
                    showDivider = true
                )

                GlassGroupItem(
                    title = "Playback Speed",
                    icon = Icons.Filled.Speed,
                    badgeColor = Color(0xFF34C759),
                    isDark = isDark,
                    valueText = "${String.format("%.1fx", playbackSpeed)}",
                    onClick = { showSpeedDialog = true },
                    showDivider = true
                )

                GlassGroupItem(
                    title = "Volume Step Tuning",
                    icon = Icons.Filled.VolumeUp,
                    badgeColor = Color(0xFF30B0C7),
                    isDark = isDark,
                    valueText = "${(viewModel.volumeStep * 100).toInt()}%",
                    onClick = { showVolumeStepDialog = true },
                    showDivider = false
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 3: Library & Playlists
            Text(
                "LIBRARY & PLAYLISTS",
                color = sectionHeaderColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
            )

            GlassGroupCard(isDark = isDark, themeId = themeId) {
                GlassGroupItem(
                    title = "Mood Playlists",
                    icon = Icons.Filled.Mood,
                    badgeColor = Color(0xFFFFCC00),
                    isDark = isDark,
                    valueText = "${viewModel.moods.size} Moods",
                    onClick = { showMoodsManagerDialog = true },
                    showDivider = true
                )

                GlassGroupItem(
                    title = "Auto-Sync Music",
                    icon = Icons.Filled.Sync,
                    badgeColor = Color(0xFF34C759),
                    isDark = isDark,
                    valueText = "Sync Now",
                    onClick = { viewModel.autoSync(context) },
                    showDivider = true
                )

                GlassGroupItem(
                    title = "Favorite Songs",
                    icon = Icons.Filled.Favorite,
                    badgeColor = Color(0xFFFF3B30),
                    isDark = isDark,
                    valueText = "${viewModel.allSongs.count { it.isFavorite }} Tracks",
                    onClick = { viewModel.showFavoritesPage = true; onClose() },
                    showDivider = false
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 4: About
            Text(
                "ABOUT NEXO",
                color = sectionHeaderColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
            )

            GlassGroupCard(isDark = isDark, themeId = themeId) {
                GlassGroupItem(
                    title = "App Version",
                    icon = Icons.Filled.Info,
                    badgeColor = Color(0xFF5856D6),
                    isDark = isDark,
                    valueText = "1.0.0 (Build 1)",
                    showChevron = false,
                    showDivider = true
                )

                GlassGroupItem(
                    title = "Library Size",
                    icon = Icons.Filled.LibraryMusic,
                    badgeColor = Color(0xFF8E8E93),
                    isDark = isDark,
                    valueText = "${viewModel.allSongs.size} Songs",
                    showChevron = false,
                    showDivider = false
                )
            }

            Spacer(modifier = Modifier.height(36.dp))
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

    // Top action row containing "+ Add Music" and "Sync" buttons
    val actionButtons: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Add Music button placed in center (IMG_1189)
            GlassPillButton(
                text = "Add Music",
                icon = Icons.Filled.Add,
                onClick = { addMusicLauncher.launch("audio/*") },
                textColor = if (viewModel.isDarkMode) Color.White else Color(0xFF1C1C1E),
                glassColor = if (viewModel.isDarkMode) Color(0xFF282B3A).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.90f),
                borderColor = if (viewModel.isDarkMode) Color.White.copy(alpha = 0.18f) else Color.White,
                shadowElevation = 3.dp,
                modifier = Modifier.align(Alignment.Center)
            )

            // Sync button pinned at far right (IMG_1189)
            GlassCircleButton(
                icon = Icons.Filled.Sync,
                contentDescription = "Sync",
                onClick = requestSync,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .rotate(if (viewModel.isSyncing) rotation else 0f),
                size = 40.dp,
                iconSize = 22.dp,
                tint = if (viewModel.isDarkMode) Color.White else Color(0xFF1C1C1E),
                glassColor = if (viewModel.isDarkMode) Color(0xFF282B3A).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.90f),
                borderColor = if (viewModel.isDarkMode) Color.White.copy(alpha = 0.18f) else Color.White,
                shadowElevation = 3.dp
            )
        }
    }

    if (viewModel.allSongs.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize()) {
            actionButtons()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                val themeId = theme.id
                val emptyCardBg = if (viewModel.isDarkMode) {
                    when (themeId) {
                        "rose_blossom" -> Color(0xFF2E1A1E).copy(alpha = 0.85f)
                        "sunset_horizon" -> Color(0xFF2C151B).copy(alpha = 0.85f)
                        "midnight_aurora" -> Color(0xFF0C2428).copy(alpha = 0.85f)
                        else -> Color(0xFF1E202B).copy(alpha = 0.88f)
                    }
                } else {
                    when (themeId) {
                        "rose_blossom" -> Color(0xFFFFF0F2).copy(alpha = 0.85f)
                        "sunset_horizon" -> Color(0xFFFFF1EB).copy(alpha = 0.85f)
                        "midnight_aurora" -> Color(0xFFE0F7FA).copy(alpha = 0.85f)
                        else -> Color.White.copy(alpha = 0.90f)
                    }
                }
                val emptyCardBorder = if (viewModel.isDarkMode) {
                    theme.primaryColor.copy(alpha = 0.20f)
                } else {
                    theme.primaryColor.copy(alpha = 0.15f)
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 6.dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = if (viewModel.isDarkMode) Color.Black else Color(0x20000000),
                            spotColor = if (viewModel.isDarkMode) Color.Black else Color(0x30000000)
                        ),
                    shape = RoundedCornerShape(24.dp),
                    color = emptyCardBg,
                    border = BorderStroke(1.dp, emptyCardBorder)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(viewModel.primaryColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Sync,
                                contentDescription = null,
                                tint = viewModel.primaryColor,
                                modifier = Modifier
                                    .size(34.dp)
                                    .rotate(if (viewModel.isSyncing) rotation else 0f)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "Your Library is Empty",
                            color = if (viewModel.isDarkMode) Color.White else Color(0xFF1C1C1E),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Sync your local music files or manually pick audio to start listening.",
                            color = if (viewModel.isDarkMode) Color(0xFF989AA6) else Color(0xFF6C6C70),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { viewModel.autoSync(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.shadow(elevation = 4.dp, shape = RoundedCornerShape(24.dp)),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sync Music Now", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
    } else {
        // [3] User Requirement: Song ke saath Add music and Sync buttons scroll hone chahiye
        // Swiping up scrolls the buttons away, swiping down scrolls them back in!
        Box(modifier = Modifier.fillMaxSize()) {
            SongList(
                viewModel = viewModel,
                songs = displayedSongs,
                surfaceColor = surfaceColor,
                textColor = textColor,
                headerContent = actionButtons
            )
        }
    }
}

@Composable
fun MoodsView(viewModel: MusicViewModel, theme: NexoTheme, surfaceColor: Color, textColor: Color) {
    val dividerColor = if (viewModel.isDarkMode) theme.primaryColor.copy(alpha = 0.20f) else theme.primaryColor.copy(alpha = 0.15f)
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
                    .border(
                        1.dp,
                        dividerColor,
                        RoundedCornerShape(26.dp)
                    )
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
                val themeId = theme.id
                val addMoodBorderColor = if (viewModel.isDarkMode) {
                    theme.primaryColor.copy(alpha = 0.35f)
                } else {
                    theme.primaryColor.copy(alpha = 0.25f)
                }
                val addMoodTextColor = if (viewModel.isDarkMode) {
                    Color.White
                } else {
                    theme.primaryColor
                }
                val addMoodBg = if (viewModel.isDarkMode) {
                    when (themeId) {
                        "rose_blossom" -> Color(0xFF2E1A1E).copy(alpha = 0.85f)
                        "sunset_horizon" -> Color(0xFF2C151B).copy(alpha = 0.85f)
                        "midnight_aurora" -> Color(0xFF0C2428).copy(alpha = 0.85f)
                        else -> SurfaceDarker
                    }
                } else {
                    when (themeId) {
                        "rose_blossom" -> Color(0xFFFFF0F2).copy(alpha = 0.85f)
                        "sunset_horizon" -> Color(0xFFFFF1EB).copy(alpha = 0.85f)
                        "midnight_aurora" -> Color(0xFFE0F7FA).copy(alpha = 0.85f)
                        else -> Color.White
                    }
                }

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
                val themeId = theme.id
                val moodCardBg = if (viewModel.isDarkMode) {
                    when (themeId) {
                        "rose_blossom" -> Color(0xFF2E1A1E).copy(alpha = 0.85f)
                        "sunset_horizon" -> Color(0xFF2C151B).copy(alpha = 0.85f)
                        "midnight_aurora" -> Color(0xFF0C2428).copy(alpha = 0.85f)
                        else -> SurfaceDarker
                    }
                } else {
                    when (themeId) {
                        "rose_blossom" -> Color(0xFFFFF0F2).copy(alpha = 0.85f)
                        "sunset_horizon" -> Color(0xFFFFF1EB).copy(alpha = 0.85f)
                        "midnight_aurora" -> Color(0xFFE0F7FA).copy(alpha = 0.85f)
                        else -> Color.White
                    }
                }
                val moodBorderColor = if (viewModel.isDarkMode) {
                    theme.primaryColor.copy(alpha = 0.20f)
                } else {
                    theme.primaryColor.copy(alpha = 0.15f)
                }
                val moodTextColor = if (viewModel.isDarkMode) {
                    Color.White
                } else {
                    theme.textColor
                }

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
                                onTap = { viewModel.selectedMoodDetail = mood },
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
    val isDark = viewModel.isDarkMode
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 6.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = if (isDark) Color.Black else Color(0x20000000),
                    spotColor = if (isDark) Color.Black else Color(0x30000000)
                ),
            shape = RoundedCornerShape(24.dp),
            color = if (isDark) Color(0xFF1E202B).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.95f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(viewModel.primaryColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.VideoLibrary,
                        contentDescription = null,
                        tint = viewModel.primaryColor,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Video to Audio Converter",
                    color = if (isDark) Color.White else Color(0xFF1C1C1E),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Select any video from your device. It will automatically convert and play in your music library as an audio track.",
                    color = if (isDark) Color(0xFF989AA6) else Color(0xFF6C6C70),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { addVideoLauncher.launch("video/*") },
                    colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.shadow(elevation = 4.dp, shape = RoundedCornerShape(24.dp)),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Choose Video File", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
    val eq = AudioController.equalizer
    val numBands = eq?.numberOfBands?.toInt() ?: 10
    val bands = (0 until numBands).map { i -> 
        val freq = eq?.getCenterFreq(i.toShort()) ?: ((i + 1) * 1000)
        if (freq < 1000) "${freq}Hz" else "${freq / 1000}kHz"
    }
    
    val minLevel = eq?.bandLevelRange?.get(0)?.toFloat() ?: -1500f
    val maxLevel = eq?.bandLevelRange?.get(1)?.toFloat() ?: 1500f

    val isDark = viewModel.isDarkMode
    val eqTextColor = if (isDark) Color.White else Color(0xFF1C1C1E)
    val eqSubTextColor = if (isDark) Color(0xFF989AA6) else Color(0xFF6C6C70)
    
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
                "10-Band Equalizer",
                color = eqTextColor,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            if (onClose != null) {
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = eqTextColor
                    )
                }
            }
        }
        Text(
            "Fine-tune audio frequencies",
            color = eqSubTextColor,
            fontSize = 13.sp,
            modifier = Modifier.align(Alignment.Start)
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        LazyRow(
            modifier = Modifier.fillMaxWidth().height(280.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(numBands) { index ->
                var level by remember { mutableFloatStateOf(eq?.getBandLevel(index.toShort())?.toFloat() ?: 0f) }
                
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(50.dp)
                ) {
                    Text(
                        "${(level / 100).toInt()}dB",
                        color = eqTextColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Box(
                        modifier = Modifier
                            .height(180.dp)
                            .width(40.dp)
                    ) {
                        Slider(
                            value = level,
                            onValueChange = { newValue ->
                                level = newValue
                                eq?.setBandLevel(index.toShort(), newValue.toInt().toShort())
                            },
                            valueRange = minLevel..maxLevel,
                            modifier = Modifier
                                .graphicsLayer {
                                    rotationZ = -90f
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                                }
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(
                                        androidx.compose.ui.unit.Constraints(
                                            minWidth = 180.dp.roundToPx(),
                                            maxWidth = 180.dp.roundToPx(),
                                            minHeight = constraints.minWidth,
                                            maxHeight = constraints.maxWidth,
                                        )
                                    )
                                    layout(placeable.height, placeable.width) {
                                        placeable.place(-placeable.width, 0)
                                    }
                                },
                            colors = SliderDefaults.colors(
                                thumbColor = viewModel.primaryColor,
                                activeTrackColor = viewModel.primaryColor,
                                inactiveTrackColor = if (isDark) Color.White.copy(alpha = 0.2f) else Color(0xFFD1D5DB)
                            )
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        bands[index],
                        color = eqSubTextColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            GlassPillButton(
                text = "Flat",
                onClick = {
                    (0 until numBands).forEach { i -> eq?.setBandLevel(i.toShort(), 0) }
                },
                glassColor = if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f),
                textColor = eqTextColor,
                borderColor = Color.Transparent
            )
            GlassPillButton(
                text = "Reset",
                onClick = {
                    (0 until numBands).forEach { i -> eq?.setBandLevel(i.toShort(), 0) }
                },
                glassColor = if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f),
                textColor = eqTextColor,
                borderColor = Color.Transparent
            )
        }
    }
}

@Composable
fun SongList(
    viewModel: MusicViewModel,
    songs: List<SongEntity>,
    surfaceColor: Color,
    textColor: Color,
    headerContent: (@Composable () -> Unit)? = null
) {
    val theme = getAppTheme(viewModel.currentThemeId)
    val isDark = viewModel.isDarkMode
    var longPressedSong by remember { mutableStateOf<SongEntity?>(null) }
    val currentSong by AudioController.currentSong.collectAsState()
    val isPlaying by AudioController.isPlaying.collectAsState()

    // Glassmorphic Pop-up Dialog (IMG_1188)
    if (longPressedSong != null) {
        var showRename by remember { mutableStateOf(false) }
        var showMoodSelect by remember { mutableStateOf(false) }
        val dialogTextColor = if (isDark) Color.White else Color(0xFF1C1C1E)

        NexoDialog(viewModel, onDismiss = { longPressedSong = null }) {
            if (showRename) {
                var newName by remember { mutableStateOf(longPressedSong!!.title) }
                Text("Rename Track", color = dialogTextColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = viewModel.primaryColor,
                        unfocusedBorderColor = if (isDark) Color.White.copy(alpha = 0.3f) else Color.LightGray,
                        focusedTextColor = dialogTextColor,
                        unfocusedTextColor = dialogTextColor
                    ),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                    GlassPillButton(
                        text = "Cancel",
                        onClick = { longPressedSong = null },
                        textColor = if (isDark) Color.White else Color(0xFF1C1C1E),
                        glassColor = if (isDark) Color(0xFF2B2E3C) else Color(0xFFE8EAF0),
                        borderColor = Color.Transparent
                    )
                    GlassPillButton(
                        text = "Save",
                        onClick = {
                            if (newName.isNotBlank()) {
                                viewModel.updateSong(longPressedSong!!.copy(title = newName))
                            }
                            longPressedSong = null
                        },
                        glassColor = viewModel.primaryColor,
                        borderColor = Color.White.copy(alpha = 0.5f)
                    )
                }
            } else if (showMoodSelect) {
                Text("Add to Mood / Playlist", color = dialogTextColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(14.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 240.dp).fillMaxWidth()) {
                    itemsIndexed(viewModel.moods, key = { _, mood -> mood.id }) { _, mood ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.addSongToMood(longPressedSong!!.id, mood.id)
                                    longPressedSong = null
                                }
                                .padding(vertical = 12.dp, horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(viewModel.primaryColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Mood, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = mood.name,
                                color = dialogTextColor,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(18.dp))
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 64.dp),
                            color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E5EA).copy(alpha = 0.7f),
                            thickness = 0.8.dp
                        )
                    }
                }
            } else {
                // Header with squircle badge matching IMG_1188
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(viewModel.primaryColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = longPressedSong!!.title,
                            color = dialogTextColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (longPressedSong!!.isFavorite) "Favorite Song • Nexo Audio" else "Track in Library • Nexo Audio",
                            color = if (isDark) Color(0xFF989AA6) else Color(0xFF8E8E93),
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(
                    color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E5EA).copy(alpha = 0.7f),
                    thickness = 0.8.dp
                )

                // Action rows with clean outline icons and subtle dividers matching IMG_1188
                GlassPopupActionRow(
                    title = if (longPressedSong!!.isPinned) "Unpin from Top" else "Pin to Top",
                    icon = Icons.Outlined.PushPin,
                    isDark = isDark,
                    onClick = {
                        viewModel.updateSong(longPressedSong!!.copy(isPinned = !longPressedSong!!.isPinned))
                        longPressedSong = null
                    }
                )

                GlassPopupActionRow(
                    title = "Rename Track",
                    icon = Icons.Outlined.Edit,
                    isDark = isDark,
                    onClick = { showRename = true }
                )

                GlassPopupActionRow(
                    title = "Add to Mood / Playlist",
                    icon = Icons.Outlined.PlaylistAdd,
                    isDark = isDark,
                    onClick = { showMoodSelect = true }
                )

                GlassPopupActionRow(
                    title = if (longPressedSong!!.isFavorite) "Remove from Favorites" else "Add to Favorites",
                    icon = if (longPressedSong!!.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    isDark = isDark,
                    tint = if (longPressedSong!!.isFavorite) Color(0xFFFF2D55) else null,
                    onClick = {
                        viewModel.updateSong(longPressedSong!!.copy(isFavorite = !longPressedSong!!.isFavorite))
                        longPressedSong = null
                    }
                )

                GlassPopupActionRow(
                    title = "Delete Track",
                    icon = Icons.Outlined.Delete,
                    isDark = isDark,
                    tint = Color(0xFFFF3B30),
                    onClick = {
                        viewModel.deleteSong(longPressedSong!!)
                        longPressedSong = null
                    }
                )

                val currentContext = LocalContext.current
                GlassPopupActionRow(
                    title = "Delete from Device",
                    icon = Icons.Outlined.DeleteForever,
                    isDark = isDark,
                    tint = Color(0xFFFF3B30),
                    showDivider = false,
                    onClick = {
                        viewModel.deleteSongFromDevice(currentContext, longPressedSong!!)
                        longPressedSong = null
                    }
                )
            }
        }
    }

    if (songs.isEmpty()) {
        if (headerContent != null) {
            Column(modifier = Modifier.fillMaxSize()) {
                headerContent()
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "Nothing here yet",
                        color = if (isDark) Color.White.copy(alpha = 0.6f) else TextGrey,
                        fontSize = 17.sp
                    )
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Nothing here yet",
                    color = if (isDark) Color.White.copy(alpha = 0.6f) else TextGrey,
                    fontSize = 17.sp
                )
            }
        }
    } else {
        // [2] Performance: Ultra-smooth scrolling with zero lag (no animateContentSize, efficient click handler)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
        ) {
            if (headerContent != null) {
                item(key = "header_actions", contentType = { "header" }) {
                    headerContent()
                }
            }
            itemsIndexed(songs, key = { _, s -> s.id }, contentType = { _, _ -> "song" }) { index, song ->
                val isSelected = currentSong?.id == song.id
                val isThisPlaying = isSelected && isPlaying

                val isPalPal = song.title.trim() == "Pal Pal"

                SongItemRow(
                    song = song,
                    index = index,
                    isSelected = isSelected,
                    isThisPlaying = isThisPlaying,
                    isPremium = isPalPal,
                    primaryColor = viewModel.primaryColor,
                    isDark = isDark,
                    themeId = viewModel.currentThemeId,
                    onClick = { AudioController.playSong(song, songs) },
                    onLongClick = { longPressedSong = song },
                    onOptionsClick = { longPressedSong = song }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongItemRow(
    song: SongEntity,
    index: Int,
    isSelected: Boolean,
    isThisPlaying: Boolean,
    isPremium: Boolean = false,
    primaryColor: Color,
    isDark: Boolean,
    themeId: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOptionsClick: () -> Unit
) {
    var albumArt by remember(song.uriString) { mutableStateOf<ImageBitmap?>(null) }
    val context = LocalContext.current
    LaunchedEffect(song.uriString) { albumArt = ArtCache.get(context, song.uriString) }

    // Frosted Glass Card Styling (IMG_1189, IMG_1190)
    val cardShape = remember { RoundedCornerShape(18.dp) }
    
    val premiumBorderColor = Color(0xFFFFD700)
    
    val cardBg by remember(isSelected, isDark, themeId, primaryColor, isPremium) {
        derivedStateOf {
            if (isSelected) {
                primaryColor.copy(alpha = if (isDark) 0.22f else 0.14f)
            } else {
                if (isPremium) {
                    if (isDark) Color(0xFF2C2514).copy(alpha = 0.85f) else Color(0xFFFFF8E1).copy(alpha = 0.90f)
                } else if (isDark) {
                    when (themeId) {
                        "ios_vision" -> Color(0xFF1C1C1E).copy(alpha = 0.40f)
                        "rose_blossom" -> Color(0xFF2E151A).copy(alpha = 0.80f)
                        "sunset_horizon" -> Color(0xFF2C151B).copy(alpha = 0.80f)
                        "midnight_aurora" -> Color(0xFF0C2428).copy(alpha = 0.80f)
                        else -> Color(0xFF1B1D26).copy(alpha = 0.78f)
                    }
                } else {
                    when (themeId) {
                        "ios_vision" -> Color.White.copy(alpha = 0.45f)
                        "rose_blossom" -> Color(0xFFFFF0F2).copy(alpha = 0.85f)
                        "sunset_horizon" -> Color(0xFFFFF1EB).copy(alpha = 0.85f)
                        "midnight_aurora" -> Color(0xFFE0F7FA).copy(alpha = 0.85f)
                        else -> Color.White.copy(alpha = 0.85f)
                    }
                }
            }
        }
    }
    val cardBorderColor by remember(isSelected, isDark, themeId, primaryColor, isPremium) {
        derivedStateOf {
            if (isSelected) {
                primaryColor.copy(alpha = 0.65f)
            } else {
                if (isPremium) {
                    premiumBorderColor.copy(alpha = 0.5f)
                } else if (isDark) {
                    when (themeId) {
                        "ios_vision" -> Color.White.copy(alpha = 0.20f)
                        "rose_blossom" -> Color(0xFFFF2D55).copy(alpha = 0.20f)
                        "sunset_horizon" -> Color(0xFFFF5E62).copy(alpha = 0.20f)
                        "midnight_aurora" -> Color(0xFF00B4D8).copy(alpha = 0.20f)
                        else -> Color.White.copy(alpha = 0.12f)
                    }
                } else {
                    when (themeId) {
                        "ios_vision" -> Color.White.copy(alpha = 0.60f)
                        "rose_blossom" -> Color(0xFFFF2D55).copy(alpha = 0.15f)
                        "sunset_horizon" -> Color(0xFFFF5E62).copy(alpha = 0.15f)
                        "midnight_aurora" -> Color(0xFF00B4D8).copy(alpha = 0.15f)
                        else -> Color.White.copy(alpha = 0.95f)
                    }
                }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .shadow(
                elevation = if (isSelected || isPremium) 6.dp else 2.dp,
                shape = cardShape,
                ambientColor = if (isPremium) Color(0xFFFFD700) else (if (isDark) Color.Black else Color(0x18000000)),
                spotColor = if (isPremium) Color(0xFFFFD700) else (if (isDark) Color.Black else Color(0x25000000))
            )
            .clip(cardShape)
            .background(cardBg)
            .then(if (isPremium) Modifier.goldenShine() else Modifier)
            .border(if (isPremium) 1.8.dp else 1.2.dp, if (isPremium) premiumBorderColor else cardBorderColor, cardShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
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
                val badgeBg = if (isDark) Color(0xFF282B38) else primaryColor.copy(alpha = 0.12f)
                val badgeText = if (isDark) Color.White else primaryColor
                val displayNum = if (song.id in 1..999) "${song.id}" else "${index + 1}"

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(badgeBg, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (song.isPinned) {
                        Icon(Icons.Filled.PushPin, contentDescription = null, tint = badgeText, modifier = Modifier.size(16.dp))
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
            color = if (isSelected) primaryColor else (if (isDark) Color(0xFFF2F4F8) else Color(0xFF1C1C1E)),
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
                tint = Color(0xFFFF2D55),
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        // 3-dots Glass Options Button
        GlassCircleButton(
            icon = Icons.Filled.MoreVert,
            contentDescription = "Options",
            onClick = onOptionsClick,
            size = 32.dp,
            iconSize = 18.dp,
            tint = if (isDark) Color(0xFF8E92A2) else Color(0xFF8E8E93),
            glassColor = Color.Transparent,
            borderColor = Color.Transparent
        )
    }
}

@Composable
fun SleepTimerBadge(
    minutesLeft: Int,
    isDark: Boolean,
    isFullScreen: Boolean = false,
    onClick: () -> Unit = {}
) {
    if (minutesLeft <= 0) return
    
    val badgeColor = if (isFullScreen) Color.White.copy(alpha = 0.2f) else (if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f))
    val textColor = if (isFullScreen) Color.White else (if (isDark) Color.White.copy(alpha = 0.8f) else Color.Black.copy(alpha = 0.7f))

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(badgeColor)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Filled.Timer,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "${minutesLeft}m",
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun LyricsView(
    viewModel: MusicViewModel,
    song: SongEntity,
    currentPosition: Int,
    onClose: () -> Unit
) {
    val isDark = viewModel.isDarkMode
    val textColor = if (isDark) Color.White else Color(0xFF1C1C1E)
    
    // Mock lyrics for demonstration if empty
    val rawLyrics = song.lyrics ?: """
        [00:00.00] Nexo Music - High Fidelity Audio
        [00:05.00] Enjoy the seamless glass experience
        [00:10.00] Optimized for performance and style
        [00:15.00] Smart auto-scrolling lyrics
        [00:20.00] Connected to your local library
        [00:25.00] Perfect sound with 10-band EQ
        [00:30.00] Keep the rhythm flowing
        [00:35.00] Nexo Audio - Your Sound, Your Way
        [00:40.00] Feel the beat, see the words
        [00:45.00] Crystal clear quality
        [00:50.00] End of the preview
    """.trimIndent()

    val parsedLyrics = remember(rawLyrics) {
        rawLyrics.lines().mapNotNull { line ->
            val match = Regex("""\[(\d{2}):(\d{2})\.(\d{2})\](.*)""").find(line)
            if (match != null) {
                val min = match.groupValues[1].toInt()
                val sec = match.groupValues[2].toInt()
                val ms = match.groupValues[3].toInt() * 10
                val time = (min * 60 + sec) * 1000 + ms
                val text = match.groupValues[4].trim()
                time to text
            } else null
        }
    }

    val activeIndex by remember(currentPosition) {
        derivedStateOf {
            val idx = parsedLyrics.indexOfLast { it.first <= currentPosition }
            if (idx == -1) 0 else idx
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex) {
        if (parsedLyrics.isNotEmpty()) {
            listState.animateScrollToItem(max(0, activeIndex - 3))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Lyrics", color = textColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = textColor)
            }
        }
        
        Spacer(modifier = Modifier.height(20.dp))
        
        if (parsedLyrics.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("No lyrics available for this track", color = textColor.copy(alpha = 0.6f))
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 100.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                itemsIndexed(parsedLyrics) { index, (time, text) ->
                    val isActive = index == activeIndex
                    Text(
                        text = text,
                        color = if (isActive) viewModel.primaryColor else textColor.copy(alpha = 0.4f),
                        fontSize = if (isActive) 24.sp else 18.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                            .animateContentSize()
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerProgressSlider(
    isDark: Boolean,
    primaryColor: Color,
    isFullScreen: Boolean = false
) {
    val currentPosition by AudioController.currentPosition.collectAsState()
    val duration by AudioController.duration.collectAsState()
    
    val timeColor = if (isFullScreen) Color.White.copy(alpha = 0.8f) else (if (isDark) Color(0xFFD1D5DB) else Color(0xFF4B5563))

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            formatTime(currentPosition),
            color = timeColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.width(8.dp))
        Slider(
            value = currentPosition.toFloat(),
            onValueChange = { AudioController.seekTo(it.toInt()) },
            valueRange = 0f..max(1f, duration.toFloat()),
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = if (isFullScreen) Color.White else primaryColor,
                activeTrackColor = if (isFullScreen) Color.White else primaryColor,
                inactiveTrackColor = if (isFullScreen) Color.White.copy(alpha = 0.3f) else (if (isDark) Color.White.copy(alpha = 0.25f) else Color(0xFFD1D5DB))
            )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            formatTime(duration),
            color = timeColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun Modifier.goldenShine(
    durationMillis: Int = 2500
): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "golden_shine")
    val translateAnim by transition.animateFloat(
        initialValue = -1200f,
        targetValue = 1400f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "golden_shine_offset"
    )
    
    val pulseAnim by transition.animateFloat(
        initialValue = 0.99f,
        targetValue = 1.01f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "golden_pulse"
    )

    val goldColor = Color(0xFFFFD700)
    val lightGold = Color(0xFFFFFACD)

    val shineBrush = Brush.linearGradient(
        colors = listOf(
            goldColor.copy(alpha = 0.0f),
            goldColor.copy(alpha = 0.4f),
            lightGold.copy(alpha = 0.8f),
            goldColor.copy(alpha = 0.4f),
            goldColor.copy(alpha = 0.0f),
        ),
        start = Offset(translateAnim, translateAnim),
        end = Offset(translateAnim + 500f, translateAnim + 500f)
    )

    this.graphicsLayer {
        scaleX = pulseAnim
        scaleY = pulseAnim
    }.drawBehind {
        drawRoundRect(
            brush = shineBrush,
            size = size,
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
        )
        // Static golden glow border
        drawRoundRect(
            color = goldColor.copy(alpha = 0.15f),
            size = size,
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
            style = Stroke(width = 4.dp.toPx())
        )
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
    val localRotatingAngle = rememberRotatingAngle(isPlaying = isPlaying, speedDegreesPerSec = 40f)
    val currentSong by AudioController.currentSong.collectAsState()
    val duration by AudioController.duration.collectAsState()
    val currentPosition by AudioController.currentPosition.collectAsState()
    val repeatMode by AudioController.repeatMode.collectAsState()
    val volume by AudioController.volume.collectAsState()
    val playbackSpeed by AudioController.playbackSpeed.collectAsState()
    val playbackPitch by AudioController.playbackPitch.collectAsState()
    
    // Note: currentPosition collection moved to PlayerProgressSlider to optimize recomposition

    var showVolumeSettings by remember { mutableStateOf(false) }
    var showTrimSettings by remember { mutableStateOf(false) }
    var showSpeedSettings by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var showEqualizerDialog by remember { mutableStateOf(false) }
    
    val dialogTextColor by remember(theme.isGradient, viewModel.isDarkMode) {
        derivedStateOf { if (theme.isGradient) Color.White else (if (viewModel.isDarkMode) TextLight else TextDark) }
    }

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
                    .graphicsLayer { rotationZ = localRotatingAngle }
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
                            Icons.Filled.MusicNote,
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
                if (showLyrics && currentSong != null) {
                    Box(modifier = Modifier.height(300.dp)) {
                        LyricsView(
                            viewModel = viewModel,
                            song = currentSong!!,
                            currentPosition = currentPosition,
                            onClose = { showLyrics = false }
                        )
                    }
                } else {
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
                }
                
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showLyrics = !showLyrics }) {
                        Icon(Icons.Filled.Lyrics, contentDescription = "Lyrics", tint = if (showLyrics) viewModel.primaryColor else Color.White)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    IconButton(onClick = { showEqualizerDialog = true }) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = "Equalizer", tint = Color.White)
                    }
                }

                if (viewModel.sleepTimerLeft > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    SleepTimerBadge(
                        minutesLeft = viewModel.sleepTimerLeft,
                        isDark = viewModel.isDarkMode,
                        isFullScreen = true
                    )
                }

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

            // 4. Progress Seek Bar & Timers (Optimized recomposition)
            PlayerProgressSlider(isDark = viewModel.isDarkMode, primaryColor = viewModel.primaryColor, isFullScreen = true)

            // 5. Main Playback Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // ... rest of playback controls ...
                val isFullModeActive = repeatMode != RepeatMode.ALL
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(
                            elevation = 4.dp,
                            shape = CircleShape,
                            ambientColor = Color(0x35000000),
                            spotColor = Color(0x45000000)
                        )
                        .clip(CircleShape)
                        .background(
                            if (isFullModeActive) viewModel.primaryColor.copy(alpha = 0.30f)
                            else Color.White.copy(alpha = 0.15f)
                        )
                        .border(
                            1.2.dp,
                            if (isFullModeActive) viewModel.primaryColor else Color.White.copy(alpha = 0.35f),
                            CircleShape
                        )
                        .clickable { AudioController.toggleRepeat(); viewModel.savePrefs() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (repeatMode) {
                            RepeatMode.ALL -> Icons.Filled.Repeat
                            RepeatMode.ONE -> Icons.Filled.RepeatOne
                            RepeatMode.SHUFFLE -> Icons.Filled.Shuffle
                        },
                        contentDescription = "Repeat: ${repeatMode.name}",
                        tint = if (isFullModeActive) viewModel.primaryColor else Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(onClick = { AudioController.playPrevious() }) {
                    Icon(
                        Icons.Filled.SkipPrevious,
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
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                IconButton(onClick = { AudioController.playNext() }) {
                    Icon(
                        Icons.Filled.SkipNext,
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
                        Icons.Filled.ContentCut,
                        contentDescription = "Trim",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp).clickable { showTrimSettings = true }
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(
                        Icons.Filled.Remove,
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
                        Icons.Filled.Add,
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
    val repeatMode by AudioController.repeatMode.collectAsState()
    val volume by AudioController.volume.collectAsState()
    val playbackSpeed by AudioController.playbackSpeed.collectAsState()
    
    // Note: currentPosition and duration moved to PlayerProgressSlider to optimize recomposition

    var showVolumeSettings by remember { mutableStateOf(false) }
    var showSpeedSettings by remember { mutableStateOf(false) }
    val dialogTextColor by remember(theme.isGradient, viewModel.isDarkMode) {
        derivedStateOf { if (theme.isGradient) Color.White else (if (viewModel.isDarkMode) TextLight else TextDark) }
    }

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
        modifier = Modifier.fillMaxWidth()
    ) {
        // FLOW BAAR: Elevated with prominent shadow, background extends completely to bottom
        val isDark = viewModel.isDarkMode
        val themeId = viewModel.currentThemeId
        val playerBg = if (isDark) {
            when (themeId) {
                "ios_vision" -> Color(0xFF1C1C1E).copy(alpha = 0.60f)
                "rose_blossom" -> Color(0xFF2E151A)
                "sunset_horizon" -> Color(0xFF231123)
                "midnight_aurora" -> Color(0xFF071B1E)
                else -> Color(0xFF1B1D27)
            }
        } else {
            when (themeId) {
                "ios_vision" -> Color.White.copy(alpha = 0.50f)
                "rose_blossom" -> Color(0xFFFFF2F4)
                "sunset_horizon" -> Color(0xFFFFF1EE)
                "midnight_aurora" -> Color(0xFFE6F9FC)
                else -> Color.White
            }
        }
        val playerBorder = if (isDark) {
            theme.primaryColor.copy(alpha = 0.20f)
        } else {
            theme.primaryColor.copy(alpha = 0.15f)
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    ambientColor = if (isDark) Color.Black else Color(0x35000000),
                    spotColor = if (isDark) Color.Black else Color(0x45000000)
                )
                .clickable(enabled = currentSong != null) { viewModel.showFullScreenPlayer = true },
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            color = playerBg,
            border = BorderStroke(1.dp, playerBorder),
            shadowElevation = 16.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(playerBg)
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Playback Buttons with shadows and high contrast
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Symmetrical Left section (Width 84.dp) to guarantee centered Play/Pause
                        Box(
                            modifier = Modifier.width(84.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            // One, Shuffle, All Repeat Mode Button with polished UI and drop shadow
                            val pair = when (repeatMode) {
                                RepeatMode.ALL -> Pair(Icons.Filled.Repeat, "All")
                                RepeatMode.ONE -> Pair(Icons.Filled.RepeatOne, "One")
                                RepeatMode.SHUFFLE -> Pair(Icons.Filled.Shuffle, "Shuffle")
                            }
                            val modeIcon = pair.first
                            val modeLabel = pair.second
                            val isModeActive = repeatMode != RepeatMode.ALL
                            val modeTintColor = if (isModeActive) {
                                viewModel.primaryColor
                            } else {
                                if (isDark) Color.White else Color(0xFF1C1C1E)
                            }
                            val modeBgColor = if (isModeActive) {
                                viewModel.primaryColor.copy(alpha = if (isDark) 0.22f else 0.14f)
                            } else {
                                if (isDark) Color(0xFF262938).copy(alpha = 0.90f) else Color(0xFFF3F4F8)
                            }
                            val modeBorderColor = if (isModeActive) {
                                viewModel.primaryColor.copy(alpha = 0.80f)
                            } else {
                                if (isDark) Color.White.copy(alpha = 0.18f) else Color(0xFFD6D8E1)
                            }

                            Surface(
                                onClick = { AudioController.toggleRepeat(); viewModel.savePrefs() },
                                shape = RoundedCornerShape(16.dp),
                                color = modeBgColor,
                                border = BorderStroke(1.2.dp, modeBorderColor),
                                modifier = Modifier
                                    .height(34.dp)
                                    .widthIn(min = 76.dp)
                                    .shadow(
                                        elevation = 4.dp,
                                        shape = RoundedCornerShape(16.dp),
                                        ambientColor = if (isDark) Color.Black else Color(0x30000000),
                                        spotColor = if (isDark) Color.Black else Color(0x40000000)
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = modeIcon,
                                        contentDescription = "Repeat Mode: $modeLabel",
                                        tint = modeTintColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = modeLabel,
                                        color = modeTintColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { AudioController.playPrevious() },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.Filled.SkipPrevious,
                                contentDescription = "Previous",
                                tint = if (isDark) Color.White else Color(0xFF1C1C1E),
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        // Symmetrical Play/Pause button in absolute visual center
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .shadow(
                                    elevation = 6.dp,
                                    shape = CircleShape,
                                    ambientColor = Color(0x35000000),
                                    spotColor = Color(0x45000000)
                                )
                                .clip(CircleShape)
                                .background(viewModel.primaryColor)
                                .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                .clickable { AudioController.togglePlayPause() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        IconButton(
                            onClick = { AudioController.playNext() },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.Filled.SkipNext,
                                contentDescription = "Next",
                                tint = if (isDark) Color.White else Color(0xFF1C1C1E),
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        // Symmetrical Right section (Width 84.dp) to guarantee centered Play/Pause
                        Box(
                            modifier = Modifier.width(84.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            IconButton(
                                onClick = { showSpeedSettings = true },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Apps,
                                    contentDescription = "Speed",
                                    tint = if (isDark) Color.White else Color(0xFF1C1C1E),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Volume Controls with high contrast and smooth slider
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = "Settings",
                            tint = if (isDark) Color(0xFF989AA6) else Color(0xFF6C6C70),
                            modifier = Modifier.size(20.dp).clickable { showVolumeSettings = true }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(
                            Icons.Filled.Remove,
                            contentDescription = "Volume Down",
                            tint = viewModel.primaryColor,
                            modifier = Modifier.size(20.dp).clickable {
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
                                thumbColor = viewModel.primaryColor,
                                activeTrackColor = viewModel.primaryColor,
                                inactiveTrackColor = if (isDark) Color.White.copy(alpha = 0.25f) else Color(0xFFD1D5DB)
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = "Volume Up",
                            tint = viewModel.primaryColor,
                            modifier = Modifier.size(20.dp).clickable {
                                AudioController.updateVolume(min(1f, volume + viewModel.volumeStep))
                                viewModel.savePrefs()
                            }
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "${(volume * 100).toInt()}%",
                            color = if (isDark) Color.White else Color(0xFF1C1C1E),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.width(36.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ButtonSelectionBubbleSegmentedControl(
    selectedTab: Int,
    pagerState: PagerState,
    onTabSelected: (Int) -> Unit,
    primaryColor: Color,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("button_selection_bubble_container"),
        contentAlignment = Alignment.Center
    ) {
        val outerPadding = 4.dp
        val availableWidth = maxWidth - (outerPadding * 2)
        val tabWidth = availableWidth / 3
        val tabWidthPx = with(density) { tabWidth.toPx() }

        var isDragging by remember { mutableStateOf(false) }
        var dragOffsetFraction by remember { mutableFloatStateOf(selectedTab.toFloat()) }

        LaunchedEffect(pagerState.currentPage, pagerState.currentPageOffsetFraction, isDragging) {
            if (!isDragging) {
                dragOffsetFraction = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 2f)
            }
        }

        val currentPosition = if (isDragging) {
            dragOffsetFraction.coerceIn(0f, 2f)
        } else {
            (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 2f)
        }

        val bubbleOffset = tabWidth * currentPosition

        val containerBg = if (isDarkMode) Color(0xFF1C1E29).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.85f)
        val containerBorder = if (isDarkMode) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.95f)

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = containerBg,
            border = BorderStroke(1.dp, containerBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .shadow(
                    elevation = 4.dp,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = Color(0x18000000),
                    spotColor = Color(0x25000000)
                )
                .pointerInput(tabWidthPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val totalW = size.width.toFloat()
                        val segW = totalW / 3f
                        var isDrag = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (!isDrag) {
                                    val tappedIndex = (change.position.x / segW).toInt().coerceIn(0, 2)
                                    onTabSelected(tappedIndex)
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(tappedIndex)
                                    }
                                } else {
                                    val finalIndex = dragOffsetFraction.roundToInt().coerceIn(0, 2)
                                    isDragging = false
                                    onTabSelected(finalIndex)
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(finalIndex)
                                    }
                                }
                                change.consume()
                                break
                            }

                            val diff = kotlin.math.abs(change.position.x - down.position.x)
                            if (diff > 8f) {
                                isDrag = true
                                isDragging = true
                                val fraction = (change.position.x / segW - 0.5f).coerceIn(0f, 2f)
                                dragOffsetFraction = fraction
                                change.consume()
                            }
                        }
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(outerPadding)
            ) {
                Box(
                    modifier = Modifier
                        .offset(x = bubbleOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .shadow(
                            elevation = 4.dp,
                            shape = RoundedCornerShape(12.dp),
                            ambientColor = Color(0x35000000),
                            spotColor = Color(0x45000000)
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .background(primaryColor)
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.35f),
                            RoundedCornerShape(12.dp)
                        )
                        .testTag("button_selection_bubble")
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabs = listOf("Library", "Moods", "Convert")
                    tabs.forEachIndexed { index, title ->
                        val distanceToBubble = kotlin.math.abs(currentPosition - index)
                        val isBubbleNear = distanceToBubble < 0.5f

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("tab_${title.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                color = if (isBubbleNear) {
                                    Color.White
                                } else {
                                    if (isDarkMode) Color(0xFF989AA6) else Color(0xFF6C6C70)
                                },
                                fontWeight = if (isBubbleNear) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FullScreenMoodDetail(
    viewModel: MusicViewModel,
    mood: MoodEntity,
    theme: NexoTheme,
    surfaceColor: Color,
    textColor: Color,
    onClose: () -> Unit,
    sharedDiscAngle: Float = 0f
) {
    BackHandler { onClose() }
    val isDark = viewModel.isDarkMode
    var moodSongs by remember { mutableStateOf(emptyList<SongEntity>()) }
    LaunchedEffect(mood.id, viewModel.allSongs) {
        moodSongs = viewModel.getSongsForMoodSync(mood.id)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AnimatedVisibility(
                visible = AudioController.currentSong.collectAsState().value != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                BottomPlayer(viewModel, theme, surfaceColor, textColor)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(26.dp),
                        ambientColor = if (isDark) Color.Black else Color(0x22000000),
                        spotColor = if (isDark) Color.Black else Color(0x30000000)
                    ),
                shape = RoundedCornerShape(26.dp),
                color = if (isDark) Color(0xFF1B1D28).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.95f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassCircleButton(
                        icon = Icons.Filled.ChevronLeft,
                        contentDescription = "Back",
                        onClick = onClose,
                        glassColor = if (isDark) Color(0xFF282B3A).copy(alpha = 0.85f) else Color(0xFFF3F4F8),
                        borderColor = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White,
                        tint = textColor,
                        size = 40.dp,
                        iconSize = 22.dp,
                        shadowElevation = 2.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        mood.name,
                        color = textColor,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (moodSongs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No songs in this mood yet.\nLong-press any song in Library to add it here!",
                        color = if (isDark) Color.White.copy(alpha = 0.7f) else TextGrey,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(32.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    SongList(viewModel, moodSongs, surfaceColor, textColor)
                }
            }
        }
    }
}
