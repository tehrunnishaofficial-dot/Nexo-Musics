package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bounceClick
import com.example.model.MoodEntity
import com.example.model.NexoTheme
import com.example.model.SongEntity
import com.example.model.parseHexColor

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongItem(
    song: SongEntity,
    isPlaying: Boolean,
    theme: NexoTheme,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val baseGlow = song.color?.let { parseHexColor(it) } ?: theme.primaryColor
    val itemBg = when {
        isPlaying -> baseGlow.copy(alpha = if (theme.isDark) 0.28f else 0.16f)
        song.color != null -> parseHexColor(song.color).copy(alpha = if (theme.isDark) 0.20f else 0.12f)
        else -> theme.cardColor
    }

    val itemBorder = if (isPlaying) baseGlow.copy(alpha = 0.8f) else theme.cardBorderColor

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(itemBg)
            .border(
                width = if (isPlaying) 1.5.dp else 1.dp,
                color = itemBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Circular play counter badge
        Box(
            modifier = Modifier
                .size(26.dp)
                .background(theme.primaryColor, CircleShape)
                .shadow(2.dp, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${song.playCount}",
                color = if (theme.isGlass) Color.Black else theme.backgroundColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = song.title,
            color = theme.textColor,
            fontSize = 15.sp,
            fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (song.isFavorite) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = "Favorite",
                tint = theme.primaryColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MoodCard(
    mood: MoodEntity?,
    isAddCard: Boolean,
    theme: NexoTheme,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardColor = if (isAddCard) theme.cardColor.copy(alpha = 0.5f) else theme.cardColor
    val borderColor = if (isAddCard) theme.primaryColor.copy(alpha = 0.6f) else theme.primaryColor

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(90.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(cardColor)
            .border(
                width = 2.dp,
                color = borderColor,
                shape = RoundedCornerShape(20.dp)
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isAddCard) {
            Text(
                text = "+ Mood",
                color = theme.primaryColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        } else {
            Text(
                text = mood?.name ?: "",
                color = mood?.themeColor?.let { parseHexColor(it) } ?: theme.primaryColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NexoHeader(
    theme: NexoTheme,
    isMoodActive: Boolean,
    isFavActive: Boolean,
    activeMoodName: String?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onBackClick: () -> Unit,
    onFavClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left controls (Back or Fav button)
        Box(
            modifier = Modifier.size(40.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isMoodActive || isFavActive) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(theme.cardColor)
                        .border(1.dp, theme.tabLineColor, CircleShape)
                        .bounceClick(onBackClick)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = theme.textColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                IconButton(
                    onClick = onFavClick,
                    modifier = Modifier.bounceClick(onFavClick)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FavoriteBorder,
                        contentDescription = "Favorites",
                        tint = theme.primaryColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Center search or title
        if (isFavActive) {
            Text(
                text = "Favorites",
                color = theme.primaryColor,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .weight(1f)
                    .wrapContentWidth(Alignment.CenterHorizontally)
            )
        } else {
            val placeholder = if (isMoodActive) "Search $activeMoodName..." else "Search Nexo..."
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(25.dp))
                    .background(theme.cardColor)
                    .border(1.dp, theme.tabLineColor, RoundedCornerShape(25.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search",
                    tint = theme.subTextColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = theme.subTextColor,
                            fontSize = 15.sp
                        )
                    }
                    androidx.compose.foundation.text.BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = theme.textColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.size(22.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear",
                            tint = theme.subTextColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Right Settings Button
        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier.size(40.dp).bounceClick(onSettingsClick)
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "Settings",
                tint = theme.textColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun NexoTabBar(
    selectedTab: Int,
    theme: NexoTheme,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf("Library", "Moods", "Convert")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = theme.tabLineColor, shape = RoundedCornerShape(0.dp))
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        tabs.forEachIndexed { index, title ->
            val isSelected = selectedTab == index
            Column(
                modifier = Modifier
                    .clickable { onTabSelected(index) }
                    .padding(horizontal = 22.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    color = if (isSelected) theme.primaryColor else theme.subTextColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(3.dp)
                        .background(if (isSelected) theme.primaryColor else Color.Transparent, CircleShape)
                )
            }
        }
    }
}

@Composable
fun NexoToast(
    message: String?,
    theme: NexoTheme
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + slideInVertically(initialOffsetY = { 40 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { 40 })
    ) {
        if (message != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 140.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = if (theme.isGlass) Color(0xCC000000) else theme.primaryColor,
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = message,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}
