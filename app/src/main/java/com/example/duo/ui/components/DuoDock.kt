package com.example.duo.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import com.example.duo.util.SoundManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.duo.model.DuoView
import com.example.duo.ui.theme.DuoTheme

@Composable
fun DuoDock(
    currentView: DuoView,
    onTabSelected: (DuoView) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DuoTheme.colors
    val isCalc = currentView == DuoView.CALCULATOR

    val targetOffset = if (isCalc) 0f else 1f
    val gliderOffset by animateFloatAsState(
        targetValue = targetOffset,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "gliderOffset"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = Color.Black.copy(alpha = if (colors.isLight) 0.15f else 0.5f),
                    spotColor = Color.Black.copy(alpha = if (colors.isLight) 0.15f else 0.5f)
                )
                .clip(RoundedCornerShape(26.dp))
                .background(if (colors.isLight) Color.White.copy(alpha = 0.95f) else Color(0xFF141422))
                .border(1.dp, colors.strokeStrong, RoundedCornerShape(26.dp))
                .padding(6.dp)
        ) {
            // Animated Glider Pill
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val tabWidth = maxWidth / 2

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(tabWidth)
                        .offset(x = tabWidth * gliderOffset)
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.dockGliderBrush)
                        .border(1.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                )

                // 2 Interactive Tabs
                Row(modifier = Modifier.fillMaxSize()) {
                    // Calculator Tab
                    val calcScale by animateFloatAsState(if (isCalc) 1.08f else 1.0f, label = "calcScale")
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                SoundManager.playTap()
                                onTabSelected(DuoView.CALCULATOR)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.scale(calcScale)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Calculate,
                                contentDescription = "Calculator",
                                tint = if (isCalc) Color.White else colors.textFaint,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Calculator",
                                color = if (isCalc) Color.White else colors.textFaint,
                                fontSize = 13.5.sp,
                                fontWeight = if (isCalc) FontWeight.ExtraBold else FontWeight.Bold
                            )
                        }
                    }

                    // Notes Tab
                    val notesScale by animateFloatAsState(if (!isCalc) 1.08f else 1.0f, label = "notesScale")
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                SoundManager.playTap()
                                onTabSelected(DuoView.NOTES)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.scale(notesScale)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Description,
                                contentDescription = "Notes",
                                tint = if (!isCalc) Color.White else colors.textFaint,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Notes",
                                color = if (!isCalc) Color.White else colors.textFaint,
                                fontSize = 13.5.sp,
                                fontWeight = if (!isCalc) FontWeight.ExtraBold else FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
