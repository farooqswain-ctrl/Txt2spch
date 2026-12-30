package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

@Composable
fun InteractiveWaveformBar(
    amplitudes: List<Float>,
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.outlineVariant
    val playheadColor = MaterialTheme.colorScheme.secondary

    val bars = if (amplitudes.isEmpty()) List(42) { 0.35f } else amplitudes
    val clampedProgress = progress.coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = "Audio waveform scrubber" }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeek(fraction)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val fraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeek(fraction)
                }
            }
    ) {
        val count = bars.size
        val step = size.width / count.toFloat()
        val barWidth = max(2.dp.toPx(), step * 0.56f)
        val centerY = size.height / 2f
        val maxBarHeight = size.height * 0.9f
        val minBarHeight = 5.dp.toPx()

        bars.forEachIndexed { index, amp ->
            val fraction = (index + 0.5f) / count.toFloat()
            val barH = (amp.coerceIn(0.12f, 1f) * maxBarHeight).coerceAtLeast(minBarHeight)
            val x = index * step + (step - barWidth) / 2f
            val y = centerY - barH / 2f
            val color = if (fraction <= clampedProgress) activeColor else inactiveColor

            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }

        // Crisp playhead marker
        val headX = (clampedProgress * size.width).coerceIn(1.5.dp.toPx(), size.width - 1.5.dp.toPx())
        drawRoundRect(
            color = playheadColor,
            topLeft = Offset(headX - 1.5.dp.toPx(), 0f),
            size = Size(3.dp.toPx(), size.height),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
        )
    }
}

@Composable
fun MiniWaveformIndicator(
    amplitudes: List<Float>,
    progress: Float,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val idleColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    val bars = if (amplitudes.isEmpty()) List(20) { 0.4f } else amplitudes.take(24)

    Canvas(modifier = modifier.height(24.dp)) {
        val count = bars.size
        val step = size.width / count.toFloat()
        val barWidth = max(1.8.dp.toPx(), step * 0.52f)
        val centerY = size.height / 2f
        val maxH = size.height * 0.88f

        bars.forEachIndexed { index, amp ->
            val fraction = (index + 0.5f) / count.toFloat()
            val barH = (amp.coerceIn(0.15f, 1f) * maxH).coerceAtLeast(3.dp.toPx())
            val x = index * step + (step - barWidth) / 2f
            val y = centerY - barH / 2f
            val color = when {
                isActive && fraction <= progress -> activeColor
                isActive -> trackColor
                else -> idleColor
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
fun ProcessingEqualizer(
    modifier: Modifier = Modifier,
    barCount: Int = 7,
) {
    val primary = MaterialTheme.colorScheme.onPrimary
    val transition = rememberInfiniteTransition(label = "eq_pulse")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "eq_phase",
    )

    Canvas(modifier = modifier.height(22.dp)) {
        val step = size.width / barCount.toFloat()
        val barW = max(2.dp.toPx(), step * 0.52f)
        val centerY = size.height / 2f
        for (i in 0 until barCount) {
            val wave = 0.25f + 0.75f * abs(sin(phase + i * 0.75f))
            val h = (wave * size.height).coerceAtLeast(4.dp.toPx())
            drawRoundRect(
                color = primary,
                topLeft = Offset(i * step + (step - barW) / 2f, centerY - h / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
        }
    }
}
