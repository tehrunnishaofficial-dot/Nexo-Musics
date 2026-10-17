package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioController
import com.example.bounceClick
import com.example.model.NexoTheme
import com.example.model.RepeatMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun NexoMiniPlayer(
    theme: NexoTheme,
    onOpenTrim: () -> Unit,
    onOpenFx: () -> Unit,
    onOpenVolStep: () -> Unit,
    onSongTitleClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isPlaying by AudioController.isPlaying.collectAsState()
    val currentSong by AudioController.currentSong.collectAsState()
    val currentPosition by AudioController.currentPosition.collectAsState()
    val duration by AudioController.duration.collectAsState()
    val repeatMode by AudioController.repeatMode.collectAsState()
    val volume by AudioController.volume.collectAsState()

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    val scope = rememberCoroutineScope()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = Color.Black.copy(alpha = 0.40f),
                spotColor = Color.Black.copy(alpha = 0.40f)
            ),
        shape = RoundedCornerShape(26.dp),
        color = theme.miniPlayerBg,
        border = BorderStroke(1.dp, theme.cardBorderColor.copy(alpha = 0.6f)),
        tonalElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Track title (Clickable to open options)
            Text(
                text = currentSong?.title ?: "No Song Selected",
                color = theme.primaryColor,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .clickable(enabled = onSongTitleClick != null) { onSongTitleClick?.invoke() }
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Progress container with Scissor/Trim button on top-left
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = onOpenTrim,
                    modifier = Modifier
                        .size(26.dp)
                        .align(Alignment.TopStart)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCut,
                        contentDescription = "Trim",
                        tint = theme.primaryColor,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val displayPos = if (isScrubbing && duration > 0) {
                        (scrubFraction * duration).toInt()
                    } else {
                        currentPosition
                    }

                    Text(
                        text = formatDuration(displayPos),
                        color = theme.subTextColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(36.dp)
                    )

                    val progressFraction = if (duration > 0) {
                        (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    Slider(
                        value = if (isScrubbing) scrubFraction else progressFraction,
                        onValueChange = { frac ->
                            isScrubbing = true
                            scrubFraction = frac
                        },
                        onValueChangeFinished = {
                            if (duration > 0) {
                                AudioController.seekTo((scrubFraction * duration).toInt())
                            }
                            isScrubbing = false
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = theme.primaryColor,
                            activeTrackColor = theme.primaryColor,
                            inactiveTrackColor = theme.tabLineColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(20.dp)
                    )

                    Text(
                        text = formatDuration(duration),
                        color = theme.subTextColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Controls row: Repeat, Prev (fast-rewind), Play/Pause, Next (fast-forward), FX
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Repeat Mode Button
                OutlinedButton(
                    onClick = { AudioController.toggleRepeat() },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.5.dp, if (repeatMode == RepeatMode.ONE) theme.primaryColor else theme.subTextColor),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text(
                        text = if (repeatMode == RepeatMode.ONE) "ONE" else "ALL",
                        color = if (repeatMode == RepeatMode.ONE) theme.primaryColor else theme.subTextColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Prev Button (Tap = prev, Hold = fast rewind)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    val holdJob = scope.launch {
                                        delay(400)
                                        AudioController.startFastRewind()
                                    }
                                    tryAwaitRelease()
                                    holdJob.cancel()
                                    AudioController.stopFastRewind()
                                },
                                onTap = { AudioController.playPrevious() }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = "Previous",
                        tint = theme.textColor,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Play / Pause Main Button
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor)
                        .shadow(6.dp, CircleShape)
                        .bounceClick { AudioController.togglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = if (theme.isGlass) Color.Black else theme.backgroundColor,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Next Button (Tap = next, Hold = 2x Fast Forward)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    val holdJob = scope.launch {
                                        delay(400)
                                        AudioController.startFastForward()
                                    }
                                    tryAwaitRelease()
                                    holdJob.cancel()
                                    AudioController.stopFastForward()
                                },
                                onTap = { AudioController.playNext() }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Next",
                        tint = theme.textColor,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Centered FX Button
                IconButton(
                    onClick = onOpenFx,
                    modifier = Modifier.size(40.dp).bounceClick(onOpenFx)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = "Voice Effect / FX",
                        tint = theme.textColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Volume Capsule
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.96f)
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color.Gray.copy(alpha = 0.12f))
                    .border(1.dp, theme.cardBorderColor.copy(alpha = 0.3f), RoundedCornerShape(30.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Settings gear for Volume Step
                IconButton(
                    onClick = onOpenVolStep,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Volume Step",
                        tint = theme.subTextColor,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Minus button (Hold supported)
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    AudioController.volStep(-1)
                                    val job = scope.launch {
                                        delay(300)
                                        while (true) {
                                            AudioController.volStep(-1)
                                            delay(150)
                                        }
                                    }
                                    tryAwaitRelease()
                                    job.cancel()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "−",
                        color = theme.primaryColor,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Volume slider
                Slider(
                    value = volume,
                    onValueChange = { AudioController.setVolume(it) },
                    colors = SliderDefaults.colors(
                        thumbColor = theme.primaryColor,
                        activeTrackColor = theme.primaryColor,
                        inactiveTrackColor = theme.tabLineColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(20.dp)
                )

                // Plus button (Hold supported)
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    AudioController.volStep(1)
                                    val job = scope.launch {
                                        delay(300)
                                        while (true) {
                                            AudioController.volStep(1)
                                            delay(150)
                                        }
                                    }
                                    tryAwaitRelease()
                                    job.cancel()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+",
                        color = theme.primaryColor,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Volume text
                Text(
                    text = "${(volume * 100).toInt()}%",
                    color = theme.primaryColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.width(36.dp),
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

private fun formatDuration(millis: Int): String {
    val totalSec = millis / 1000
    val m = totalSec / 60
    val s = totalSec % 60
    return String.format("%02d:%02d", m, s)
}
