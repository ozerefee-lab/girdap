package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.data.HoleSkin
import com.example.data.SkinPattern
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared vector renderer for a glossy multi-layered Hole.io vortex skin,
 * used both in-game and inside the animated Skins Shop cards.
 */
fun DrawScope.drawHoleSkinVortex(
    center: Offset,
    radius: Float,
    skin: HoleSkin,
    spinAngleRad: Float,
    pulseScale: Float = 1f,
    hasShield: Boolean = false
) {
    val r = radius * pulseScale

    // Outer ambient glow shadow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                skin.glowColor.copy(alpha = 0.42f),
                skin.outerRim.copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = center,
            radius = r * 1.42f
        ),
        radius = r * 1.42f,
        center = center
    )

    // Raised bevel outer rim
    drawCircle(
        color = skin.outerRim,
        radius = r * 1.13f,
        center = center
    )

    // Skin pattern decorations along rim
    val spinDeg = (spinAngleRad * 180f / PI.toFloat())
    when (skin.patternType) {
        SkinPattern.RING -> {
            drawCircle(
                color = skin.glowColor.copy(alpha = 0.72f),
                radius = r * 1.07f,
                center = center,
                style = Stroke(width = (r * 0.08f).coerceAtLeast(2f))
            )
        }
        SkinPattern.DASHED -> {
            rotate(spinDeg, pivot = center) {
                drawCircle(
                    color = skin.glowColor,
                    radius = r * 1.08f,
                    center = center,
                    style = Stroke(
                        width = (r * 0.10f).coerceAtLeast(2.5f),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.34f, r * 0.24f), 0f),
                        cap = StrokeCap.Round
                    )
                )
            }
        }
        SkinPattern.SPIRAL -> {
            rotate(spinDeg, pivot = center) {
                for (i in 0 until 4) {
                    drawArc(
                        color = if (i % 2 == 0) skin.glowColor else Color.White.copy(alpha = 0.75f),
                        startAngle = i * 90f,
                        sweepAngle = 52f,
                        useCenter = false,
                        topLeft = Offset(center.x - r * 1.08f, center.y - r * 1.08f),
                        size = Size(r * 2.16f, r * 2.16f),
                        style = Stroke(width = (r * 0.11f).coerceAtLeast(2.5f), cap = StrokeCap.Round)
                    )
                }
            }
        }
        SkinPattern.STARBURST -> {
            rotate(spinDeg, pivot = center) {
                val spikes = 10
                for (i in 0 until spikes) {
                    val ang = i * (2f * PI.toFloat() / spikes)
                    val sx = center.x + cos(ang) * (r * 0.96f)
                    val sy = center.y + sin(ang) * (r * 0.96f)
                    val ex = center.x + cos(ang) * (r * 1.24f)
                    val ey = center.y + sin(ang) * (r * 1.24f)
                    drawLine(
                        color = skin.glowColor.copy(alpha = 0.85f),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = (r * 0.08f).coerceAtLeast(2f),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        SkinPattern.CROWN_GLOW -> {
            drawCircle(
                color = skin.glowColor,
                radius = r * 1.15f,
                center = center,
                style = Stroke(width = (r * 0.08f).coerceAtLeast(2f))
            )
            rotate(-spinDeg * 0.8f, pivot = center) {
                for (i in 0 until 6) {
                    val ang = i * (2f * PI.toFloat() / 6f)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.9f),
                        radius = (r * 0.075f).coerceAtLeast(2f),
                        center = Offset(
                            center.x + cos(ang) * r * 1.12f,
                            center.y + sin(ang) * r * 1.12f
                        )
                    )
                }
            }
        }
        SkinPattern.PULSE_DUAL -> {
            drawCircle(
                color = skin.glowColor.copy(alpha = 0.8f),
                radius = r * 1.18f,
                center = center,
                style = Stroke(width = (r * 0.06f).coerceAtLeast(1.8f))
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.6f),
                radius = r * 1.03f,
                center = center,
                style = Stroke(width = (r * 0.05f).coerceAtLeast(1.5f))
            )
        }
    }

    // Inner mid-wall collar (gives crisp hole lip depth!)
    drawCircle(
        color = skin.midRim,
        radius = r * 0.98f,
        center = center
    )

    // Deep abyss gradient
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                skin.innerCore,
                skin.innerCore,
                skin.midRim.copy(alpha = 0.95f)
            ),
            center = Offset(center.x, center.y + r * 0.08f),
            radius = r * 0.92f
        ),
        radius = r * 0.92f,
        center = center
    )

    // Subtle curved specular lip arc on top-inner edge
    drawArc(
        color = Color.White.copy(alpha = 0.25f),
        startAngle = 205f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(center.x - r * 1.01f, center.y - r * 1.01f),
        size = Size(r * 2.02f, r * 2.02f),
        style = Stroke(width = (r * 0.065f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
    )

    // Respawn / spawn protection shield halo
    if (hasShield) {
        drawCircle(
            color = Color(0xCCFFFFFF),
            radius = r * 1.28f,
            center = center,
            style = Stroke(
                width = (r * 0.09f).coerceAtLeast(3f),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), spinDeg * 0.6f)
            )
        )
    }
}

@Composable
fun SkinHolePreview(
    skin: HoleSkin,
    spinAngleRad: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension * 0.34f
        drawHoleSkinVortex(
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            radius = radius,
            skin = skin,
            spinAngleRad = spinAngleRad
        )
    }
}
