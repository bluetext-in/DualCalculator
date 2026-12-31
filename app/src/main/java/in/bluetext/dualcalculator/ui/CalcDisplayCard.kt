package `in`.bluetext.dualcalculator.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.awaitCancellation

@Composable
internal fun DisplayCard(
    uiState: CalculatorUiState,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onSelectSession: (Int) -> Unit,
    onExpressionValueChange: (TextFieldValue) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    Surface(
        modifier = modifier.pointerInput(uiState.activeSessionIndex, uiState.sessionLabels.size) {
            var totalDrag = 0f
            detectHorizontalDragGestures(
                onDragStart = { totalDrag = 0f },
                onDragEnd = {
                    val count = uiState.sessionLabels.size.coerceAtLeast(1)
                    if (totalDrag < -90f && uiState.activeSessionIndex < count - 1) {
                        onSelectSession(uiState.activeSessionIndex + 1)
                    } else if (totalDrag > 90f && uiState.activeSessionIndex > 0) {
                        onSelectSession(uiState.activeSessionIndex - 1)
                    }
                    totalDrag = 0f
                },
                onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount }
            )
        },
        shape = RoundedCornerShape(if (compact) 22.dp else 28.dp),
        color = colors.surfaceContainerLow
    ) {
        AnimatedContent(
            targetState = uiState.activeSessionIndex,
            transitionSpec = {
                val dir = if (targetState >= initialState) 1 else -1
                (slideInHorizontally(
                    spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                ) { it / 2 * dir } + fadeIn())
                    .togetherWith(
                        slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 2 * dir } + fadeOut()
                    )
            },
            label = "sessionLiquidFlow"
        ) { pageIndex ->
            // Scale expression and result proportionally to the actual rendered card height so text never clips!
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (compact) 14.dp else 22.dp,
                        vertical = if (compact) 8.dp else 14.dp
                    )
            ) {
                val cardH = maxHeight.value
                val expr = if (pageIndex == uiState.activeSessionIndex) uiState.expression else uiState.expression
                val resultText = (if (pageIndex == uiState.activeSessionIndex) uiState.result else uiState.result).ifBlank { "0" }

                val baseExprSp = (cardH * 0.19f).coerceIn(13f, 30f)
                val exprFontSize = when {
                    expr.length > 80 -> (baseExprSp * 0.62f).coerceAtLeast(12f)
                    expr.length > 40 -> (baseExprSp * 0.76f).coerceAtLeast(13f)
                    expr.length > 20 -> (baseExprSp * 0.88f).coerceAtLeast(14f)
                    else -> baseExprSp
                }.sp

                val baseResultSp = (cardH * 0.36f).coerceIn(20f, 60f)
                val resultFontSize = when {
                    resultText.length > 18 -> (baseResultSp * 0.50f).coerceAtLeast(16f)
                    resultText.length > 13 -> (baseResultSp * 0.65f).coerceAtLeast(18f)
                    resultText.length > 9 -> (baseResultSp * 0.80f).coerceAtLeast(20f)
                    else -> baseResultSp
                }.sp

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.End
                ) {
                    val exprScroll = rememberScrollState()
                    LaunchedEffect(expr.length) { exprScroll.animateScrollTo(exprScroll.maxValue) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(exprScroll),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        @OptIn(ExperimentalComposeUiApi::class)
                        InterceptPlatformTextInput(interceptor = { _, _ -> awaitCancellation() }) {
                            BasicTextField(
                                value = uiState.expressionValue,
                                onValueChange = onExpressionValueChange,
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = typography.headlineMedium.copy(
                                    fontSize = exprFontSize,
                                    lineHeight = (exprFontSize.value * 1.2f).sp,
                                    color = colors.onSurfaceVariant,
                                    textAlign = TextAlign.End
                                ),
                                cursorBrush = SolidColor(colors.primary),
                                decorationBox = { innerTextField ->
                                    if (expr.isBlank()) {
                                        Text(
                                            text = "0",
                                            modifier = Modifier.fillMaxWidth(),
                                            style = typography.headlineMedium.copy(
                                                fontSize = exprFontSize,
                                                lineHeight = (exprFontSize.value * 1.2f).sp
                                            ),
                                            color = colors.onSurfaceVariant.copy(alpha = 0.4f),
                                            textAlign = TextAlign.End
                                        )
                                    }
                                    innerTextField()
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(if (compact) 2.dp else 4.dp))

                    val resultScroll = rememberScrollState()
                    LaunchedEffect(resultText) { resultScroll.scrollTo(resultScroll.maxValue) }
                    SelectionContainer {
                        Text(
                            text = resultText,
                            modifier = Modifier.fillMaxWidth().horizontalScroll(resultScroll),
                            style = typography.displayLarge.copy(
                                fontSize = resultFontSize,
                                lineHeight = (resultFontSize.value * 1.08f).sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.primary,
                            maxLines = 1,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}
