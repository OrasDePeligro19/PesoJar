package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val angleRad: Float,
    val speed: Float,
    val sizePx: Float,
    val rotationSpeed: Float,
    val color: Color,
    val isCoin: Boolean
)

/**
 * Celebratory emerald-and-gold coin/confetti burst overlay triggered whenever [burstKey]
 * increments (deposit logged, rank up, badge unlocked, or smart match saved).
 */
@Composable
fun ConfettiOverlay(
    burstKey: Int,
    modifier: Modifier = Modifier
) {
    if (burstKey <= 0) return

    val palette = remember {
        listOf(
            Color(0xFF10B981), // Bright emerald
            Color(0xFF047857), // Deep emerald
            Color(0xFFFBBF24), // Coin gold
            Color(0xFFF59E0B), // Warm amber gold
            Color(0xFF6EE7B7), // Fresh mint
            Color(0xFFFEF3C7)  // Soft cream gold
        )
    }

    val particles = remember(burstKey) {
        val rng = Random(burstKey * 997 + 13)
        List(38) {
            ConfettiParticle(
                angleRad = (rng.nextFloat() * Math.PI * 1.15 - Math.PI * 1.075).toFloat(),
                speed = 460f + rng.nextFloat() * 580f,
                sizePx = 9f + rng.nextFloat() * 11f,
                rotationSpeed = (rng.nextFloat() - 0.5f) * 620f,
                color = palette[rng.nextInt(palette.size)],
                isCoin = rng.nextFloat() < 0.35f
            )
        }
    }

    val progress = remember(burstKey) { Animatable(0f) }

    LaunchedEffect(burstKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 1250, easing = LinearEasing))
    }

    val t = progress.value
    if (t >= 1f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val originX = size.width / 2f
        val originY = size.height * 0.42f
        val gravity = 980f
        val alpha = (1f - (t * t)).coerceIn(0f, 1f)

        particles.forEach { p ->
            val vx = cos(p.angleRad) * p.speed
            val vy = sin(p.angleRad) * p.speed
            val x = originX + vx * t
            val y = originY + vy * t + 0.5f * gravity * t * t
            val drawColor = p.color.copy(alpha = alpha)

            if (p.isCoin) {
                drawCircle(
                    color = drawColor,
                    radius = p.sizePx * 0.62f,
                    center = Offset(x, y)
                )
            } else {
                rotate(degrees = p.rotationSpeed * t, pivot = Offset(x, y)) {
                    drawRoundRect(
                        color = drawColor,
                        topLeft = Offset(x - p.sizePx * 0.6f, y - p.sizePx * 0.32f),
                        size = Size(p.sizePx * 1.2f, p.sizePx * 0.64f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
            }
        }
    }
}
