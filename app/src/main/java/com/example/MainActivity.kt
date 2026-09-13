package com.example

import android.Manifest
import android.annotation.SuppressLint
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
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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

// --- Colors & Enums ---
val RedPrimary = Color(0xFFF8465B)
val BgLight = Color(0xFFFFFFFF)
val BgDark = Color(0xFF121212)
val SurfaceLight = Color(0xFFF7F7F7)
val SurfaceDarker = Color(0xFF1E1E1E)
val TextDark = Color(0xFF333333)
val TextLight = Color(0xFFEEEEEE)
val TextGrey = Color(0xFF888888)

val ThemeColors = listOf(RedPrimary, Color(0xFF3B82F6), Color(0xFF10B981), Color(0xFF8B5CF6), Color(0xFFF59E0B))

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
                    playbackParams = playbackParams.setSpeed(playbackSpeed.value)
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
                try { if (it.isPlaying) it.playbackParams = it.playbackParams.setSpeed(speed) } catch (e: Exception) {}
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
    var isSyncing by mutableStateOf(false)
    var sleepTimerLeft by mutableStateOf(0)
    private var sleepTimerJob: Job? = null
    
    init {
        AudioController.initContext(application)
        
        // Load Prefs
        isDarkMode = prefs.getBoolean("dark_mode", false) // Red & White default
        AudioController.volume.value = prefs.getFloat("volume", 1.0f) // 100% default
        volumeStep = prefs.getFloat("volume_step", 0.05f)
        AudioController.playbackSpeed.value = prefs.getFloat("speed", 1.0f)
        selectedTab = prefs.getInt("selected_tab", 0)
        AudioController.repeatMode.value = RepeatMode.valueOf(prefs.getString("repeat_mode", RepeatMode.ALL.name) ?: RepeatMode.ALL.name)
        val colorInt = prefs.getInt("primary_color_argb", ThemeColors[0].toArgb())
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
        viewModelScope.launch { dao.getAllMoods().collect { moods = it } }
    }

    fun savePrefs() {
        prefs.edit().apply {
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
fun GlassDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier.fillMaxSize().clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onDismiss() }.background(Color.Black.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(0.85f).clip(RoundedCornerShape(32.dp)).background(Color.White.copy(alpha = 0.2f)).clickable(enabled = false) {}.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, content = content
            )
        }
    }
}

@Composable
fun NexoMusicApp(viewModel: MusicViewModel = viewModel()) {
    val context = LocalContext.current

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

    val bgColor = if (viewModel.isDarkMode) BgDark else BgLight
    val surfaceColor = if (viewModel.isDarkMode) SurfaceDarker else SurfaceLight
    val textColor = if (viewModel.isDarkMode) TextLight else TextDark
    val dividerColor = if (viewModel.isDarkMode) Color(0xFF333333) else Color(0xFFF0F0F0)

    var showGlobalSettings by remember { mutableStateOf(false) }

    if (showGlobalSettings) {
        GlassDialog(onDismiss = { showGlobalSettings = false }) {
            Text("Settings", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Dark Mode", color = Color.White, fontSize = 16.sp)
                Switch(checked = viewModel.isDarkMode, onCheckedChange = { viewModel.toggleDarkMode() }, colors = SwitchDefaults.colors(checkedThumbColor = viewModel.primaryColor, checkedTrackColor = viewModel.primaryColor.copy(alpha=0.5f)))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text("App Theme", color = Color.White, fontSize = 16.sp, modifier = Modifier.align(Alignment.Start))
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                ThemeColors.forEach { color ->
                    Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(color).clickable { viewModel.setThemeColor(color) }
                        .then(if (viewModel.primaryColor == color) Modifier.background(Color.White.copy(alpha=0.4f), CircleShape) else Modifier))
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text("Sleep Timer: ${if(viewModel.sleepTimerLeft > 0) "${viewModel.sleepTimerLeft} mins left" else "Off"}", color = Color.White, fontSize = 16.sp, modifier = Modifier.align(Alignment.Start))
            var timerSlider by remember { mutableStateOf(viewModel.sleepTimerLeft.toFloat()) }
            Slider(value = timerSlider, onValueChange = { timerSlider = it }, valueRange = 0f..120f, colors = SliderDefaults.colors(thumbColor = viewModel.primaryColor, activeTrackColor = viewModel.primaryColor))
            Text("${timerSlider.toInt()} Mins", color = Color.White)
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { viewModel.startSleepTimer(timerSlider.toInt()); showGlobalSettings = false }, colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)) { Text("Apply & Close") }
        }
    }

    if (viewModel.showFavoritesPage) {
        BackHandler { viewModel.showFavoritesPage = false }
        Scaffold(
            containerColor = bgColor,
            topBar = {
                Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = textColor, modifier = Modifier.size(28.dp).clickable { viewModel.showFavoritesPage = false })
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Favorites", color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            },
            bottomBar = { BottomPlayer(viewModel, surfaceColor, textColor) }
        ) { padding ->
            Box(modifier = Modifier.padding(padding)) {
                SongList(viewModel, viewModel.allSongs.filter { it.isFavorite }, surfaceColor, textColor)
            }
        }
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = bgColor,
        bottomBar = { BottomPlayer(viewModel, surfaceColor, textColor) }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            // Top Bar
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Favorite, contentDescription = "Favorites",
                    tint = viewModel.primaryColor,
                    modifier = Modifier.size(28.dp).clickable { viewModel.showFavoritesPage = true }
                )
                Spacer(modifier = Modifier.width(16.dp))
                BasicTextField(
                    value = viewModel.searchQuery,
                    onValueChange = { viewModel.searchQuery = it },
                    modifier = Modifier
                        .weight(1f)
                        .drawBehind { // Search Icon Underline
                            val stroke = 1.dp.toPx()
                            val y = size.height - stroke / 2
                            drawLine(TextGrey.copy(alpha=0.3f), Offset(0f, y), Offset(size.width, y), stroke)
                        }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    textStyle = LocalTextStyle.current.copy(color = textColor, fontSize = 16.sp),
                    decorationBox = { innerTextField ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Search, contentDescription = "Search", tint = TextGrey, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            if (viewModel.searchQuery.isEmpty()) Text("Search...", color = TextGrey, fontSize = 16.sp)
                            innerTextField()
                        }
                    }
                )
                Spacer(modifier = Modifier.width(16.dp))
                IconButton(onClick = { showGlobalSettings = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Settings", tint = viewModel.primaryColor, modifier = Modifier.size(28.dp))
                }
            }

            // Tabs
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("Library", "Moods", "Convert").forEachIndexed { index, title ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { viewModel.setTab(index) }.padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = title, color = if (viewModel.selectedTab == index) viewModel.primaryColor else TextGrey,
                            fontWeight = if (viewModel.selectedTab == index) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.padding(vertical = 12.dp), fontSize = 16.sp
                        )
                        Box(modifier = Modifier.width(60.dp).height(3.dp).background(
                            color = if (viewModel.selectedTab == index) viewModel.primaryColor else Color.Transparent, shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                        ))
                    }
                }
            }
            HorizontalDivider(color = dividerColor, thickness = 1.dp)

            when (viewModel.selectedTab) {
                0 -> LibraryView(viewModel, surfaceColor, textColor, addMusicLauncher, ::requestPermissions)
                1 -> MoodsView(viewModel, surfaceColor, textColor)
                2 -> ConvertView(viewModel, surfaceColor, textColor, addVideoLauncher)
            }
        }
    }
}

@Composable
fun LibraryView(viewModel: MusicViewModel, surfaceColor: Color, textColor: Color, addMusicLauncher: androidx.activity.result.ActivityResultLauncher<String>, requestSync: () -> Unit) {
    val context = LocalContext.current
    val infiniteTransition = rememberInfiniteTransition()
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(1000, easing = LinearEasing))
    )

    var displayedSongs = viewModel.allSongs
    if (viewModel.searchQuery.isNotEmpty()) displayedSongs = displayedSongs.filter { it.title.contains(viewModel.searchQuery, true) }

    if (viewModel.allSongs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Sync, contentDescription = null, tint = viewModel.primaryColor, modifier = Modifier.size(64.dp).rotate(if(viewModel.isSyncing) rotation else 0f))
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.autoSync(context) },
                    colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor),
                    shape = RoundedCornerShape(32.dp),
                    contentPadding = PaddingValues(horizontal = 32.dp, vertical = 16.dp)
                ) { Text("Sync Music Now", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
            }
        }
    } else {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = { addMusicLauncher.launch("audio/*") },
                colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
            ) { Text("+ Add Music", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
            Spacer(modifier = Modifier.width(16.dp))
            Box(
                modifier = Modifier.size(48.dp).background(viewModel.primaryColor.copy(alpha = 0.1f), CircleShape).clickable { viewModel.autoSync(context) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Sync, contentDescription = "Sync", tint = viewModel.primaryColor, modifier = Modifier.size(24.dp).rotate(if(viewModel.isSyncing) rotation else 0f))
            }
        }
        SongList(viewModel, displayedSongs, surfaceColor, textColor)
    }
}

@Composable
fun MoodsView(viewModel: MusicViewModel, surfaceColor: Color, textColor: Color) {
    var showAddMood by remember { mutableStateOf(false) }
    var selectedMood by remember { mutableStateOf<MoodEntity?>(null) }
    var moodToEdit by remember { mutableStateOf<MoodEntity?>(null) }
    
    if (showAddMood) {
        var newMoodName by remember { mutableStateOf("") }
        GlassDialog(onDismiss = { showAddMood = false }) {
            Text("Create New Mood", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(value = newMoodName, onValueChange = { newMoodName = it }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = viewModel.primaryColor, unfocusedBorderColor = Color.White, focusedTextColor = Color.White))
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { viewModel.addMood(newMoodName); showAddMood = false }, colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)) { Text("Create") }
        }
    }

    if (moodToEdit != null) {
        var editName by remember { mutableStateOf(moodToEdit!!.name) }
        GlassDialog(onDismiss = { moodToEdit = null }) {
            Text("Edit Mood", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(value = editName, onValueChange = { editName = it }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = viewModel.primaryColor, unfocusedBorderColor = Color.White, focusedTextColor = Color.White))
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { viewModel.deleteMood(moodToEdit!!); moodToEdit = null; selectedMood = null }, colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) { Text("Delete") }
                Button(onClick = { viewModel.updateMood(moodToEdit!!.copy(name = editName)); moodToEdit = null }, colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)) { Text("Save") }
            }
        }
    }

    if (selectedMood != null) {
        var moodSongs by remember { mutableStateOf(emptyList<SongEntity>()) }
        LaunchedEffect(selectedMood, viewModel.allSongs) { moodSongs = viewModel.getSongsForMoodSync(selectedMood!!.id) }
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = textColor, modifier = Modifier.clickable { selectedMood = null })
                Spacer(modifier = Modifier.width(16.dp))
                Text(selectedMood!!.name, color = textColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            SongList(viewModel, moodSongs, surfaceColor, textColor)
        }
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(contentPadding = PaddingValues(16.dp)) {
                itemsIndexed(viewModel.moods) { _, mood ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = { selectedMood = mood },
                                    onLongPress = { moodToEdit = mood }
                                )
                            },
                        colors = CardDefaults.cardColors(containerColor = surfaceColor),
                        shape = RoundedCornerShape(16.dp)
                    ) { Text(mood.name, color = textColor, modifier = Modifier.padding(24.dp), fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                }
            }
            FloatingActionButton(onClick = { showAddMood = true }, containerColor = viewModel.primaryColor, modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp)) {
                Icon(Icons.Default.Add, contentDescription = "Add Mood", tint = Color.White)
            }
        }
    }
}

@Composable
fun ConvertView(viewModel: MusicViewModel, surfaceColor: Color, textColor: Color, addVideoLauncher: androidx.activity.result.ActivityResultLauncher<String>) {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(modifier = Modifier.height(40.dp))
        Button(
            onClick = { addVideoLauncher.launch("video/*") },
            colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 16.dp)
        ) {
            Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Add Video (Convert to Audio)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text("Videos added will instantly play as audio tracks in your library.", color = TextGrey, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 32.dp))
    }
}

@Composable
fun SongList(viewModel: MusicViewModel, songs: List<SongEntity>, surfaceColor: Color, textColor: Color) {
    var longPressedSong by remember { mutableStateOf<SongEntity?>(null) }
    val currentSong by AudioController.currentSong.collectAsState()
    
    if (longPressedSong != null) {
        var showRename by remember { mutableStateOf(false) }
        var showMoodSelect by remember { mutableStateOf(false) }
        
        GlassDialog(onDismiss = { longPressedSong = null }) {
            if (showRename) {
                var newName by remember { mutableStateOf(longPressedSong!!.title) }
                Text("Rename", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(value = newName, onValueChange = { newName = it }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = viewModel.primaryColor, unfocusedBorderColor = Color.White, focusedTextColor = Color.White))
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { viewModel.updateSong(longPressedSong!!.copy(title = newName)); longPressedSong = null }, colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)) { Text("Save") }
            } else if (showMoodSelect) {
                Text("Add to Mood", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                    itemsIndexed(viewModel.moods) { _, mood ->
                        Text(text = mood.name, color = Color.White, fontSize = 16.sp, modifier = Modifier.fillMaxWidth().clickable { viewModel.addSongToMood(longPressedSong!!.id, mood.id); longPressedSong = null }.padding(16.dp))
                    }
                }
            } else {
                Text(longPressedSong!!.title, color = viewModel.primaryColor, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(16.dp))
                
                val options = listOf(
                    if (longPressedSong!!.isPinned) "Unpin" else "Pin",
                    "Rename", "Add to Mood",
                    if (longPressedSong!!.isFavorite) "Remove Favourite" else "Add to Favourite",
                    "Delete"
                )
                options.forEach { opt ->
                    Text(
                        text = opt, color = Color.White, fontSize = 16.sp,
                        modifier = Modifier.fillMaxWidth().clickable {
                            when (opt) {
                                "Pin", "Unpin" -> { viewModel.updateSong(longPressedSong!!.copy(isPinned = !longPressedSong!!.isPinned)); longPressedSong = null }
                                "Rename" -> showRename = true
                                "Add to Mood" -> showMoodSelect = true
                                "Add to Favourite", "Remove Favourite" -> { viewModel.updateSong(longPressedSong!!.copy(isFavorite = !longPressedSong!!.isFavorite)); longPressedSong = null }
                                "Delete" -> { viewModel.deleteSong(longPressedSong!!); longPressedSong = null }
                            }
                        }.padding(vertical = 12.dp)
                    )
                }
            }
        }
    }

    if (songs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Nothing here yet", color = TextGrey, fontSize = 18.sp) }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
            itemsIndexed(songs) { _, song ->
                val isSelected = currentSong?.id == song.id
                var albumArt by remember(song.uriString) { mutableStateOf<ImageBitmap?>(null) }
                val context = LocalContext.current
                LaunchedEffect(song.uriString) { albumArt = ArtCache.get(context, song.uriString) }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).background(if (isSelected) viewModel.primaryColor.copy(alpha = 0.1f) else surfaceColor, RoundedCornerShape(16.dp))
                        .pointerInput(Unit) { detectTapGestures(onLongPress = { longPressedSong = song }, onTap = { AudioController.playSong(song, songs) }) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (albumArt != null) {
                        Image(bitmap = albumArt!!, contentDescription = null, modifier = Modifier.size(40.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                    } else {
                        Box(modifier = Modifier.size(40.dp).background(viewModel.primaryColor, CircleShape), contentAlignment = Alignment.Center) {
                            if (song.isPinned) Icon(Icons.Default.PushPin, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            else Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(text = song.title, color = if (isSelected) viewModel.primaryColor else textColor, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (song.isFavorite) Icon(Icons.Filled.Favorite, contentDescription = null, tint = viewModel.primaryColor, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
fun BottomPlayer(viewModel: MusicViewModel, surfaceColor: Color, textColor: Color) {
    val isPlaying by AudioController.isPlaying.collectAsState()
    val currentSong by AudioController.currentSong.collectAsState()
    val currentPosition by AudioController.currentPosition.collectAsState()
    val duration by AudioController.duration.collectAsState()
    val repeatMode by AudioController.repeatMode.collectAsState()
    val volume by AudioController.volume.collectAsState()
    val playbackSpeed by AudioController.playbackSpeed.collectAsState()

    var showVolumeSettings by remember { mutableStateOf(false) }
    var showTrimSettings by remember { mutableStateOf(false) }
    var showSpeedSettings by remember { mutableStateOf(false) }

    if (showVolumeSettings) {
        GlassDialog(onDismiss = { showVolumeSettings = false }) {
            Text("Volume Step Setting", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Slider(value = viewModel.volumeStep, onValueChange = { viewModel.volumeStep = it; viewModel.savePrefs() }, valueRange = 0.01f..0.2f, colors = SliderDefaults.colors(thumbColor = viewModel.primaryColor, activeTrackColor = viewModel.primaryColor))
            Text("Step: ${(viewModel.volumeStep * 100).toInt()}%", color = Color.White)
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { showVolumeSettings = false }, colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)) { Text("Done") }
        }
    }

    if (showTrimSettings && currentSong != null) {
        var trimStart by remember { mutableStateOf(currentSong!!.trimStart.toFloat()) }
        var trimEnd by remember { mutableStateOf(if(currentSong!!.trimEnd > 0) currentSong!!.trimEnd.toFloat() else max(1f, duration.toFloat())) }
        GlassDialog(onDismiss = { showTrimSettings = false }) {
            Text("Trim Song (Select Part to Keep)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(16.dp))
            RangeSlider(
                value = trimStart..trimEnd, onValueChange = { range -> trimStart = range.start; trimEnd = range.endInclusive }, valueRange = 0f..max(1f, duration.toFloat()), colors = SliderDefaults.colors(thumbColor = viewModel.primaryColor, activeTrackColor = viewModel.primaryColor)
            )
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(formatTime(trimStart.toInt()), color = Color.White)
                Text(formatTime(trimEnd.toInt()), color = Color.White)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { viewModel.saveTrim(currentSong!!, trimStart.toInt(), trimEnd.toInt()); showTrimSettings = false }, colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)) { Text("Save Trim") }
        }
    }

    if (showSpeedSettings) {
        GlassDialog(onDismiss = { showSpeedSettings = false }) {
            Text("Playback Speed", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Slider(value = playbackSpeed, onValueChange = { AudioController.setSpeed(it); viewModel.savePrefs() }, valueRange = 0.5f..2.0f, colors = SliderDefaults.colors(thumbColor = viewModel.primaryColor, activeTrackColor = viewModel.primaryColor))
            Text("Speed: ${String.format("%.1fx", playbackSpeed)}", color = Color.White)
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { showSpeedSettings = false }, colors = ButtonDefaults.buttonColors(containerColor = viewModel.primaryColor)) { Text("Done") }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        color = surfaceColor, shadowElevation = 16.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding().padding(horizontal = 24.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                var albumArt by remember(currentSong?.uriString) { mutableStateOf<ImageBitmap?>(null) }
                val context = LocalContext.current
                LaunchedEffect(currentSong?.uriString) { currentSong?.uriString?.let { albumArt = ArtCache.get(context, it) } }
                
                if (albumArt != null) {
                    Image(bitmap = albumArt!!, contentDescription = null, modifier = Modifier.size(36.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                    Spacer(modifier = Modifier.width(12.dp))
                } else {
                    Icon(Icons.Default.ContentCut, contentDescription = "Trim", tint = if (currentSong != null) viewModel.primaryColor else TextGrey, modifier = Modifier.size(24.dp).clickable(enabled = currentSong != null) { showTrimSettings = true })
                    Spacer(modifier = Modifier.width(12.dp))
                }
                
                Text(
                    text = currentSong?.title ?: "No Song Selected", color = viewModel.primaryColor, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.size(36.dp)) 
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(formatTime(currentPosition), color = textColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.width(8.dp))
                Slider(
                    value = currentPosition.toFloat(), onValueChange = { AudioController.seekTo(it.toInt()) }, valueRange = 0f..max(1f, duration.toFloat()), modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = viewModel.primaryColor, activeTrackColor = viewModel.primaryColor, inactiveTrackColor = Color(0xFFE0E0E0))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(formatTime(duration), color = textColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton(
                    onClick = { AudioController.toggleRepeat(); viewModel.savePrefs() }, shape = RoundedCornerShape(50), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), border = BorderStroke(1.dp, TextGrey), modifier = Modifier.height(36.dp)
                ) { Text(repeatMode.name, color = TextGrey, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = textColor, modifier = Modifier.size(32.dp).clickable { AudioController.playPrevious() })
                Box(
                    modifier = Modifier.size(64.dp).background(viewModel.primaryColor, CircleShape).clickable { AudioController.togglePlayPause() },
                    contentAlignment = Alignment.Center
                ) { Icon(imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play/Pause", tint = Color.White, modifier = Modifier.size(36.dp)) }
                Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = textColor, modifier = Modifier.size(32.dp).clickable { AudioController.playNext() })
                Icon(Icons.Default.Apps, contentDescription = "Speed", tint = textColor, modifier = Modifier.size(28.dp).clickable { showSpeedSettings = true })
            }
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color(0xFFA0B2C6), modifier = Modifier.size(24.dp).clickable { showVolumeSettings = true })
                Spacer(modifier = Modifier.width(20.dp))
                Icon(Icons.Default.Remove, contentDescription = "Volume Down", tint = viewModel.primaryColor, modifier = Modifier.size(20.dp).clickable { AudioController.updateVolume(max(0f, volume - viewModel.volumeStep)); viewModel.savePrefs() })
                Spacer(modifier = Modifier.width(8.dp))
                Slider(
                    value = volume, onValueChange = { AudioController.updateVolume(it); viewModel.savePrefs() }, modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = viewModel.primaryColor, activeTrackColor = viewModel.primaryColor, inactiveTrackColor = Color(0xFFE0E0E0))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.Default.Add, contentDescription = "Volume Up", tint = viewModel.primaryColor, modifier = Modifier.size(20.dp).clickable { AudioController.updateVolume(min(1f, volume + viewModel.volumeStep)); viewModel.savePrefs() })
                Spacer(modifier = Modifier.width(16.dp))
                Text("${(volume * 100).toInt()}%", color = viewModel.primaryColor, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.width(36.dp), textAlign = TextAlign.End)
            }
        }
    }
}
