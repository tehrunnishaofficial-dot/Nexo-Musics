package com.example.duo.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bounceClick
import com.example.duo.model.DuoView
import com.example.duo.model.NotesPanel
import com.example.duo.ui.theme.DuoTheme
import com.example.duo.util.SoundManager

@Composable
fun DuoTopBar(
    currentView: DuoView,
    notesPanel: NotesPanel,
    isStarred: Boolean,
    historyCount: Int,
    onLeftClick: () -> Unit,
    onRightClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DuoTheme.colors
    val inEditor = currentView == DuoView.NOTES && notesPanel == NotesPanel.EDITOR

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Button (Settings OR Back)
        Box(
            modifier = Modifier
                .size(46.dp)
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(16.dp), ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.strokeStrong, RoundedCornerShape(16.dp))
                .bounceClick {
                    SoundManager.playTap()
                    onLeftClick()
                },
            contentAlignment = Alignment.Center
        ) {
            if (inEditor) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to notes",
                    tint = colors.text,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = "Settings",
                    tint = colors.textDim,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // Right Button (History / Sort / Star)
        Box(
            modifier = Modifier
                .size(46.dp)
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(16.dp), ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (inEditor && isStarred) colors.amber.copy(alpha = 0.16f)
                    else colors.surface
                )
                .border(
                    width = 1.dp,
                    color = if (inEditor && isStarred) colors.amber.copy(alpha = 0.5f) else colors.strokeStrong,
                    shape = RoundedCornerShape(16.dp)
                )
                .bounceClick {
                    if (inEditor) SoundManager.playCheck() else SoundManager.playTap()
                    onRightClick()
                },
            contentAlignment = Alignment.Center
        ) {
            when {
                inEditor -> {
                    Icon(
                        imageVector = if (isStarred) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = "Star note",
                        tint = if (isStarred) colors.amber else colors.textDim,
                        modifier = Modifier.size(21.dp)
                    )
                }
                currentView == DuoView.CALCULATOR -> {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = "History",
                        tint = colors.textDim,
                        modifier = Modifier.size(21.dp)
                    )
                    // History Count Badge
                    if (historyCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = (-4).dp)
                                .clip(CircleShape)
                                .background(colors.accentBrush)
                                .border(1.5.dp, colors.bg, CircleShape)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = if (historyCount > 99) "99+" else "$historyCount",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                else -> {
                    Icon(
                        imageVector = Icons.Filled.SwapVert,
                        contentDescription = "Sort notes",
                        tint = colors.textDim,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}
