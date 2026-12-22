package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.HoleCyan
import com.example.ui.theme.HoleGold
import com.example.ui.theme.HoleInk
import kotlin.math.hypot

/**
 * Tactile translucent 3D analog joystick for crisp thumb steering in Hole.io.
 */
@Composable
fun VirtualJoystick(
    accentColor: Color,
    onVectorChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 136.dp
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }
    val chevronPath = remember { Path() }

    Canvas(
        modifier = modifier
            .size(sizeDp)
            .semantics { contentDescription = "Joystick kontrolü" }
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    active = true
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val maxDist = minOf(size.width, size.height) * 0.31f

                    fun update(pos: Offset) {
                        val dx = pos.x - center.x
                        val dy = pos.y - center.y
                        val dist = hypot(dx, dy)
                        if (dist > 1f) {
                            val clamped = dist.coerceAtMost(maxDist)
                            knobOffset = Offset((dx / dist) * clamped, (dy / dist) * clamped)
                            val norm = (dist / maxDist).coerceIn(0.35f, 1f)
                            onVectorChange((dx / dist) * norm, (dy / dist) * norm)
                        } else {
                            knobOffset = Offset.Zero
                            onVectorChange(0f, 0f)
                        }
                    }

                    update(down.position)
                    down.consume()

                    while (true) {
                        val event = awaitPointerEvent()
                        val ptr = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ptr.pressed) break
                        update(ptr.position)
                        ptr.consume()
                    }
                    active = false
                    knobOffset = Offset.Zero
                    onVectorChange(0f, 0f)
                }
            }
    ) {
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val outerR = size.minDimension * 0.46f
        val knobR = size.minDimension * 0.21f

        // Frosted outer base
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x38FFFFFF), Color(0x660F172A)),
                center = center,
                radius = outerR
            ),
            radius = outerR,
            center = center
        )
        drawCircle(
            color = if (active) accentColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.55f),
            radius = outerR,
            center = center,
            style = Stroke(width = 3.5f)
        )

        // Inner directional chevrons (single reused Path!)
        val chDist = outerR * 0.72f
        val chSz = outerR * 0.12f
        val chCol = Color.White.copy(alpha = if (active) 0.75f else 0.42f)
        // Up
        chevronPath.rewind()
        chevronPath.moveTo(center.x, center.y - chDist - chSz)
        chevronPath.lineTo(center.x - chSz, center.y - chDist + chSz * 0.3f)
        chevronPath.lineTo(center.x + chSz, center.y - chDist + chSz * 0.3f)
        chevronPath.close()
        drawPath(chevronPath, chCol)
        // Down
        chevronPath.rewind()
        chevronPath.moveTo(center.x, center.y + chDist + chSz)
        chevronPath.lineTo(center.x - chSz, center.y + chDist - chSz * 0.3f)
        chevronPath.lineTo(center.x + chSz, center.y + chDist - chSz * 0.3f)
        chevronPath.close()
        drawPath(chevronPath, chCol)
        // Left
        chevronPath.rewind()
        chevronPath.moveTo(center.x - chDist - chSz, center.y)
        chevronPath.lineTo(center.x - chDist + chSz * 0.3f, center.y - chSz)
        chevronPath.lineTo(center.x - chDist + chSz * 0.3f, center.y + chSz)
        chevronPath.close()
        drawPath(chevronPath, chCol)
        // Right
        chevronPath.rewind()
        chevronPath.moveTo(center.x + chDist + chSz, center.y)
        chevronPath.lineTo(center.x + chDist - chSz * 0.3f, center.y - chSz)
        chevronPath.lineTo(center.x + chDist - chSz * 0.3f, center.y + chSz)
        chevronPath.close()
        drawPath(chevronPath, chCol)

        // Glossy 3D thumb knob
        val kCenter = center + knobOffset
        drawCircle(
            color = Color(0x55000000),
            radius = knobR * 1.04f,
            center = Offset(kCenter.x, kCenter.y + 4f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, if (active) accentColor else Color(0xFFDDE7EE)),
                center = Offset(kCenter.x - knobR * 0.25f, kCenter.y - knobR * 0.28f),
                radius = knobR * 1.3f
            ),
            radius = knobR,
            center = kCenter
        )
        drawCircle(
            color = accentColor.copy(alpha = 0.85f),
            radius = knobR * 0.45f,
            center = kCenter,
            style = Stroke(width = 3f)
        )
    }
}

/**
 * Circular Turbo Boost button with animated cooldown sweep ring.
 */
@Composable
fun TurboBoostButton(
    readyRatio: Float,
    isActive: Boolean,
    onTrigger: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isReady = readyRatio >= 0.99f
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(enabled = isReady) { onTrigger() }
            .testTag("boost_button")
            .semantics { contentDescription = "Turbo hızlanma" }
    ) {
        Surface(
            shape = CircleShape,
            color = when {
                isActive -> HoleGold
                isReady -> HoleCyan
                else -> Color(0xAA0F172A)
            },
            shadowElevation = if (isReady) 8.dp else 2.dp,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = stringResource(R.string.cd_boost_button),
                        tint = if (isActive) HoleInk else Color.White.copy(alpha = if (isReady) 1f else 0.55f),
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = stringResource(R.string.boost_label),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (isActive) HoleInk else Color.White.copy(alpha = if (isReady) 1f else 0.6f)
                    )
                }
            }
        }
        // Cooldown sweep ring
        Canvas(modifier = Modifier.size(70.dp)) {
            drawCircle(
                color = Color.White.copy(alpha = 0.25f),
                style = Stroke(width = 4f)
            )
            drawArc(
                color = if (isActive) HoleGold else HoleCyan,
                startAngle = -90f,
                sweepAngle = 360f * readyRatio.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(2f, 2f),
                size = Size(size.width - 4f, size.height - 4f),
                style = Stroke(width = 4.5f, cap = StrokeCap.Round)
            )
        }
    }
}
