package com.example.model

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

data class NexoTheme(
    val id: String,
    val name: String,
    val isGlass: Boolean = false,
    val isDark: Boolean = false,
    val backgroundBrush: Brush? = null,
    val backgroundColor: Color = Color.White,
    val cardColor: Color = Color(0xFFF8F9FA),
    val cardBorderColor: Color = Color(0x33FFFFFF),
    val primaryColor: Color = Color(0xFFFF4757),
    val textColor: Color = Color(0xFF2F3542),
    val subTextColor: Color = Color(0xFF747D8C),
    val tabLineColor: Color = Color(0xFFEEEEEE),
    val buttonBgColor: Color = Color.White,
    val miniPlayerBg: Color = Color(0xFFF8F9FA)
)

val AestheticColors = listOf(
    "#ff4757", "#2ed573", "#1e90ff", "#ffa502",
    "#a55eea", "#ff6b81", "#7bed9f", "#70a1ff",
    "#eccc68", "#ff7f50", "#2f3542", "#5352ed"
)

fun parseHexColor(hex: String, default: Color = Color(0xFFFF4757)): Color {
    return try {
        val clean = hex.removePrefix("#")
        val colorInt = if (clean.length == 6) {
            android.graphics.Color.parseColor("#FF$clean")
        } else {
            android.graphics.Color.parseColor("#$clean")
        }
        Color(colorInt)
    } catch (_: Exception) {
        default
    }
}

val AllThemes = listOf(
    NexoTheme(
        id = "ios-glass",
        name = "📱 iOS Vision Glass",
        isGlass = true,
        isDark = true,
        backgroundBrush = Brush.verticalGradient(
            listOf(Color(0xFF0561D6), Color(0xFFC7A4B6), Color(0xFFE2C2B3), Color(0xFF2D7BD4))
        ),
        cardColor = Color.White.copy(alpha = 0.18f),
        cardBorderColor = Color.White.copy(alpha = 0.35f),
        primaryColor = Color(0xFFFFFFFF),
        textColor = Color(0xFFFFFFFF),
        subTextColor = Color.White.copy(alpha = 0.85f),
        tabLineColor = Color.White.copy(alpha = 0.25f),
        buttonBgColor = Color.White.copy(alpha = 0.20f),
        miniPlayerBg = Color(0xFF141F36)
    ),
    NexoTheme(
        id = "glass",
        name = "🪟 Animated Glass",
        isGlass = true,
        isDark = true,
        backgroundBrush = Brush.verticalGradient(
            listOf(Color(0xFF4158D0), Color(0xFFC750C0), Color(0xFFFFCC70), Color(0xFFFF9A9E))
        ),
        cardColor = Color.White.copy(alpha = 0.18f),
        cardBorderColor = Color.White.copy(alpha = 0.35f),
        primaryColor = Color(0xFFFFFFFF),
        textColor = Color(0xFFFFFFFF),
        subTextColor = Color.White.copy(alpha = 0.85f),
        tabLineColor = Color.White.copy(alpha = 0.25f),
        buttonBgColor = Color.White.copy(alpha = 0.20f),
        miniPlayerBg = Color(0xFF2A1C3B)
    ),
    NexoTheme(
        id = "rainbow-glass",
        name = "🌈 Universal Rainbow Glass",
        isGlass = true,
        isDark = true,
        backgroundBrush = Brush.verticalGradient(
            listOf(
                Color(0xFFFF0000), Color(0xFFFF7F00), Color(0xFFFACC15),
                Color(0xFF00FF00), Color(0xFF00BFFF), Color(0xFF4B0082), Color(0xFF8B00FF)
            )
        ),
        cardColor = Color.Black.copy(alpha = 0.35f),
        cardBorderColor = Color.White.copy(alpha = 0.30f),
        primaryColor = Color(0xFFFFFFFF),
        textColor = Color(0xFFFFFFFF),
        subTextColor = Color.White.copy(alpha = 0.90f),
        tabLineColor = Color.White.copy(alpha = 0.25f),
        buttonBgColor = Color.Black.copy(alpha = 0.25f),
        miniPlayerBg = Color(0xFF141414)
    ),
    NexoTheme(
        id = "light",
        name = "☀️ Light",
        isDark = false,
        backgroundColor = Color(0xFFFFFFFF),
        cardColor = Color(0xFFF8F9FA),
        cardBorderColor = Color(0xFFE5E7EB),
        primaryColor = Color(0xFFFF4757),
        textColor = Color(0xFF2F3542),
        subTextColor = Color(0xFF747D8C),
        tabLineColor = Color(0xFFEEEEEE),
        buttonBgColor = Color.White,
        miniPlayerBg = Color(0xFFFFFFFF)
    ),
    NexoTheme(
        id = "dark",
        name = "🖤 Dark",
        isDark = true,
        backgroundColor = Color(0xFF000000),
        cardColor = Color(0xFF141414),
        cardBorderColor = Color(0xFF262626),
        primaryColor = Color(0xFFFF4757),
        textColor = Color(0xFFFFFFFF),
        subTextColor = Color(0xFFAAAAAA),
        tabLineColor = Color(0xFF222222),
        buttonBgColor = Color(0xFF1E1E1E),
        miniPlayerBg = Color(0xFF121212)
    ),
    NexoTheme(
        id = "bw",
        name = "🐼 Black & White",
        isDark = true,
        backgroundColor = Color(0xFF000000),
        cardColor = Color(0xFF1A1A1A),
        cardBorderColor = Color(0xFF333333),
        primaryColor = Color(0xFFFFFFFF),
        textColor = Color(0xFFFFFFFF),
        subTextColor = Color(0xFF888888),
        tabLineColor = Color(0xFF333333),
        buttonBgColor = Color(0xFF222222),
        miniPlayerBg = Color(0xFF1A1A1A)
    ),
    NexoTheme(
        id = "golden",
        name = "👑 Golden / Brown",
        isDark = true,
        backgroundColor = Color(0xFF272104),
        cardColor = Color(0xFF3D3309),
        cardBorderColor = Color(0xFF5A4C0E),
        primaryColor = Color(0xFFFACC15),
        textColor = Color(0xFFFFFFFF),
        subTextColor = Color(0xFFA8A07C),
        tabLineColor = Color(0xFF4F420B),
        buttonBgColor = Color(0xFF3D3309),
        miniPlayerBg = Color(0xFF332A07)
    ),
    NexoTheme(
        id = "midnight",
        name = "🌌 Midnight Blue",
        isDark = true,
        backgroundColor = Color(0xFF000B18),
        cardColor = Color(0xFF001A33),
        cardBorderColor = Color(0xFF003366),
        primaryColor = Color(0xFF00BFFF),
        textColor = Color(0xFFE6F2FF),
        subTextColor = Color(0xFF6699CC),
        tabLineColor = Color(0xFF00264D),
        buttonBgColor = Color(0xFF001A33),
        miniPlayerBg = Color(0xFF001428)
    ),
    NexoTheme(
        id = "forest",
        name = "🌲 Forest Green",
        isDark = true,
        backgroundColor = Color(0xFF001A05),
        cardColor = Color(0xFF00330A),
        cardBorderColor = Color(0xFF005912),
        primaryColor = Color(0xFF2ED573),
        textColor = Color(0xFFE6FFE6),
        subTextColor = Color(0xFF5CAD5C),
        tabLineColor = Color(0xFF004D1A),
        buttonBgColor = Color(0xFF00330A),
        miniPlayerBg = Color(0xFF002407)
    ),
    NexoTheme(
        id = "cyberpunk",
        name = "🤖 Cyberpunk Neon",
        isDark = true,
        backgroundColor = Color(0xFF0D001A),
        cardColor = Color(0xFF1A0033),
        cardBorderColor = Color(0xFF4D0080),
        primaryColor = Color(0xFFFF00FF),
        textColor = Color(0xFF00FFFF),
        subTextColor = Color(0xFFB366FF),
        tabLineColor = Color(0xFF330066),
        buttonBgColor = Color(0xFF1A0033),
        miniPlayerBg = Color(0xFF140026)
    ),
    NexoTheme(
        id = "purple",
        name = "🔮 Deep Purple",
        isDark = true,
        backgroundColor = Color(0xFF13001A),
        cardColor = Color(0xFF260033),
        cardBorderColor = Color(0xFF4D0066),
        primaryColor = Color(0xFFA55EEA),
        textColor = Color(0xFFF2E6FF),
        subTextColor = Color(0xFFC299FF),
        tabLineColor = Color(0xFF39004D),
        buttonBgColor = Color(0xFF260033),
        miniPlayerBg = Color(0xFF1F0029)
    ),
    NexoTheme(
        id = "rosegold",
        name = "🌸 Rose Gold",
        isDark = false,
        backgroundColor = Color(0xFFFFF0F5),
        cardColor = Color(0xFFFFE4E1),
        cardBorderColor = Color(0xFFFFC0CB),
        primaryColor = Color(0xFFB76E79),
        textColor = Color(0xFF4A252B),
        subTextColor = Color(0xFF8B5A62),
        tabLineColor = Color(0xFFFFC0CB),
        buttonBgColor = Color(0xFFFFE4E1),
        miniPlayerBg = Color(0xFFFFF0F5)
    ),
    NexoTheme(
        id = "sunset",
        name = "🌅 Sunset Orange",
        isDark = true,
        backgroundColor = Color(0xFF1A0500),
        cardColor = Color(0xFF330A00),
        cardBorderColor = Color(0xFF661400),
        primaryColor = Color(0xFFFF4500),
        textColor = Color(0xFFFFE6E6),
        subTextColor = Color(0xFFCC5233),
        tabLineColor = Color(0xFF4D0F00),
        buttonBgColor = Color(0xFF330A00),
        miniPlayerBg = Color(0xFF260800)
    ),
    NexoTheme(
        id = "ocean",
        name = "🌊 Deep Ocean",
        isDark = true,
        backgroundColor = Color(0xFF001A1A),
        cardColor = Color(0xFF003333),
        cardBorderColor = Color(0xFF006666),
        primaryColor = Color(0xFF20B2AA),
        textColor = Color(0xFFE6FFFF),
        subTextColor = Color(0xFF5C8A8A),
        tabLineColor = Color(0xFF004D4D),
        buttonBgColor = Color(0xFF003333),
        miniPlayerBg = Color(0xFF002626)
    ),
    NexoTheme(
        id = "blood",
        name = "🩸 Blood Red",
        isDark = true,
        backgroundColor = Color(0xFF0F0000),
        cardColor = Color(0xFF1A0000),
        cardBorderColor = Color(0xFF4D0000),
        primaryColor = Color(0xFFFF0000),
        textColor = Color(0xFFFFE6E6),
        subTextColor = Color(0xFFCC0000),
        tabLineColor = Color(0xFF330000),
        buttonBgColor = Color(0xFF1A0000),
        miniPlayerBg = Color(0xFF140000)
    ),
    NexoTheme(
        id = "coffee",
        name = "☕ Coffee Mocha",
        isDark = false,
        backgroundColor = Color(0xFFF5F5DC),
        cardColor = Color(0xFFFAEBD7),
        cardBorderColor = Color(0xFFEADDC5),
        primaryColor = Color(0xFF8B4513),
        textColor = Color(0xFF3E1F00),
        subTextColor = Color(0xFFA0522D),
        tabLineColor = Color(0xFFEADDC5),
        buttonBgColor = Color(0xFFFAEBD7),
        miniPlayerBg = Color(0xFFF5F5DC)
    ),
    NexoTheme(
        id = "violet",
        name = "☂️ Royal Violet",
        isDark = true,
        backgroundColor = Color(0xFF0F0F1A),
        cardColor = Color(0xFF1A1A33),
        cardBorderColor = Color(0xFF333366),
        primaryColor = Color(0xFF8A2BE2),
        textColor = Color(0xFFE6E6FF),
        subTextColor = Color(0xFF7A7ACC),
        tabLineColor = Color(0xFF26264D),
        buttonBgColor = Color(0xFF1A1A33),
        miniPlayerBg = Color(0xFF141426)
    ),
    NexoTheme(
        id = "charcoal",
        name = "🌑 Dark Charcoal",
        isDark = true,
        backgroundColor = Color(0xFF1C1C1C),
        cardColor = Color(0xFF2E2E2E),
        cardBorderColor = Color(0xFF404040),
        primaryColor = Color(0xFFFFFFFF),
        textColor = Color(0xFFE0E0E0),
        subTextColor = Color(0xFF8F8F8F),
        tabLineColor = Color(0xFF3D3D3D),
        buttonBgColor = Color(0xFF2E2E2E),
        miniPlayerBg = Color(0xFF242424)
    )
)

fun getThemeById(id: String): NexoTheme {
    return AllThemes.find { it.id == id } ?: AllThemes.first()
}
