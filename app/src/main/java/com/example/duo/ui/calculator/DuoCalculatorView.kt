package com.example.duo.ui.calculator

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bounceClick
import com.example.duo.ui.theme.DuoTheme
import com.example.duo.viewmodel.DuoViewModel

@Composable
fun DuoCalculatorView(
    viewModel: DuoViewModel,
    modifier: Modifier = Modifier
) {
    val colors = DuoTheme.colors
    val expression by viewModel.calculatorExpression.collectAsState()
    val liveResult by viewModel.liveResult.collectAsState()
    val isResultEquals by viewModel.isResultEquals.collectAsState()
    val isCalcError by viewModel.isCalcError.collectAsState()

    val exprScrollState = rememberScrollState()

    // Auto-scroll to end of expression when typing
    LaunchedEffect(expression) {
        exprScrollState.animateScrollTo(exprScrollState.maxValue)
    }

    // Blinking cursor
    val infiniteTransition = rememberInfiniteTransition(label = "cursor")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursorAlpha"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
    ) {
        // --- DISPLAY CARD ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 14.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = Color.Black.copy(alpha = if (colors.isLight) 0.1f else 0.4f),
                    spotColor = Color.Black.copy(alpha = if (colors.isLight) 0.1f else 0.4f)
                )
                .clip(RoundedCornerShape(26.dp))
                .background(colors.surface)
                .border(1.dp, colors.stroke, RoundedCornerShape(26.dp))
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.accent.copy(alpha = if (colors.isLight) 0.12f else 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.95f, size.height * 0.05f),
                        radius = size.width * 0.5f
                    ),
                    center = Offset(size.width * 0.95f, size.height * 0.05f),
                    radius = size.width * 0.5f
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Text(
                    text = "Live expression",
                    color = colors.textFaint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Expression text with cursor
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(exprScrollState),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (expression.isEmpty()) {
                        Text(
                            text = "0",
                            color = colors.textFaint,
                            fontSize = 36.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Text(
                            text = expression,
                            color = colors.text,
                            fontSize = 36.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.5).sp
                        )
                    }

                    // Cursor line
                    Box(
                        modifier = Modifier
                            .padding(start = 2.dp)
                            .width(2.5.dp)
                            .height(30.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(colors.accent)
                            .alpha(cursorAlpha)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Live Result / Equals Result Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    when {
                        isCalcError -> {
                            Text(
                                text = liveResult,
                                color = colors.danger,
                                fontSize = 15.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        liveResult.isNotEmpty() -> {
                            Text(
                                text = "= $liveResult",
                                color = if (isResultEquals) colors.accent else colors.textDim,
                                fontSize = if (isResultEquals) 20.sp else 16.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // --- KEYPAD GRID (4 cols x 5 rows) ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1: AC, ( ), ⌫, ÷
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalcKey(text = "AC", colorType = KeyColorType.CLEAR, modifier = Modifier.weight(1f)) { viewModel.onClear() }
                CalcKey(text = "( )", colorType = KeyColorType.FN, modifier = Modifier.weight(1f)) { viewModel.onParenthesis() }
                CalcKey(text = "⌫", colorType = KeyColorType.FN, modifier = Modifier.weight(1f)) { viewModel.onBackspace() }
                CalcKey(text = "÷", colorType = KeyColorType.OP, modifier = Modifier.weight(1f)) { viewModel.onOperator("÷") }
            }

            // Row 2: 7, 8, 9, ×
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalcKey(text = "7", colorType = KeyColorType.NUM, modifier = Modifier.weight(1f)) { viewModel.onNumber("7") }
                CalcKey(text = "8", colorType = KeyColorType.NUM, modifier = Modifier.weight(1f)) { viewModel.onNumber("8") }
                CalcKey(text = "9", colorType = KeyColorType.NUM, modifier = Modifier.weight(1f)) { viewModel.onNumber("9") }
                CalcKey(text = "×", colorType = KeyColorType.OP, modifier = Modifier.weight(1f)) { viewModel.onOperator("×") }
            }

            // Row 3: 4, 5, 6, −
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalcKey(text = "4", colorType = KeyColorType.NUM, modifier = Modifier.weight(1f)) { viewModel.onNumber("4") }
                CalcKey(text = "5", colorType = KeyColorType.NUM, modifier = Modifier.weight(1f)) { viewModel.onNumber("5") }
                CalcKey(text = "6", colorType = KeyColorType.NUM, modifier = Modifier.weight(1f)) { viewModel.onNumber("6") }
                CalcKey(text = "−", colorType = KeyColorType.OP, modifier = Modifier.weight(1f)) { viewModel.onOperator("−") }
            }

            // Row 4: 1, 2, 3, +
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalcKey(text = "1", colorType = KeyColorType.NUM, modifier = Modifier.weight(1f)) { viewModel.onNumber("1") }
                CalcKey(text = "2", colorType = KeyColorType.NUM, modifier = Modifier.weight(1f)) { viewModel.onNumber("2") }
                CalcKey(text = "3", colorType = KeyColorType.NUM, modifier = Modifier.weight(1f)) { viewModel.onNumber("3") }
                CalcKey(text = "+", colorType = KeyColorType.OP, modifier = Modifier.weight(1f)) { viewModel.onOperator("+") }
            }

            // Row 5: ±, 0, ., =
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalcKey(text = "±", colorType = KeyColorType.FN, modifier = Modifier.weight(1f)) { viewModel.onNegate() }
                CalcKey(text = "0", colorType = KeyColorType.NUM, modifier = Modifier.weight(1f)) { viewModel.onNumber("0") }
                CalcKey(text = ".", colorType = KeyColorType.NUM, modifier = Modifier.weight(1f)) { viewModel.onDot() }
                CalcKey(text = "=", colorType = KeyColorType.EQUALS, modifier = Modifier.weight(1f)) { viewModel.onEquals() }
            }
        }
    }
}

enum class KeyColorType {
    NUM,
    OP,
    FN,
    CLEAR,
    EQUALS
}

@Composable
fun CalcKey(
    text: String,
    colorType: KeyColorType,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = DuoTheme.colors

    val bgModifier = when (colorType) {
        KeyColorType.EQUALS -> Modifier.background(colors.accentBrush)
        KeyColorType.OP -> Modifier.background(colors.accent.copy(alpha = if (colors.isLight) 0.14f else 0.22f))
        else -> Modifier.background(colors.surface)
    }

    val textColor = when (colorType) {
        KeyColorType.EQUALS -> Color.White
        KeyColorType.CLEAR -> colors.danger
        KeyColorType.FN -> colors.cyan
        KeyColorType.OP -> if (colors.isLight) colors.accent else colors.text
        KeyColorType.NUM -> colors.text
    }

    val borderStroke = when (colorType) {
        KeyColorType.EQUALS -> colors.accent.copy(alpha = 0.6f)
        KeyColorType.OP -> colors.accent.copy(alpha = 0.35f)
        else -> colors.stroke
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .shadow(
                elevation = if (colorType == KeyColorType.EQUALS) 8.dp else 4.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = if (colorType == KeyColorType.EQUALS) colors.accent.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.15f),
                spotColor = if (colorType == KeyColorType.EQUALS) colors.accent.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.15f)
            )
            .clip(RoundedCornerShape(18.dp))
            .then(bgModifier)
            .border(1.dp, borderStroke, RoundedCornerShape(18.dp))
            .bounceClick(onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = if (text.length > 2) 18.sp else 23.sp,
            fontWeight = if (colorType == KeyColorType.EQUALS || colorType == KeyColorType.CLEAR) FontWeight.ExtraBold else FontWeight.Bold,
            fontFamily = FontFamily.SansSerif,
            textAlign = TextAlign.Center
        )
    }
}
