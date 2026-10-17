package com.example.duo.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.duo.model.DuoView

data class DuoColors(
    val isLight: Boolean,
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val stroke: Color,
    val strokeStrong: Color,
    val text: Color,
    val textDim: Color,
    val textFaint: Color,
    val accent: Color,
    val accent2: Color,
    val danger: Color = Color(0xFFFB7185),
    val green: Color = Color(0xFF34D399),
    val amber: Color = Color(0xFFFBBF24),
    val cyan: Color = Color(0xFF22D3EE),
    val violet: Color = Color(0xFF8B5CF6)
) {
    val accentBrush: Brush
        get() = Brush.linearGradient(listOf(accent, accent2))

    val dockGliderBrush: Brush
        get() = Brush.linearGradient(
            listOf(
                accent.copy(alpha = if (isLight) 0.85f else 0.46f),
                accent2.copy(alpha = if (isLight) 0.65f else 0.22f)
            )
        )
}

val DuoPalettes = listOf(
    Pair(Color(0xFF8B5CF6), Color(0xFF6366F1)), // Violet
    Pair(Color(0xFF22D3EE), Color(0xFF0EA5E9)), // Cyan
    Pair(Color(0xFFF472B6), Color(0xFFEC4899)), // Pink
    Pair(Color(0xFFFBBF24), Color(0xFFF59E0B)), // Amber
    Pair(Color(0xFF34D399), Color(0xFF10B981)), // Emerald
    Pair(Color(0xFFFB7185), Color(0xFFF43F5E))  // Rose
)

val AccentOptions = mapOf(
    "violet" to Pair(Color(0xFF8B5CF6), Color(0xFF6366F1)),
    "cyan" to Pair(Color(0xFF22D3EE), Color(0xFF0EA5E9)),
    "pink" to Pair(Color(0xFFF472B6), Color(0xFFDB2777)),
    "amber" to Pair(Color(0xFFFBBF24), Color(0xFFF59E0B)),
    "emerald" to Pair(Color(0xFF34D399), Color(0xFF059669))
)

fun getDuoColors(
    isLight: Boolean,
    accentChoice: String,
    currentView: DuoView
): DuoColors {
    val accentPair = if (accentChoice == "auto") {
        if (currentView == DuoView.CALCULATOR) {
            Pair(Color(0xFF8B5CF6), Color(0xFF6366F1)) // Violet on calc
        } else {
            Pair(Color(0xFF22D3EE), Color(0xFF0EA5E9)) // Cyan on notes
        }
    } else {
        AccentOptions[accentChoice] ?: Pair(Color(0xFF8B5CF6), Color(0xFF6366F1))
    }

    return if (isLight) {
        DuoColors(
            isLight = true,
            bg = Color(0xFFF4F6FB),
            surface = Color.White,
            surface2 = Color(0xFFEBEFF7),
            stroke = Color(0xFFE2E6F0),
            strokeStrong = Color(0xFFCCD2E3),
            text = Color(0xFF131522),
            textDim = Color(0xFF555974),
            textFaint = Color(0xFF898DA8),
            accent = accentPair.first,
            accent2 = accentPair.second
        )
    } else {
        DuoColors(
            isLight = false,
            bg = Color(0xFF07070B),
            surface = Color(0x0CFFFFFF),
            surface2 = Color(0x13FFFFFF),
            stroke = Color(0x17FFFFFF),
            strokeStrong = Color(0x28FFFFFF),
            text = Color(0xFFF4F5FB),
            textDim = Color(0xFF9A9CB3),
            textFaint = Color(0xFF63667D),
            accent = accentPair.first,
            accent2 = accentPair.second
        )
    }
}

val LocalDuoColors = staticCompositionLocalOf<DuoColors> {
    error("No DuoColors provided")
}

object DuoTheme {
    val colors: DuoColors
        @Composable
        @ReadOnlyComposable
        get() = LocalDuoColors.current
}
