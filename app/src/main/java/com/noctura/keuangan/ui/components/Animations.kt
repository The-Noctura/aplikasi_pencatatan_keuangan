package com.noctura.keuangan.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.noctura.keuangan.domain.Formatters
import com.noctura.keuangan.ui.theme.AccentButton
import com.noctura.keuangan.ui.theme.CardCream
import com.noctura.keuangan.ui.theme.CardGreen
import com.noctura.keuangan.ui.theme.CardPurple
import com.noctura.keuangan.ui.theme.IncomeText
import com.noctura.keuangan.ui.theme.TransferText
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object AppMotion {
    const val NAV_DURATION_MS = 280
    const val POPUP_DURATION_MS = 220
    const val PRESS_DURATION_MS = 150
    const val LIST_FADE_IN_MS = 240
    const val LIST_PLACEMENT_MS = 280
    const val LIST_FADE_OUT_MS = 180
    const val NUMBER_DURATION_MS = 500
    const val PROGRESS_DURATION_MS = 550
    const val CELEBRATION_DURATION_MS = 600
}

/**
 * Animates a Long monetary value smoothly up or down while guaranteeing the final displayed
 * value is 100% exact (no Int overflow or floating-point rounding drift).
 */
@Composable
fun AnimatedRupiahText(
    amount: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
    formatter: (Long) -> String = Formatters::formatRupiah
) {
    var startAmount by remember { mutableLongStateOf(amount) }
    var targetAmount by remember { mutableLongStateOf(amount) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(amount) {
        if (amount != targetAmount) {
            val currentDisplayed = if (progress.value >= 1f) {
                targetAmount
            } else {
                startAmount + ((targetAmount - startAmount).toDouble() * progress.value).toLong()
            }
            startAmount = currentDisplayed
            targetAmount = amount
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = AppMotion.NUMBER_DURATION_MS,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    val displayed = if (progress.value >= 1f) {
        targetAmount
    } else {
        startAmount + ((targetAmount - startAmount).toDouble() * progress.value).toLong()
    }

    Text(
        text = formatter(displayed),
        style = style,
        color = color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = maxLines,
        modifier = modifier
    )
}

/**
 * Subtle fade + scale entrance for popup forms and confirmation dialogs.
 * Never blocks input while animating.
 */
@Composable
fun AnimatedPopupEntry(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        anim.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = AppMotion.POPUP_DURATION_MS,
                easing = FastOutSlowInEasing
            )
        )
    }
    Box(
        modifier = modifier.graphicsLayer {
            val t = anim.value
            alpha = t
            val s = 0.92f + (0.08f * t)
            scaleX = s
            scaleY = s
        }
    ) {
        content()
    }
}

/**
 * Slightly shrinks buttons and cards while pressed (150ms, non-blocking).
 * Shares the same MutableInteractionSource as the clickable/Button to preserve ripple & clicks.
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = tween(
            durationMillis = AppMotion.PRESS_DURATION_MS,
            easing = FastOutSlowInEasing
        ),
        label = "pressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

private val celebrationColors = listOf(
    IncomeText,
    AccentButton,
    TransferText,
    CardGreen,
    CardPurple,
    CardCream
)

/**
 * Brief, lightweight one-shot radial burst celebration when a savings goal reaches 100%.
 * Pure Canvas overlay that never intercepts touch events.
 */
@Composable
fun GoalCelebrationBurst(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(triggerKey) {
        if (triggerKey > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = AppMotion.CELEBRATION_DURATION_MS,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    if (progress.value < 1f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val t = progress.value
            val alpha = (1f - t).coerceIn(0f, 1f)
            val center = Offset(size.width / 2f, size.height * 0.30f)
            val maxRadius = size.minDimension * 0.36f
            val dotCount = 16

            // Expanding subtle halo ring
            drawCircle(
                color = IncomeText.copy(alpha = alpha * 0.25f),
                radius = maxRadius * (0.2f + 0.8f * t),
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = (6.dp.toPx() * (1f - t * 0.6f)).coerceAtLeast(1.dp.toPx())
                )
            )

            // Radial pastel confetti dots
            for (i in 0 until dotCount) {
                val angle = (2.0 * PI * i / dotCount) + (if (i % 2 == 0) 0.12 else -0.12)
                val dist = maxRadius * (0.15f + (if (i % 2 == 0) 0.95f else 0.7f) * t)
                val x = center.x + (cos(angle) * dist).toFloat()
                val y = center.y + (sin(angle) * dist).toFloat()
                val radius = (if (i % 3 == 0) 6.dp else 4.dp).toPx() * (1f - 0.35f * t)
                drawCircle(
                    color = celebrationColors[i % celebrationColors.size].copy(alpha = alpha),
                    radius = radius,
                    center = Offset(x, y)
                )
            }
        }
    }
}
