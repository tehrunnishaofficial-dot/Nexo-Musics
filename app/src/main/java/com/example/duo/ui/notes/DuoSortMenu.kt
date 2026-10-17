package com.example.duo.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.duo.ui.theme.DuoTheme

@Composable
fun DuoSortMenu(
    expanded: Boolean,
    currentSort: String,
    onSortSelected: (String) -> Unit,
    onDismissRequest: () -> Unit
) {
    val colors = DuoTheme.colors

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = DpOffset(x = (-16).dp, y = 8.dp),
        modifier = Modifier
            .width(210.dp)
            .shadow(20.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(if (colors.isLight) Color.White else Color(0xFF161626))
            .border(1.dp, colors.strokeStrong, RoundedCornerShape(20.dp))
            .padding(8.dp)
    ) {
        Text(
            text = "SORT NOTES",
            color = colors.textFaint,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.4.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )

        val options = listOf(
            "pinned" to "Pinned first",
            "new" to "Newest first",
            "old" to "Oldest first",
            "az" to "Title A–Z"
        )

        options.forEach { (key, label) ->
            val isSelected = currentSort == key
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) colors.accent.copy(alpha = 0.16f) else Color.Transparent)
                    .clickable { onSortSelected(key) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    color = if (isSelected) colors.accent else colors.textDim,
                    fontSize = 13.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                )

                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
