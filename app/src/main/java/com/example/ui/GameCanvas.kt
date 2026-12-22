package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import com.example.data.AppScreen
import com.example.data.GraphicsQuality
import com.example.data.HoleEntity
import com.example.data.MapId
import com.example.data.PowerUpKind
import com.example.data.PropKind
import com.example.data.WorldProp
import com.example.game.Camera3D
import com.example.game.GameEngine
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Reusable scratch buffers keeping the 60/120fps 3D Canvas loop virtually allocation-free.
 */
private class RenderScratch {
    val pBuf = FloatArray(4)
    val q0 = FloatArray(4)
    val q1 = FloatArray(4)
    val q2 = FloatArray(4)
    val q3 = FloatArray(4)
    val bx = FloatArray(8)
    val by = FloatArray(8)
    val quadPath = Path()
    val triPath = Path()
    val crownPath = Path()
    val visibleProps = ArrayList<WorldProp>(256)
    val fallingProps = ArrayList<WorldProp>(32)
    val sortedHoles = ArrayList<HoleEntity>(12)
    val holeYComparator = Comparator<HoleEntity> { a, b -> a.y.compareTo(b.y) }
    val propYComparator = Comparator<WorldProp> { a, b -> a.y.compareTo(b.y) }
}

/**
 * High-performance true 3D perspective Canvas renderer for Hole.io.
 * Features zero-alloc projection buffers, frustum-culled road markings, stepped MEGA_TOWER
 * skyscrapers with spires & aviation beacons, animated intersection traffic lights,
 * vehicle headlights/taillights, realistic 3D hole abyss shafts, and atmospheric depth fog.
 */
@Composable
fun GameCanvas(
    engine: GameEngine,
    frameTick: () -> Long,
    graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    inputEnabled: Boolean,
    allowCanvasDrag: Boolean,
    onDragVector: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val camera = remember { Camera3D() }
    val scratch = remember { RenderScratch() }

    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            strokeJoin = Paint.Join.ROUND
        }
    }
    val popupPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            strokeJoin = Paint.Join.ROUND
        }
    }

    Canvas(
        modifier = modifier.pointerInput(inputEnabled, allowCanvasDrag) {
            if (!inputEnabled || !allowCanvasDrag) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val origin = down.position
                while (true) {
                    val event = awaitPointerEvent()
                    val active = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!active.pressed) {
                        onDragVector(0f, 0f)
                        break
                    }
                    if (active.positionChange() != Offset.Zero) {
                        val dx = active.position.x - origin.x
                        val dy = active.position.y - origin.y
                        val dist = hypot(dx, dy)
                        val maxPull = 76f
                        if (dist > 6f) {
                            val strength = (dist / maxPull).coerceIn(0f, 1f)
                            onDragVector((dx / dist) * strength, (dy / dist) * strength)
                        } else {
                            onDragVector(0f, 0f)
                        }
                        active.consume()
                    }
                }
                onDragVector(0f, 0f)
            }
        }
    ) {
        if (frameTick() < 0L) return@Canvas

        val w = engine.world
        val map = w.mapId
        val fogColor = map.fogColor
        val time = engine.worldTime
        val pBuf = scratch.pBuf

        val shakeX = if (engine.shakeTimer > 0f) {
            (Random.nextFloat() - 0.5f) * 2f * engine.shakeMagnitude * (engine.shakeTimer * 3f).coerceAtMost(1f)
        } else 0f
        val shakeY = if (engine.shakeTimer > 0f) {
            (Random.nextFloat() - 0.5f) * 2f * engine.shakeMagnitude * (engine.shakeTimer * 3f).coerceAtMost(1f)
        } else 0f

        // Wide, cinematic 3D camera so the view is spacious and never cramped!
        val camDist = (680f / engine.camZoom.coerceIn(0.40f, 1.15f)).coerceIn(590f, 1520f)
        camera.configure(
            targetX = engine.camX,
            targetY = engine.camY,
            distance = camDist,
            pitchRad = if (engine.screen == AppScreen.MENU) 0.72f else 0.88f,
            screenW = size.width,
            screenH = size.height,
            shakeX = shakeX,
            shakeY = shakeY
        )

        val sinPitch = sin(camera.pitchRad).coerceIn(0.45f, 0.92f)
        val vs = graphicsQuality.viewScale
        val viewSpanX = camDist * 1.48f * vs
        val viewSpanNorth = camDist * 2.15f * vs
        val viewSpanSouth = camDist * 1.20f * vs
        val minVisX = engine.camX - viewSpanX
        val maxVisX = engine.camX + viewSpanX
        val minVisY = engine.camY - viewSpanNorth
        val maxVisY = engine.camY + viewSpanSouth

        // 1. Atmospheric Sky & Distant Horizon Gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(map.skyTopColor, fogColor, lerp(fogColor, map.roadColor, 0.35f)),
                startY = 0f,
                endY = size.height * 0.52f
            ),
            size = Size(size.width, size.height)
        )
        drawRect(
            color = lerp(map.roadColor, fogColor, 0.14f),
            topLeft = Offset(0f, size.height * 0.27f),
            size = Size(size.width, size.height * 0.73f)
        )

        // 2. Ground City Plane (World Asphalt Surface)
        drawGroundQuadFast(camera, scratch, 0f, 0f, w.worldSize, w.worldSize, 0f, map.roadColor)

        // Fast frustum-culled road lane dashes (2-point projected lines — 4x faster than quad paths!)
        val dashColor = map.roadLineColor.copy(alpha = 0.62f)
        val dashStroke = (4.2f * (size.width / 1080f)).coerceIn(2.2f, 6.5f)
        val startDashX = (((minVisX - 80f) / 128f).toInt().coerceAtLeast(1) * 128f)
        val endDashX = maxVisX.coerceAtMost(w.worldSize - 110f)
        val startDashY = (((minVisY - 80f) / 128f).toInt().coerceAtLeast(1) * 128f)
        val endDashY = maxVisY.coerceAtMost(w.worldSize - 110f)

        for (rc in w.roadCenters) {
            if (rc in (minVisY - 80f)..(maxVisY + 80f)) {
                var x = startDashX
                while (x < endDashX) {
                    if (camera.projectInto(x, rc, 0.2f, scratch.q0) && camera.projectInto(x + 54f, rc, 0.2f, scratch.q1)) {
                        drawLine(dashColor, Offset(scratch.q0[0], scratch.q0[1]), Offset(scratch.q1[0], scratch.q1[1]), strokeWidth = dashStroke)
                    }
                    x += 128f
                }
            }
            if (rc in (minVisX - 80f)..(maxVisX + 80f)) {
                var y = startDashY
                while (y < endDashY) {
                    if (camera.projectInto(rc, y, 0.2f, scratch.q0) && camera.projectInto(rc, y + 54f, 0.2f, scratch.q1)) {
                        drawLine(dashColor, Offset(scratch.q0[0], scratch.q0[1]), Offset(scratch.q1[0], scratch.q1[1]), strokeWidth = dashStroke)
                    }
                    y += 128f
                }
            }
        }

        // Crosswalk zebra stripes as crisp fast lines at visible intersections
        if (graphicsQuality.drawCrosswalks) {
            val halfRoad = w.roadWidth * 0.5f
            val stripeColor = map.roadLineColor.copy(alpha = 0.85f)
            val stripeStroke = (7.5f * (size.width / 1080f)).coerceIn(3.5f, 11f)
            for (rx in w.roadCenters) {
                if (rx < minVisX - 90f || rx > maxVisX + 90f) continue
                for (ry in w.roadCenters) {
                    if (ry < minVisY - 90f || ry > maxVisY + 90f) continue
                    for (i in -2..2) {
                        val off = i * 21f
                        if (camera.projectInto(rx + off, ry - halfRoad - 16f, 0.3f, scratch.q0) && camera.projectInto(rx + off, ry - halfRoad + 4f, 0.3f, scratch.q1)) {
                            drawLine(stripeColor, Offset(scratch.q0[0], scratch.q0[1]), Offset(scratch.q1[0], scratch.q1[1]), strokeWidth = stripeStroke)
                        }
                        if (camera.projectInto(rx + off, ry + halfRoad - 4f, 0.3f, scratch.q0) && camera.projectInto(rx + off, ry + halfRoad + 16f, 0.3f, scratch.q1)) {
                            drawLine(stripeColor, Offset(scratch.q0[0], scratch.q0[1]), Offset(scratch.q1[0], scratch.q1[1]), strokeWidth = stripeStroke)
                        }
                        // Horizontal road crosswalk stripes too!
                        if (camera.projectInto(rx - halfRoad - 16f, ry + off, 0.3f, scratch.q0) && camera.projectInto(rx - halfRoad + 4f, ry + off, 0.3f, scratch.q1)) {
                            drawLine(stripeColor, Offset(scratch.q0[0], scratch.q0[1]), Offset(scratch.q1[0], scratch.q1[1]), strokeWidth = stripeStroke)
                        }
                        if (camera.projectInto(rx + halfRoad - 4f, ry + off, 0.3f, scratch.q0) && camera.projectInto(rx + halfRoad + 16f, ry + off, 0.3f, scratch.q1)) {
                            drawLine(stripeColor, Offset(scratch.q0[0], scratch.q0[1]), Offset(scratch.q1[0], scratch.q1[1]), strokeWidth = stripeStroke)
                        }
                    }
                }
            }
        }

        // 3. Elevated 3D Sidewalk Curbs & Park Lawns (with real curb drop thickness on visible sides!)
        val curbH = 6.5f
        val curbSideDark = shade(map.sidewalkEdgeColor, 0.86f)
        val pondColor = map.waterColor.copy(alpha = 0.80f)
        val rippleFrac = 0.45f + ((sin(time * 2.2f) + 1f) * 0.22f)
        val rippleColor = Color.White.copy(alpha = 0.55f)

        for (block in w.blocks) {
            if (block.x + block.w < minVisX || block.x > maxVisX) continue
            if (block.y + block.h < minVisY || block.y > maxVisY) continue

            if (graphicsQuality.drawCurbs) {
                drawGroundBoxSlabFast(
                    camera = camera,
                    scratch = scratch,
                    x = block.x,
                    y = block.y,
                    w = block.w,
                    h = block.h,
                    height = curbH,
                    topColor = map.sidewalkColor,
                    southSideColor = map.sidewalkEdgeColor,
                    sideColor = curbSideDark
                )
            } else {
                drawGroundQuadFast(camera, scratch, block.x, block.y, block.w, block.h, 0.5f, map.sidewalkColor)
            }
            val inset = 28f
            val innerColor = if (block.isPark) map.parkColor else map.groundColor
            drawGroundQuadFast(camera, scratch, block.x + inset, block.y + inset, block.w - inset * 2f, block.h - inset * 2f, if (graphicsQuality.drawCurbs) curbH + 0.3f else 0.8f, innerColor)

            if (block.isPark && block.hasPond) {
                val pcx = block.x + block.w * 0.5f
                val pcy = block.y + block.h * 0.5f
                drawGroundEllipse3DFast(camera, scratch, pcx, pcy, 82f, curbH + 0.6f, sinPitch, pondColor)
                drawGroundEllipseStroke3DFast(camera, scratch, pcx, pcy, 82f * rippleFrac, curbH + 0.9f, sinPitch, rippleColor, 2.5f)
            }
        }

        // Arena outer curb wall
        val wallThick = 24f
        val wallH = 30f
        val wallSouth = shade(map.borderColor, 0.78f)
        val wallSide = shade(map.borderColor, 0.65f)
        drawGroundBoxSlabFast(camera, scratch, -wallThick, -wallThick, w.worldSize + wallThick * 2f, wallThick, wallH, map.borderColor, wallSouth, wallSide)
        drawGroundBoxSlabFast(camera, scratch, -wallThick, w.worldSize, w.worldSize + wallThick * 2f, wallThick, wallH, map.borderColor, wallSouth, wallSide)
        drawGroundBoxSlabFast(camera, scratch, -wallThick, 0f, wallThick, w.worldSize, wallH, map.borderColor, wallSouth, wallSide)
        drawGroundBoxSlabFast(camera, scratch, w.worldSize, 0f, wallThick, w.worldSize, wallH, map.borderColor, wallSouth, wallSide)

        // 4. Drifting Soft Cloud Shadows across the 3D city for realism!
        if (graphicsQuality.drawClouds) {
            val cloudDriftX = ((time * 24f) % (w.worldSize + 800f)) - 400f
            val cloudColor = if (map == MapId.NIGHT) Color(0x0E38BDF8) else Color(0x130E1726)
            for (c in 0 until 4) {
                val cx = ((cloudDriftX + c * 740f) % (w.worldSize + 600f)) - 300f
                val cy = 320f + c * 520f
                if (cx + 220f >= minVisX && cx - 220f <= maxVisX && cy + 220f >= minVisY && cy - 220f <= maxVisY) {
                    drawGroundEllipse3DFast(camera, scratch, cx, cy, 195f, curbH + 1f, sinPitch, cloudColor)
                }
            }
        }

        // 5. Realistic 3D Black Hole Pits (sorted in-place, zero list allocation)
        val sortedHoles = scratch.sortedHoles
        sortedHoles.clear()
        var leaderScore = 0
        for (h in engine.holes) {
            sortedHoles.add(h)
            if (h.score > leaderScore) leaderScore = h.score
        }
        sortedHoles.sortWith(scratch.holeYComparator)

        for (hole in sortedHoles) {
            if (!hole.alive) continue
            if (!camera.projectInto(hole.x, hole.y, curbH * 0.5f, pBuf)) continue
            val hx = pBuf[0]
            val hy = pBuf[1]
            val depthScale = pBuf[3]
            val rx = hole.radius * depthScale
            val ry = rx * sinPitch
            if (hx + rx * 2f < 0f || hx - rx * 2f > size.width || hy + ry * 2f < 0f || hy - ry * 2f > size.height) {
                continue
            }
            val pulse = if (hole.pulseTimer > 0f) {
                1f + sin(hole.pulseTimer * 18f) * 0.09f * hole.pulseTimer
            } else 1f

            drawHolePit3DFast(
                scratch = scratch,
                center = Offset(hx, hy),
                rx = rx * pulse,
                ry = ry * pulse,
                hole = hole,
                boostActive = hole.isPlayer && engine.boostActiveTimer > 0f,
                hasShield = hole.shieldTimer > 0f && engine.screen == AppScreen.PLAYING,
                isFrozen = !hole.isPlayer && engine.freezeTimer > 0f && engine.screen == AppScreen.PLAYING,
                fastMode = !graphicsQuality.drawCurbs
            )
        }

        // 6. Single-pass partition into fallingProps & visibleProps (zero filter/sortedBy allocations!)
        val fallingProps = scratch.fallingProps
        val visibleProps = scratch.visibleProps
        fallingProps.clear()
        visibleProps.clear()
        for (prop in w.props) {
            when (prop.state) {
                WorldProp.STATE_FALLING -> fallingProps.add(prop)
                WorldProp.STATE_ALIVE -> {
                    val pad = if (prop.kind.tier >= 5) 110f else 40f
                    if (prop.x + pad >= minVisX && prop.x - pad <= maxVisX &&
                        prop.y + pad >= minVisY && prop.y - pad <= maxVisY
                    ) {
                        visibleProps.add(prop)
                    }
                }
            }
        }

        // Render falling props sinking cleanly into the hole abyss (zero clipPath GPU flush!)
        for (prop in fallingProps) {
            var owner: HoleEntity? = null
            for (h in sortedHoles) {
                if (h.id == prop.fallingByHoleId && h.alive) {
                    owner = h
                    break
                }
            }
            if (owner == null) continue
            val t = prop.fallProgress.coerceIn(0f, 1f)
            val sinkZ = -t * (prop.visualHeight * 0.85f + owner.radius * 0.55f)
            drawProp3DFast(
                camera = camera,
                scratch = scratch,
                prop = prop,
                baseZ = sinkZ,
                scaleMul = (1f - t * 0.68f).coerceAtLeast(0.22f),
                map = map,
                fogColor = fogColor,
                darken = t * 0.78f,
                sinPitch = sinPitch,
                drawShadow = false,
                drawDetails = graphicsQuality.drawDetails,
                drawWindows = graphicsQuality.drawWindows,
                time = time
            )
        }

        // 7. True 3D Depth-Sorted Alive Props (Painter's Algorithm: back/north -> front/south!)
        visibleProps.sortWith(scratch.propYComparator)
        for (prop in visibleProps) {
            val k = prop.kind
            val isRoadProp = k == PropKind.CAR || k == PropKind.TAXI || k == PropKind.POLICE || k == PropKind.BUS
            val baseZ = if (isRoadProp) 0.5f else if (graphicsQuality.drawCurbs) curbH else 0.8f
            drawProp3DFast(
                camera = camera,
                scratch = scratch,
                prop = prop,
                baseZ = baseZ,
                scaleMul = 1f,
                map = map,
                fogColor = fogColor,
                darken = 0f,
                sinPitch = sinPitch,
                drawShadow = graphicsQuality.drawShadows,
                drawDetails = graphicsQuality.drawDetails,
                drawWindows = graphicsQuality.drawWindows,
                time = time
            )
        }

        // 7b. Glowing On-Map Power-Up Pickups (Magnet, Turbo, 2X Score, Freeze)
        if (engine.powerUps.isNotEmpty()) {
            val nc = drawContext.canvas.nativeCanvas
            for (pu in engine.powerUps) {
                if (!pu.active) continue
                if (pu.x < minVisX || pu.x > maxVisX || pu.y < minVisY || pu.y > maxVisY) continue
                val bob = sin(pu.bobPhase) * 8f
                if (!camera.projectInto(pu.x, pu.y, curbH + 26f + bob, pBuf)) continue
                val px = pBuf[0]; val py = pBuf[1]; val sc = pBuf[3]
                val rad = (20f * sc).coerceIn(10f, 32f)
                if (graphicsQuality.drawCurbs) {
                    val pulse = 1.25f + sin(pu.bobPhase * 1.5f) * 0.22f
                    drawGroundEllipseStroke3DFast(camera, scratch, pu.x, pu.y, 26f * pulse, 2f, sinPitch, pu.kind.color.copy(alpha = 0.65f), 2.8f)
                    drawCircle(pu.kind.color.copy(alpha = 0.28f), rad * 1.45f, Offset(px, py))
                }
                drawCircle(pu.kind.color, rad, Offset(px, py))
                drawCircle(Color.White, rad, Offset(px, py), style = Stroke(width = (3f * sc).coerceAtLeast(1.8f)))
                popupPaint.textSize = (rad * 1.05f).coerceIn(12f, 32f)
                popupPaint.style = Paint.Style.FILL
                popupPaint.color = android.graphics.Color.WHITE
                val sym = when (pu.kind) {
                    PowerUpKind.MAGNET -> "M"
                    PowerUpKind.SPEED -> "⚡"
                    PowerUpKind.DOUBLE -> "2x"
                    PowerUpKind.FREEZE -> "❄"
                }
                nc.drawText(sym, px, py + popupPaint.textSize * 0.36f, popupPaint)
            }
        }

        // 8. Soft horizon fog veil near the top of the viewport for cinema-grade depth
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(fogColor.copy(alpha = 0.52f), Color.Transparent),
                startY = 0f,
                endY = size.height * 0.22f
            ),
            size = Size(size.width, size.height * 0.22f)
        )

        // 9. Floating nicknames & golden crown over #1 leader (fast stroke outline — zero shadow blur lag!)
        if (engine.screen != AppScreen.MENU) {
            labelPaint.textSize = (13.5f * density).coerceIn(18f, 44f)
            val nc = drawContext.canvas.nativeCanvas
            for (hole in sortedHoles) {
                if (!hole.alive) continue
                if (!camera.projectInto(hole.x, hole.y - hole.radius * 0.5f, curbH + 34f, pBuf)) continue
                val hx = pBuf[0]
                val hy = pBuf[1]
                if (hole.score > 0 && hole.score == leaderScore) {
                    drawCrown3DFast(scratch, hx, hy - 22f * density, 12f * density)
                }
                val sizeTag = when {
                    hole.radius >= 135f -> "★"
                    hole.radius >= 100f -> "2XL"
                    hole.radius >= 72f -> "XL"
                    hole.radius >= 52f -> "L"
                    hole.radius >= 36f -> "M"
                    else -> "S"
                }
                val displayName = "${hole.name} [$sizeTag]"
                labelPaint.style = Paint.Style.STROKE
                labelPaint.strokeWidth = 5f
                labelPaint.color = android.graphics.Color.argb(210, 15, 23, 42)
                nc.drawText(displayName, hx, hy, labelPaint)
                labelPaint.style = Paint.Style.FILL
                labelPaint.color = if (hole.isPlayer) android.graphics.Color.rgb(255, 232, 102) else android.graphics.Color.WHITE
                nc.drawText(displayName, hx, hy, labelPaint)
            }
        }

        // 10. Burst sparks in 3D space
        for (sp in engine.sparks) {
            if (!camera.projectInto(sp.x, sp.y, 18f + (1f - sp.life) * 34f, pBuf)) continue
            val life = sp.life.coerceIn(0f, 1f)
            drawCircle(
                color = sp.color.copy(alpha = life),
                radius = (sp.radius * pBuf[3] * life.coerceAtLeast(0.25f)).coerceAtLeast(2f),
                center = Offset(pBuf[0], pBuf[1])
            )
        }

        // 11. Floating score popups in 3D space (fast stroke outline!)
        if (engine.floatingTexts.isNotEmpty()) {
            val nc = drawContext.canvas.nativeCanvas
            for (ft in engine.floatingTexts) {
                if (!camera.projectInto(ft.x, ft.y, 44f + (1f - ft.life) * 72f, pBuf)) continue
                val alpha = (ft.life.coerceIn(0f, 1f) * 255).toInt()
                popupPaint.textSize = 18f * ft.scale * density
                popupPaint.style = Paint.Style.STROKE
                popupPaint.strokeWidth = 6f
                popupPaint.color = android.graphics.Color.argb(alpha, 15, 23, 42)
                nc.drawText(ft.text, pBuf[0], pBuf[1], popupPaint)
                popupPaint.style = Paint.Style.FILL
                popupPaint.color = android.graphics.Color.argb(
                    alpha,
                    (ft.color.red * 255).toInt(),
                    (ft.color.green * 255).toInt(),
                    (ft.color.blue * 255).toInt()
                )
                nc.drawText(ft.text, pBuf[0], pBuf[1], popupPaint)
            }
        }

        // 12. Offscreen rival directional arrows
        val indicators = engine.angleToOffscreenThreats()
        if (indicators.isNotEmpty()) {
            val edgeRadius = size.minDimension * 0.40f
            val tri = scratch.triPath
            for ((ang, isThreat, color) in indicators) {
                val ix = size.width * 0.5f + cos(ang) * edgeRadius
                val iy = size.height * 0.48f + sin(ang) * edgeRadius
                rotate(ang * 180f / PI.toFloat(), pivot = Offset(ix, iy)) {
                    val sz = if (isThreat) 14f * density else 11f * density
                    tri.rewind()
                    tri.moveTo(ix + sz, iy)
                    tri.lineTo(ix - sz * 0.7f, iy - sz * 0.75f)
                    tri.lineTo(ix - sz * 0.35f, iy)
                    tri.lineTo(ix - sz * 0.7f, iy + sz * 0.75f)
                    tri.close()
                    drawPath(tri, color = color.copy(alpha = 0.94f))
                    drawPath(tri, color = Color.White, style = Stroke(width = 2.4f))
                }
            }
        }

        // 13. Kinetic speed lines when Turbo Boost is active!
        if (engine.boostActiveTimer > 0f && engine.screen == AppScreen.PLAYING) {
            val alpha = (engine.boostActiveTimer * 0.44f).coerceIn(0f, 0.38f)
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val lineColor = Color.White.copy(alpha = alpha)
            val r1 = size.minDimension * 0.32f
            val r2 = size.maxDimension * 0.66f
            for (i in 0 until 14) {
                val a = (i * (360f / 14f) + time * 210f) * PI.toFloat() / 180f
                val ca = cos(a)
                val sa = sin(a)
                drawLine(
                    color = lineColor,
                    start = Offset(cx + ca * r1, cy + sa * r1),
                    end = Offset(cx + ca * r2, cy + sa * r2),
                    strokeWidth = 3.2f
                )
            }
        }
    }
}

private fun DrawScope.drawHolePit3DFast(
    scratch: RenderScratch,
    center: Offset,
    rx: Float,
    ry: Float,
    hole: HoleEntity,
    boostActive: Boolean,
    hasShield: Boolean,
    isFrozen: Boolean = false,
    fastMode: Boolean = false
) {
    val skin = hole.skin
    val ovalSize = Size(rx * 2f, ry * 2f)
    val topLeft = Offset(center.x - rx, center.y - ry)

    // Soft outer contact shadow & neon glow on pavement
    if (!fastMode) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    skin.glowColor.copy(alpha = if (boostActive) 0.78f else 0.42f),
                    skin.outerRim.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = center,
                radius = rx * 1.48f
            ),
            topLeft = Offset(center.x - rx * 1.42f, center.y - ry * 1.42f),
            size = Size(rx * 2.84f, ry * 2.84f)
        )
    }

    // Raised 3D bevel collar ring
    drawOval(
        color = if (isFrozen) Color(0xFF7DD3FC) else skin.outerRim,
        topLeft = Offset(center.x - rx * 1.13f, center.y - ry * 1.14f),
        size = Size(rx * 2.26f, ry * 2.28f)
    )
    if (!fastMode) {
        drawOval(
            color = skin.glowColor.copy(alpha = 0.65f),
            topLeft = Offset(center.x - rx * 1.07f, center.y - ry * 1.08f),
            size = Size(rx * 2.14f, ry * 2.16f),
            style = Stroke(width = (rx * 0.08f).coerceAtLeast(2f))
        )
    }

    // Deep cylindrical abyss shaft (zero clipPath — mathematically nested ovals!)
    drawOval(color = skin.midRim, topLeft = topLeft, size = ovalSize)
    if (!fastMode) {
        drawOval(
            color = lerp(skin.midRim, skin.innerCore, 0.44f),
            topLeft = Offset(center.x - rx * 0.90f, center.y - ry * 0.72f),
            size = Size(rx * 1.80f, ry * 1.66f)
        )
        drawOval(
            color = lerp(skin.midRim, skin.innerCore, 0.76f),
            topLeft = Offset(center.x - rx * 0.78f, center.y - ry * 0.48f),
            size = Size(rx * 1.56f, ry * 1.38f)
        )
    }
    drawOval(
        color = skin.innerCore,
        topLeft = Offset(center.x - rx * 0.64f, center.y - ry * 0.28f),
        size = Size(rx * 1.28f, ry * 1.12f)
    )

    // Specular front rim sheen
    if (!fastMode) {
        drawArc(
            color = Color.White.copy(alpha = 0.36f),
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(center.x - rx * 1.04f, center.y - ry * 1.05f),
            size = Size(rx * 2.08f, ry * 2.10f),
            style = Stroke(width = (rx * 0.055f).coerceAtLeast(1.6f))
        )
    }

    if (hasShield || isFrozen) {
        drawOval(
            color = if (isFrozen) Color(0xFFBAE6FD) else Color.White.copy(alpha = 0.88f),
            topLeft = Offset(center.x - rx * 1.24f, center.y - ry * 1.26f),
            size = Size(rx * 2.48f, ry * 2.52f),
            style = Stroke(
                width = 3.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), hole.spinAngle * 45f)
            )
        )
    }
}

private fun DrawScope.drawProp3DFast(
    camera: Camera3D,
    scratch: RenderScratch,
    prop: WorldProp,
    baseZ: Float,
    scaleMul: Float,
    map: MapId,
    fogColor: Color,
    darken: Float,
    sinPitch: Float,
    drawShadow: Boolean,
    drawDetails: Boolean,
    drawWindows: Boolean,
    time: Float
) {
    val pBuf = scratch.pBuf
    if (!camera.projectInto(prop.x, prop.y, baseZ, pBuf)) return
    val fog = camera.fogFactor(pBuf[2])
    val invD = pBuf[3]
    val cx = pBuf[0]
    val cy = pBuf[1]

    fun tint(c: Color): Color {
        val d = if (darken > 0f) shade(c, 1f - darken) else c
        return if (fog > 0f) lerp(d, fogColor, fog) else d
    }

    val w = prop.width * scaleMul
    val h = prop.height * scaleMul
    val vh = prop.visualHeight * scaleMul
    val roof = tint(prop.roofColor)
    val facade = tint(prop.facadeColor)
    val sideDark = tint(shade(prop.facadeColor, 0.68f))
    val accent = tint(prop.accentColor)
    val shadow = Color(0x3009101C)
    val contactShadow = Color(0x3E050911)

    when (prop.kind) {
        PropKind.MEGA_TOWER -> {
            if (drawShadow) {
                drawGroundQuadFast(camera, scratch, prop.x - w * 0.52f, prop.y - h * 0.52f, w * 1.04f, h * 1.04f, baseZ + 0.08f, contactShadow)
                drawGroundQuadFast(camera, scratch, prop.x - w * 0.46f + vh * 0.30f, prop.y - h * 0.46f + vh * 0.16f, w, h, baseZ + 0.12f, shadow)
            }
            val lowerH = vh * 0.62f
            val glassCol = if (map == MapId.NIGHT) tint(Color(0xEE38BDF8)) else tint(Color(0xC8D8F3FF))
            // Lower massive glass shaft
            val drewLower = drawBox3DFast(
                camera, scratch, prop.x, prop.y, baseZ, w, h, lowerH,
                topColor = shade(roof, 1.05f), frontColor = facade, sideColor = sideDark,
                drawWindows = drawWindows, windowColor = glassCol, rows = if (drawDetails) 8 else 4, drawMullions = drawDetails && (fog < 0.35f)
            )
            // Upper setback penthouse tower
            if (drewLower) {
                val upperW = w * 0.68f
                val upperD = h * 0.68f
                val upperH = vh * 0.38f
                val upperTopZ = baseZ + lowerH + upperH
                val drewUpper = drawBox3DFast(
                    camera, scratch, prop.x, prop.y, baseZ + lowerH, upperW, upperD, upperH,
                    topColor = roof, frontColor = shade(facade, 1.08f), sideColor = sideDark,
                    drawWindows = drawWindows, windowColor = if (map == MapId.NIGHT) tint(Color(0xEEFEF08A)) else glassCol, rows = if (drawDetails) 5 else 3, drawMullions = drawDetails && (fog < 0.35f)
                )
                if (drewUpper) {
                    // Rooftop AC penthouse unit
                    drawBox3DFast(
                        camera, scratch, prop.x - upperW * 0.18f, prop.y - upperD * 0.14f, upperTopZ,
                        upperW * 0.28f, upperD * 0.26f, 14f,
                        topColor = tint(Color(0xFFCBD5E1)), frontColor = tint(Color(0xFF94A3B8)), sideColor = tint(Color(0xFF64748B))
                    )
                    // Helipad & towering spire with blinking red aviation beacon!
                    if (camera.projectInto(prop.x, prop.y, upperTopZ, pBuf)) {
                        val rx = pBuf[0]; val ry = pBuf[1]; val sc = pBuf[3]
                        val hrx = upperW * 0.22f * sc
                        val hry = upperD * 0.15f * sc
                        drawOval(
                            color = tint(Color(0x99FFFFFF)),
                            topLeft = Offset(rx - hrx, ry - hry),
                            size = Size(hrx * 2f, hry * 2f),
                            style = Stroke(width = (2.6f * sc).coerceAtLeast(1.2f))
                        )
                        // Crisp helipad 'H' marking
                        if (drawDetails && sc > 0.35f) {
                            val hCol = tint(Color(0xBBFFFFFF))
                            val hs = (2.1f * sc).coerceAtLeast(1f)
                            drawLine(hCol, Offset(rx - hrx * 0.36f, ry - hry * 0.45f), Offset(rx - hrx * 0.36f, ry + hry * 0.45f), strokeWidth = hs)
                            drawLine(hCol, Offset(rx + hrx * 0.36f, ry - hry * 0.45f), Offset(rx + hrx * 0.36f, ry + hry * 0.45f), strokeWidth = hs)
                            drawLine(hCol, Offset(rx - hrx * 0.36f, ry), Offset(rx + hrx * 0.36f, ry), strokeWidth = hs)
                        }
                        if (camera.projectInto(prop.x, prop.y, upperTopZ + 62f, pBuf)) {
                            drawLine(tint(Color(0xFF475569)), Offset(rx, ry), Offset(pBuf[0], pBuf[1]), strokeWidth = (3.4f * sc).coerceAtLeast(1.6f))
                            val blinkOn = sin(time * 5.2f + prop.animPhase) > 0f
                            if (blinkOn) {
                                drawCircle(Color(0x55EF4444), (9.5f * sc).coerceAtLeast(4f), Offset(pBuf[0], pBuf[1]))
                                drawCircle(Color(0xFFFF3B30), (4.2f * sc).coerceAtLeast(2.2f), Offset(pBuf[0], pBuf[1]))
                            } else {
                                drawCircle(Color(0xFF991B1B), (3f * sc).coerceAtLeast(1.6f), Offset(pBuf[0], pBuf[1]))
                            }
                        }
                    }
                }
            }
        }
        PropKind.BUILDING_MID, PropKind.BUILDING_TALL, PropKind.SKYSCRAPER, PropKind.OFFICE,
        PropKind.HOUSE, PropKind.CAFE, PropKind.BAKERY, PropKind.MARKET, PropKind.GAS_STATION,
        PropKind.KIOSK, PropKind.VENDING -> {
            if (drawShadow) {
                drawGroundQuadFast(camera, scratch, prop.x - w * 0.52f, prop.y - h * 0.52f, w * 1.04f, h * 1.04f, baseZ + 0.08f, contactShadow)
                drawGroundQuadFast(camera, scratch, prop.x - w * 0.46f + vh * 0.30f, prop.y - h * 0.46f + vh * 0.15f, w, h, baseZ + 0.12f, shadow)
            }
            val drew = drawBox3DFast(
                camera = camera,
                scratch = scratch,
                cx = prop.x, cy = prop.y, baseZ = baseZ,
                w = w, d = h, h = vh,
                topColor = roof,
                frontColor = facade,
                sideColor = sideDark,
                drawWindows = drawWindows && (prop.kind != PropKind.KIOSK && prop.kind != PropKind.VENDING),
                windowColor = if (map == MapId.NIGHT) tint(if (prop.id % 2 == 0) Color(0xEEFEF08A) else Color(0xEEF472B6)) else tint(Color(0xBCE0F2FE)),
                rows = when (prop.kind) {
                    PropKind.SKYSCRAPER -> if (drawDetails) 8 else 4
                    PropKind.BUILDING_TALL -> if (drawDetails) 6 else 3
                    PropKind.BUILDING_MID -> if (drawDetails) 4 else 2
                    else -> 2
                },
                drawMullions = drawDetails && (fog < 0.35f) && (prop.kind == PropKind.SKYSCRAPER || prop.kind == PropKind.BUILDING_TALL),
                drawParapet = drawDetails && (prop.kind == PropKind.SKYSCRAPER || prop.kind == PropKind.BUILDING_TALL || prop.kind == PropKind.BUILDING_MID)
            )
            if (drew && drawDetails && (prop.kind == PropKind.SKYSCRAPER || prop.kind == PropKind.BUILDING_TALL)) {
                val roofZ = baseZ + vh
                // Realistic rooftop AC mechanical box & secondary vent
                drawBox3DFast(
                    camera, scratch, prop.x + w * 0.20f, prop.y - h * 0.18f, roofZ,
                    w * 0.22f, h * 0.22f, 11f,
                    topColor = tint(Color(0xFFCBD5E1)), frontColor = tint(Color(0xFF94A3B8)), sideColor = tint(Color(0xFF64748B))
                )
                if (prop.kind == PropKind.BUILDING_TALL) {
                    drawBox3DFast(
                        camera, scratch, prop.x - w * 0.22f, prop.y + h * 0.16f, roofZ,
                        w * 0.18f, h * 0.16f, 8f,
                        topColor = tint(Color(0xFF94A3B8)), frontColor = tint(Color(0xFF64748B)), sideColor = tint(Color(0xFF475569))
                    )
                }
                if (prop.kind == PropKind.SKYSCRAPER && camera.projectInto(prop.x, prop.y, roofZ, pBuf)) {
                    val rx = pBuf[0]; val ry = pBuf[1]; val sc = pBuf[3]
                    val hrx = w * 0.23f * sc
                    val hry = h * 0.16f * sc
                    drawOval(
                        color = tint(Color(0x88FFFFFF)),
                        topLeft = Offset(rx - hrx, ry - hry),
                        size = Size(hrx * 2f, hry * 2f),
                        style = Stroke(width = (2.4f * sc).coerceAtLeast(1.2f))
                    )
                    if (sc > 0.35f) {
                        val hCol = tint(Color(0xAAFFFFFF))
                        val hs = (2f * sc).coerceAtLeast(1f)
                        drawLine(hCol, Offset(rx - hrx * 0.36f, ry - hry * 0.45f), Offset(rx - hrx * 0.36f, ry + hry * 0.45f), strokeWidth = hs)
                        drawLine(hCol, Offset(rx + hrx * 0.36f, ry - hry * 0.45f), Offset(rx + hrx * 0.36f, ry + hry * 0.45f), strokeWidth = hs)
                        drawLine(hCol, Offset(rx - hrx * 0.36f, ry), Offset(rx + hrx * 0.36f, ry), strokeWidth = hs)
                    }
                    if (camera.projectInto(prop.x, prop.y, roofZ + 46f, pBuf)) {
                        drawLine(tint(Color(0xFF475569)), Offset(rx, ry), Offset(pBuf[0], pBuf[1]), strokeWidth = (3f * sc).coerceAtLeast(1.5f))
                        val blinkOn = sin(time * 4.8f + prop.animPhase) > 0.1f
                        drawCircle(
                            if (blinkOn) Color(0xFFFF3B30) else Color(0xFF7F1D1D),
                            (3.8f * sc).coerceAtLeast(2f),
                            Offset(pBuf[0], pBuf[1])
                        )
                    }
                }
            }
            if (drew && drawDetails && prop.kind == PropKind.HOUSE) {
                // Realistic pitched gable ridge line on houses
                val roofZ = baseZ + vh + 0.5f
                if (camera.projectInto(prop.x - w * 0.44f, prop.y, roofZ, scratch.q0) &&
                    camera.projectInto(prop.x + w * 0.44f, prop.y, roofZ, scratch.q1)
                ) {
                    drawLine(
                        color = shade(roof, 1.18f).copy(alpha = 0.72f),
                        start = Offset(scratch.q0[0], scratch.q0[1]),
                        end = Offset(scratch.q1[0], scratch.q1[1]),
                        strokeWidth = (3.4f * invD).coerceIn(1.5f, 5.5f)
                    )
                }
            }
            if (drew && (prop.kind == PropKind.KIOSK || prop.kind == PropKind.CAFE || prop.kind == PropKind.BAKERY)) {
                drawGroundQuadFast(camera, scratch, prop.x - w * 0.52f, prop.y + h * 0.14f, w * 1.04f, h * 0.40f, baseZ + vh * 0.52f, roof)
                drawGroundQuadFast(camera, scratch, prop.x - w * 0.44f, prop.y - h * 0.44f, w * 0.88f, h * 0.28f, baseZ + vh + 1f, accent)
            }
            if (drew && (prop.kind == PropKind.MARKET || prop.kind == PropKind.GAS_STATION)) {
                drawGroundQuadFast(camera, scratch, prop.x - w * 0.54f, prop.y - h * 0.54f, w * 1.08f, h * 0.30f, baseZ + vh + 1f, accent)
            }
        }
        PropKind.PYRAMID -> {
            if (drawShadow) {
                drawGroundQuadFast(camera, scratch, prop.x - w * 0.5f + 22f, prop.y - h * 0.5f + 12f, w, h, baseZ + 0.1f, shadow)
            }
            val hw = w * 0.5f; val hd = h * 0.5f
            if (!camera.projectInto(prop.x - hw, prop.y + hd, baseZ, scratch.q0)) return
            if (!camera.projectInto(prop.x + hw, prop.y + hd, baseZ, scratch.q1)) return
            if (!camera.projectInto(prop.x - hw, prop.y - hd, baseZ, scratch.q2)) return
            if (!camera.projectInto(prop.x + hw, prop.y - hd, baseZ, scratch.q3)) return
            if (!camera.projectInto(prop.x, prop.y, baseZ + vh, pBuf)) return
            val ax = pBuf[0]; val ay = pBuf[1]
            val tri = scratch.triPath

            tri.rewind()
            tri.moveTo(scratch.q0[0], scratch.q0[1])
            tri.lineTo(scratch.q1[0], scratch.q1[1])
            tri.lineTo(ax, ay)
            tri.close()
            drawPath(tri, facade)

            tri.rewind()
            if (prop.x > camera.targetX) {
                tri.moveTo(scratch.q2[0], scratch.q2[1])
                tri.lineTo(scratch.q0[0], scratch.q0[1])
                tri.lineTo(ax, ay)
                tri.close()
                drawPath(tri, sideDark)
            } else {
                tri.moveTo(scratch.q3[0], scratch.q3[1])
                tri.lineTo(scratch.q1[0], scratch.q1[1])
                tri.lineTo(ax, ay)
                tri.close()
                drawPath(tri, roof)
            }
            drawCircle(tint(Color(0xFFFFD166)), (5f * invD).coerceAtLeast(2f), Offset(ax, ay))
        }
        PropKind.CAR, PropKind.TAXI, PropKind.POLICE, PropKind.BUS, PropKind.TRUCK,
        PropKind.MOTORBIKE, PropKind.SPACE_ROVER -> {
            if (drawShadow) {
                drawGroundEllipse3DFast(camera, scratch, prop.x + 5f, prop.y + 4f, w * 0.52f, baseZ + 0.1f, sinPitch, shadow)
            }
            val horiz = abs(cos(prop.rotationRad)) > 0.5f
            val bw = if (horiz) w else h
            val bd = if (horiz) h else w
            // Lower chassis
            drawBox3DFast(
                camera, scratch, prop.x, prop.y, baseZ + 2f,
                bw, bd, vh * 0.55f,
                topColor = roof, frontColor = facade, sideColor = sideDark
            )
            // Upper glass cabin
            val cw = if (prop.kind == PropKind.BUS) bw * 0.90f else bw * 0.56f
            val cd = if (prop.kind == PropKind.BUS) bd * 0.88f else bd * 0.82f
            drawBox3DFast(
                camera, scratch, prop.x, prop.y, baseZ + vh * 0.55f + 2f,
                cw, cd, vh * 0.48f,
                topColor = if (prop.kind == PropKind.POLICE) tint(Color.White) else tint(shade(roof, 1.12f)),
                frontColor = tint(Color(0xFF1E293B)),
                sideColor = tint(Color(0xFF0F172A))
            )
            // Realistic warm headlights & red tail lights!
            val dirX = cos(prop.rotationRad)
            val dirY = sin(prop.rotationRad)
            val frontX = prop.x + dirX * (w * 0.52f)
            val frontY = prop.y + dirY * (w * 0.52f)
            if (camera.projectInto(frontX, frontY, baseZ + 9f, pBuf)) {
                drawCircle(Color(0xCCFEF08A), (4.2f * pBuf[3]).coerceAtLeast(2f), Offset(pBuf[0], pBuf[1]))
            }
            val backX = prop.x - dirX * (w * 0.52f)
            val backY = prop.y - dirY * (w * 0.52f)
            if (camera.projectInto(backX, backY, baseZ + 9f, pBuf)) {
                drawCircle(Color(0xCCEF4444), (3.4f * pBuf[3]).coerceAtLeast(1.8f), Offset(pBuf[0], pBuf[1]))
            }
            if (prop.kind == PropKind.POLICE) {
                val blinkRed = ((time * 7.5f).toInt() % 2 == 0)
                if (camera.projectInto(prop.x, prop.y, baseZ + vh + 5f, pBuf)) {
                    drawCircle(
                        if (blinkRed) Color(0xFFEF4444) else Color(0xFF3B82F6),
                        (4.8f * pBuf[3]).coerceAtLeast(2.5f),
                        Offset(pBuf[0], pBuf[1])
                    )
                }
            } else if (prop.kind == PropKind.TAXI) {
                if (camera.projectInto(prop.x, prop.y, baseZ + vh + 5f, pBuf)) {
                    drawCircle(Color(0xFF111827), (3.6f * pBuf[3]).coerceAtLeast(2f), Offset(pBuf[0], pBuf[1]))
                }
            }
        }
        PropKind.TREE -> {
            if (drawShadow) drawGroundEllipse3DFast(camera, scratch, prop.x + 12f, prop.y + 8f, w * 0.55f, baseZ + 0.1f, sinPitch, shadow)
            if (camera.projectInto(prop.x, prop.y, baseZ + vh * 0.48f, pBuf)) {
                drawLine(tint(Color(0xFF78350F)), Offset(cx, cy), Offset(pBuf[0], pBuf[1]), strokeWidth = (w * 0.22f * invD).coerceAtLeast(2.5f))
                val canopyX = pBuf[0]; val canopyY = pBuf[1]; val cs = pBuf[3]
                drawCircle(roof, (w * 0.54f * cs).coerceAtLeast(4f), Offset(canopyX, canopyY))
                drawCircle(facade, (w * 0.42f * cs).coerceAtLeast(3f), Offset(canopyX - w * 0.12f * cs, canopyY - w * 0.16f * cs))
                if (map == MapId.SNOW) {
                    drawCircle(tint(Color.White), (w * 0.28f * cs).coerceAtLeast(2f), Offset(canopyX, canopyY - w * 0.24f * cs))
                }
            }
        }
        PropKind.TRAFFIC_LIGHT -> {
            if (camera.projectInto(prop.x, prop.y, baseZ + vh, pBuf)) {
                val tx = pBuf[0]; val ty = pBuf[1]; val sc = pBuf[3]
                drawLine(tint(Color(0xFF334155)), Offset(cx, cy), Offset(tx, ty), strokeWidth = (3.4f * sc).coerceAtLeast(1.8f))
                drawRect(
                    color = tint(Color(0xFF0F172A)),
                    topLeft = Offset(tx - 4.5f * sc, ty - 11f * sc),
                    size = Size(9f * sc, 21f * sc)
                )
                val phase = ((time * 0.7f + prop.animPhase).toInt() % 3 + 3) % 3
                val redCol = if (phase == 0) Color(0xFFFF3B30) else Color(0xFF450A0A)
                val yelCol = if (phase == 1) Color(0xFFFFCC00) else Color(0xFF422006)
                val grnCol = if (phase == 2) Color(0xFF22C55E) else Color(0xFF052E16)
                val lr = (2.6f * sc).coerceAtLeast(1.4f)
                drawCircle(redCol, lr, Offset(tx, ty - 6.8f * sc))
                drawCircle(yelCol, lr, Offset(tx, ty - 0.6f * sc))
                drawCircle(grnCol, lr, Offset(tx, ty + 5.6f * sc))
            }
        }
        PropKind.TORII -> {
            if (drawShadow) drawGroundQuadFast(camera, scratch, prop.x - w * 0.5f + 12f, prop.y - 8f, w, 18f, baseZ + 0.1f, shadow)
            drawBox3DFast(camera, scratch, prop.x - w * 0.36f, prop.y, baseZ, 8f, 8f, vh * 0.9f, roof, facade, sideDark)
            drawBox3DFast(camera, scratch, prop.x + w * 0.36f, prop.y, baseZ, 8f, 8f, vh * 0.9f, roof, facade, sideDark)
            drawBox3DFast(camera, scratch, prop.x, prop.y, baseZ + vh * 0.85f, w * 1.24f, 16f, 10f, tint(Color(0xFF1F2937)), roof, sideDark)
        }
        PropKind.FOUNTAIN -> {
            drawGroundEllipse3DFast(camera, scratch, prop.x, prop.y, w * 0.54f, baseZ + 0.2f, sinPitch, facade)
            drawGroundEllipse3DFast(camera, scratch, prop.x, prop.y, w * 0.42f, baseZ + 4f, sinPitch, roof)
            if (camera.projectInto(prop.x, prop.y, baseZ + vh * 0.9f, pBuf)) {
                drawLine(accent, Offset(cx, cy), Offset(pBuf[0], pBuf[1]), strokeWidth = (6f * invD).coerceAtLeast(2f))
                drawCircle(Color.White.copy(alpha = 0.9f), (6f * pBuf[3]).coerceAtLeast(3f), Offset(pBuf[0], pBuf[1]))
            }
        }
        PropKind.PERSON -> {
            val stride = sin(prop.animPhase * 1.15f)
            val bob = kotlin.math.abs(stride) * 2.2f
            if (drawShadow) drawGroundEllipse3DFast(camera, scratch, prop.x + 2.5f, prop.y + 2.5f, w * 0.62f, baseZ + 0.1f, sinPitch, shadow)
            if (camera.projectInto(prop.x, prop.y, baseZ + vh * 0.62f + bob, pBuf)) {
                val ps = pBuf[3]
                val bodyTopX = pBuf[0]
                val bodyTopY = pBuf[1]
                val limbStroke = (w * 0.28f * invD).coerceAtLeast(1.8f)
                if (drawDetails) {
                    val swingX = stride * w * 0.42f * invD
                    val hipY = cy - (cy - bodyTopY) * 0.42f
                    // Swinging dark trousers legs
                    drawLine(accent, Offset(cx - swingX, cy), Offset(cx, hipY), strokeWidth = limbStroke)
                    drawLine(accent, Offset(cx + swingX, cy), Offset(cx, hipY), strokeWidth = limbStroke)
                    // Swinging arms
                    drawLine(facade, Offset(bodyTopX, bodyTopY + 1.5f * ps), Offset(bodyTopX + swingX * 0.85f, hipY), strokeWidth = (limbStroke * 0.9f).coerceAtLeast(1.5f))
                    drawLine(facade, Offset(bodyTopX, bodyTopY + 1.5f * ps), Offset(bodyTopX - swingX * 0.85f, hipY), strokeWidth = (limbStroke * 0.9f).coerceAtLeast(1.5f))
                }
                // Shirt torso
                drawLine(facade, Offset(cx, cy - (cy - bodyTopY) * 0.32f), Offset(bodyTopX, bodyTopY), strokeWidth = (w * 0.72f * invD).coerceAtLeast(3f))
                // Head + tiny hair cap for lively contrast
                val headR = (w * 0.40f * ps).coerceAtLeast(2.5f)
                val headCenter = Offset(bodyTopX, bodyTopY - headR * 0.88f)
                drawCircle(roof, headR, headCenter)
                if (drawDetails) {
                    drawCircle(accent, headR * 0.56f, Offset(headCenter.x - headR * 0.12f, headCenter.y - headR * 0.28f))
                }
            }
        }
        PropKind.LAMP -> {
            if (camera.projectInto(prop.x, prop.y, baseZ + vh, pBuf)) {
                drawLine(facade, Offset(cx, cy), Offset(pBuf[0], pBuf[1]), strokeWidth = (3f * invD).coerceAtLeast(1.5f))
                if (drawDetails || map == MapId.NIGHT) {
                    drawCircle(accent.copy(alpha = if (map == MapId.NIGHT) 0.55f else 0.35f), (12f * pBuf[3]).coerceAtLeast(3f), Offset(pBuf[0], pBuf[1]))
                }
                drawCircle(roof, (5.2f * pBuf[3]).coerceAtLeast(2f), Offset(pBuf[0], pBuf[1]))
            }
        }
        PropKind.CONE -> {
            if (camera.projectInto(prop.x, prop.y, baseZ + vh, pBuf)) {
                val tri = scratch.triPath
                tri.rewind()
                tri.moveTo(cx - w * 0.55f * invD, cy)
                tri.lineTo(cx + w * 0.55f * invD, cy)
                tri.lineTo(pBuf[0], pBuf[1])
                tri.close()
                drawPath(tri, roof)
            }
        }
        PropKind.SNOWMAN -> {
            if (camera.projectInto(prop.x, prop.y, baseZ + vh * 0.38f, pBuf)) {
                drawCircle(facade, (w * 0.52f * pBuf[3]).coerceAtLeast(3f), Offset(pBuf[0], pBuf[1]))
            }
            if (camera.projectInto(prop.x, prop.y, baseZ + vh * 0.78f, pBuf)) {
                drawCircle(roof, (w * 0.38f * pBuf[3]).coerceAtLeast(2.5f), Offset(pBuf[0], pBuf[1]))
                drawCircle(accent, (w * 0.14f * pBuf[3]).coerceAtLeast(1.5f), Offset(pBuf[0] + w * 0.2f * pBuf[3], pBuf[1]))
            }
        }
        PropKind.CACTUS -> {
            if (camera.projectInto(prop.x, prop.y, baseZ + vh, pBuf)) {
                drawLine(roof, Offset(cx, cy), Offset(pBuf[0], pBuf[1]), strokeWidth = (w * 0.44f * invD).coerceAtLeast(3f))
                drawCircle(roof, (w * 0.22f * invD).coerceAtLeast(2f), Offset(pBuf[0], pBuf[1]))
            }
        }
        PropKind.BUSH -> {
            drawCircle(roof, (w * 0.48f * invD).coerceAtLeast(3f), Offset(cx, cy - h * 0.18f * invD))
            drawCircle(facade, (w * 0.34f * invD).coerceAtLeast(2f), Offset(cx - w * 0.18f * invD, cy - h * 0.28f * invD))
        }
        PropKind.BENCH, PropKind.HYDRANT, PropKind.TRASH_BIN, PropKind.MAILBOX -> {
            drawBox3DFast(camera, scratch, prop.x, prop.y, baseZ, w, h, vh, roof, facade, sideDark)
        }
        PropKind.FLOWER_BED -> {
            drawGroundQuadFast(camera, scratch, prop.x - w * 0.5f, prop.y - h * 0.5f, w, h, baseZ + 0.5f, facade)
            drawCircle(roof, (w * 0.22f * invD).coerceAtLeast(2f), Offset(cx - w * 0.18f * invD, cy))
            drawCircle(accent, (w * 0.18f * invD).coerceAtLeast(1.8f), Offset(cx + w * 0.18f * invD, cy))
        }
        PropKind.PALM_TREE -> {
            if (drawShadow) drawGroundEllipse3DFast(camera, scratch, prop.x + 14f, prop.y + 8f, w * 0.58f, baseZ + 0.1f, sinPitch, shadow)
            if (camera.projectInto(prop.x + 6f, prop.y - 4f, baseZ + vh * 0.88f, pBuf)) {
                val tx = pBuf[0]; val ty = pBuf[1]; val cs = pBuf[3]
                drawLine(tint(Color(0xFF92400E)), Offset(cx, cy), Offset(tx, ty), strokeWidth = (w * 0.17f * invD).coerceAtLeast(2.4f))
                for (i in 0 until 5) {
                    val ang = i * (2f * PI.toFloat() / 5f) + 0.2f
                    val lx = tx + cos(ang) * w * 0.62f * cs
                    val ly = ty + sin(ang) * w * 0.42f * cs
                    drawLine(roof, Offset(tx, ty), Offset(lx, ly), strokeWidth = (w * 0.18f * cs).coerceAtLeast(2.5f))
                }
                drawCircle(facade, (w * 0.22f * cs).coerceAtLeast(2.5f), Offset(tx, ty))
            }
        }
        PropKind.PINE_TREE -> {
            if (drawShadow) drawGroundEllipse3DFast(camera, scratch, prop.x + 12f, prop.y + 8f, w * 0.46f, baseZ + 0.1f, sinPitch, shadow)
            if (camera.projectInto(prop.x, prop.y, baseZ + vh, pBuf)) {
                val tx = pBuf[0]; val ty = pBuf[1]; val tri = scratch.triPath
                drawLine(tint(Color(0xFF78350F)), Offset(cx, cy), Offset(cx, cy - (cy - ty) * 0.24f), strokeWidth = (w * 0.22f * invD).coerceAtLeast(2.2f))
                tri.rewind()
                tri.moveTo(cx - w * 0.56f * invD, cy - (cy - ty) * 0.18f)
                tri.lineTo(cx + w * 0.56f * invD, cy - (cy - ty) * 0.18f)
                tri.lineTo(tx, ty + (cy - ty) * 0.28f)
                tri.close()
                drawPath(tri, roof)
                tri.rewind()
                tri.moveTo(cx - w * 0.40f * invD, cy - (cy - ty) * 0.48f)
                tri.lineTo(cx + w * 0.40f * invD, cy - (cy - ty) * 0.48f)
                tri.lineTo(tx, ty)
                tri.close()
                drawPath(tri, shade(roof, 1.15f))
            }
        }
        PropKind.DOG, PropKind.CAT -> {
            val bounce = abs(sin(prop.animPhase * 1.4f)) * 2.4f
            if (drawShadow) drawGroundEllipse3DFast(camera, scratch, prop.x + 2f, prop.y + 2f, w * 0.52f, baseZ + 0.1f, sinPitch, shadow)
            if (camera.projectInto(prop.x, prop.y, baseZ + vh * 0.55f + bounce, pBuf)) {
                val bx = pBuf[0]; val by = pBuf[1]; val ps = pBuf[3]
                val bodyW = (w * 0.92f * ps).coerceAtLeast(4f)
                val bodyH = (h * 0.65f * ps).coerceAtLeast(3f)
                drawOval(roof, topLeft = Offset(bx - bodyW * 0.5f, by - bodyH * 0.5f), size = Size(bodyW, bodyH))
                drawCircle(roof, (w * 0.28f * ps).coerceAtLeast(2.2f), Offset(bx + bodyW * 0.36f, by - bodyH * 0.32f))
                if (prop.kind == PropKind.CAT) {
                    drawCircle(accent, (w * 0.10f * ps).coerceAtLeast(1.2f), Offset(bx + bodyW * 0.30f, by - bodyH * 0.62f))
                    drawCircle(accent, (w * 0.10f * ps).coerceAtLeast(1.2f), Offset(bx + bodyW * 0.46f, by - bodyH * 0.62f))
                }
            }
        }
        PropKind.BIRD -> {
            val flap = sin(prop.animPhase * 2.8f) * 5f
            if (camera.projectInto(prop.x, prop.y, baseZ + vh + 14f + abs(flap), pBuf)) {
                val bx = pBuf[0]; val by = pBuf[1]; val ps = pBuf[3]
                val ws = (w * 0.85f * ps).coerceAtLeast(4f)
                drawLine(roof, Offset(bx - ws, by + flap * ps), Offset(bx, by), strokeWidth = (2.8f * ps).coerceAtLeast(1.6f))
                drawLine(roof, Offset(bx + ws, by + flap * ps), Offset(bx, by), strokeWidth = (2.8f * ps).coerceAtLeast(1.6f))
                drawCircle(facade, (2.6f * ps).coerceAtLeast(1.5f), Offset(bx, by))
            }
        }
        PropKind.COW -> {
            if (drawShadow) drawGroundEllipse3DFast(camera, scratch, prop.x + 3f, prop.y + 3f, w * 0.56f, baseZ + 0.1f, sinPitch, shadow)
            drawBox3DFast(camera, scratch, prop.x, prop.y, baseZ + 3f, w * 0.88f, h * 0.72f, vh * 0.65f, roof, roof, facade)
            if (camera.projectInto(prop.x + w * 0.42f, prop.y, baseZ + vh * 0.58f, pBuf)) {
                drawCircle(roof, (w * 0.22f * pBuf[3]).coerceAtLeast(3f), Offset(pBuf[0], pBuf[1]))
                drawCircle(facade, (w * 0.11f * pBuf[3]).coerceAtLeast(1.8f), Offset(pBuf[0] - 2f, pBuf[1] - 2f))
            }
        }
        PropKind.PLANET_ROCK -> {
            if (drawShadow) drawGroundEllipse3DFast(camera, scratch, prop.x + 5f, prop.y + 4f, w * 0.52f, baseZ + 0.1f, sinPitch, shadow)
            drawBox3DFast(camera, scratch, prop.x, prop.y, baseZ, w * 0.8f, h * 0.78f, vh * 0.85f, roof, facade, sideDark)
        }
        PropKind.EIFFEL_TOWER -> {
            if (drawShadow) drawGroundEllipse3DFast(camera, scratch, prop.x + 26f, prop.y + 18f, w * 0.55f, baseZ + 0.1f, sinPitch, shadow)
            if (camera.projectInto(prop.x, prop.y, baseZ + vh, pBuf)) {
                val ax = pBuf[0]; val ay = pBuf[1]; val sc = pBuf[3]; val hw = w * 0.46f * invD
                val iron = tint(Color(0xFFB45309)); val ironDark = tint(Color(0xFF78350F))
                drawLine(ironDark, Offset(cx - hw, cy), Offset(ax, ay), strokeWidth = (6.5f * invD).coerceAtLeast(3f))
                drawLine(ironDark, Offset(cx + hw, cy), Offset(ax, ay), strokeWidth = (6.5f * invD).coerceAtLeast(3f))
                drawLine(iron, Offset(cx - hw * 0.68f, cy - (cy - ay) * 0.34f), Offset(cx + hw * 0.68f, cy - (cy - ay) * 0.34f), strokeWidth = (5f * sc).coerceAtLeast(2.5f))
                drawLine(iron, Offset(cx - hw * 0.40f, cy - (cy - ay) * 0.64f), Offset(cx + hw * 0.40f, cy - (cy - ay) * 0.64f), strokeWidth = (4f * sc).coerceAtLeast(2f))
                drawCircle(Color(0xFFFDE047), (4.5f * sc).coerceAtLeast(2.5f), Offset(ax, ay))
            }
        }
        PropKind.COLOSSEUM -> {
            if (drawShadow) drawGroundEllipse3DFast(camera, scratch, prop.x + 18f, prop.y + 12f, w * 0.55f, baseZ + 0.1f, sinPitch, shadow)
            drawGroundEllipse3DFast(camera, scratch, prop.x, prop.y, w * 0.52f, baseZ + 2f, sinPitch, tint(Color(0xFFD6BE9A)))
            drawGroundEllipse3DFast(camera, scratch, prop.x, prop.y, w * 0.50f, baseZ + vh * 0.55f, sinPitch, tint(Color(0xFFE7D3B4)))
            drawGroundEllipse3DFast(camera, scratch, prop.x, prop.y, w * 0.32f, baseZ + vh * 0.58f, sinPitch, tint(Color(0xFF9C7B56)))
            drawGroundEllipseStroke3DFast(camera, scratch, prop.x, prop.y, w * 0.48f, baseZ + vh * 0.85f, sinPitch, tint(Color(0xFFFAF0DC)), 6f)
        }
        PropKind.STATUE_LIBERTY -> {
            if (drawShadow) drawGroundEllipse3DFast(camera, scratch, prop.x + 20f, prop.y + 14f, w * 0.55f, baseZ + 0.1f, sinPitch, shadow)
            drawBox3DFast(camera, scratch, prop.x, prop.y, baseZ, w * 0.72f, h * 0.72f, vh * 0.36f, tint(Color(0xFFCBD5E1)), tint(Color(0xFF94A3B8)), tint(Color(0xFF64748B)))
            drawBox3DFast(camera, scratch, prop.x, prop.y, baseZ + vh * 0.36f, w * 0.34f, h * 0.34f, vh * 0.50f, tint(Color(0xFF2DD4BF)), tint(Color(0xFF0D9488)), tint(Color(0xFF0F766E)))
            if (camera.projectInto(prop.x + w * 0.18f, prop.y, baseZ + vh * 1.04f, pBuf)) {
                drawCircle(Color(0xFFFDE047), (7.5f * pBuf[3]).coerceAtLeast(3.5f), Offset(pBuf[0], pBuf[1]))
                drawCircle(Color(0x88F59E0B), (13f * pBuf[3]).coerceAtLeast(5f), Offset(pBuf[0], pBuf[1]))
            }
        }
    }
}

private fun DrawScope.drawBox3DFast(
    camera: Camera3D,
    scratch: RenderScratch,
    cx: Float,
    cy: Float,
    baseZ: Float,
    w: Float,
    d: Float,
    h: Float,
    topColor: Color,
    frontColor: Color,
    sideColor: Color,
    drawWindows: Boolean = false,
    windowColor: Color = Color(0xB8E0F2FE),
    rows: Int = 3,
    drawMullions: Boolean = false,
    drawParapet: Boolean = false
): Boolean {
    val hw = w * 0.5f; val hd = d * 0.5f
    val x0 = cx - hw; val x1 = cx + hw
    val y0 = cy - hd; val y1 = cy + hd
    val z0 = baseZ; val z1 = baseZ + h
    val pBuf = scratch.pBuf
    val bx = scratch.bx
    val by = scratch.by

    if (!camera.projectInto(x0, y0, z0, pBuf)) return false; bx[0] = pBuf[0]; by[0] = pBuf[1]
    if (!camera.projectInto(x1, y0, z0, pBuf)) return false; bx[1] = pBuf[0]; by[1] = pBuf[1]
    if (!camera.projectInto(x1, y1, z0, pBuf)) return false; bx[2] = pBuf[0]; by[2] = pBuf[1]
    if (!camera.projectInto(x0, y1, z0, pBuf)) return false; bx[3] = pBuf[0]; by[3] = pBuf[1]
    if (!camera.projectInto(x0, y0, z1, pBuf)) return false; bx[4] = pBuf[0]; by[4] = pBuf[1]
    if (!camera.projectInto(x1, y0, z1, pBuf)) return false; bx[5] = pBuf[0]; by[5] = pBuf[1]
    if (!camera.projectInto(x1, y1, z1, pBuf)) return false; bx[6] = pBuf[0]; by[6] = pBuf[1]
    if (!camera.projectInto(x0, y1, z1, pBuf)) return false; bx[7] = pBuf[0]; by[7] = pBuf[1]

    // Exact perspective edge check — zero side-wall popping!
    val showLeftSide = x0 > camera.targetX
    val showRightSide = x1 < camera.targetX
    if (showLeftSide) {
        drawQuadFast(scratch, bx[0], by[0], bx[3], by[3], bx[7], by[7], bx[4], by[4], sideColor)
    } else if (showRightSide) {
        drawQuadFast(scratch, bx[1], by[1], bx[2], by[2], bx[6], by[6], bx[5], by[5], sideColor)
    }

    // Shaded side-wall windows for richer true 3D depth!
    if (drawWindows && (showLeftSide || showRightSide)) {
        val sideWinCol = shade(windowColor, 0.72f)
        val bIdx0 = if (showLeftSide) 0 else 1
        val bIdx1 = if (showLeftSide) 3 else 2
        val tIdx0 = if (showLeftSide) 4 else 5
        val tIdx1 = if (showLeftSide) 7 else 6
        val sw = ((by[bIdx1] - by[tIdx1]) / (rows * 2.8f)).coerceIn(1.2f, 4.5f)
        for (r in 1..rows) {
            val f = r.toFloat() / (rows + 1)
            val lx = bx[bIdx0] + (bx[tIdx0] - bx[bIdx0]) * f
            val ly = by[bIdx0] + (by[tIdx0] - by[bIdx0]) * f
            val rx = bx[bIdx1] + (bx[tIdx1] - bx[bIdx1]) * f
            val ry = by[bIdx1] + (by[tIdx1] - by[bIdx1]) * f
            drawLine(
                color = sideWinCol,
                start = Offset(lx + (rx - lx) * 0.12f, ly + (ry - ly) * 0.12f),
                end = Offset(lx + (rx - lx) * 0.88f, ly + (ry - ly) * 0.88f),
                strokeWidth = sw
            )
        }
    }

    // South front wall facing our south-looking camera
    drawQuadFast(scratch, bx[3], by[3], bx[2], by[2], bx[6], by[6], bx[7], by[7], frontColor)

    // Reflective glass window floors + subtle lobby band & curtain-wall mullions
    if (drawWindows) {
        val sw = ((by[3] - by[7]) / (rows * 2.5f)).coerceIn(1.5f, 5.5f)
        for (r in 1..rows) {
            val f = r.toFloat() / (rows + 1)
            val lx = bx[3] + (bx[7] - bx[3]) * f
            val ly = by[3] + (by[7] - by[3]) * f
            val rx = bx[2] + (bx[6] - bx[2]) * f
            val ry = by[2] + (by[6] - by[2]) * f
            drawLine(
                color = windowColor,
                start = Offset(lx + (rx - lx) * 0.08f, ly + (ry - ly) * 0.08f),
                end = Offset(lx + (rx - lx) * 0.92f, ly + (ry - ly) * 0.92f),
                strokeWidth = sw
            )
        }
        if (drawMullions) {
            val mullColor = frontColor.copy(alpha = 0.55f)
            for (c in 1..2) {
                val f = c / 3f
                drawLine(
                    color = mullColor,
                    start = Offset(bx[3] + (bx[2] - bx[3]) * f, by[3] + (by[2] - by[3]) * f),
                    end = Offset(bx[7] + (bx[6] - bx[7]) * f, by[7] + (by[6] - by[7]) * f),
                    strokeWidth = 2f
                )
            }
            // Crisp street-level dark lobby trim
            drawLine(
                color = shade(frontColor, 0.55f),
                start = Offset(bx[3], by[3]),
                end = Offset(bx[2], by[2]),
                strokeWidth = (sw * 1.4f).coerceIn(2f, 6f)
            )
        }
    }

    // Roof top face + subtle realistic recessed concrete parapet & sunlit front rim!
    drawQuadFast(scratch, bx[4], by[4], bx[5], by[5], bx[6], by[6], bx[7], by[7], topColor)
    if (drawParapet) {
        val rim = 0.14f
        val rcx = (bx[4] + bx[5] + bx[6] + bx[7]) * 0.25f
        val rcy = (by[4] + by[5] + by[6] + by[7]) * 0.25f
        drawQuadFast(
            scratch,
            bx[4] + (rcx - bx[4]) * rim, by[4] + (rcy - by[4]) * rim,
            bx[5] + (rcx - bx[5]) * rim, by[5] + (rcy - by[5]) * rim,
            bx[6] + (rcx - bx[6]) * rim, by[6] + (rcy - by[6]) * rim,
            bx[7] + (rcx - bx[7]) * rim, by[7] + (rcy - by[7]) * rim,
            shade(topColor, 0.86f)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.28f),
            start = Offset(bx[7], by[7]),
            end = Offset(bx[6], by[6]),
            strokeWidth = 1.6f
        )
    }
    return true
}

private fun DrawScope.drawGroundQuadFast(
    camera: Camera3D,
    scratch: RenderScratch,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    z: Float,
    color: Color
) {
    if (!camera.projectInto(x, y, z, scratch.q0)) return
    if (!camera.projectInto(x + w, y, z, scratch.q1)) return
    if (!camera.projectInto(x + w, y + h, z, scratch.q2)) return
    if (!camera.projectInto(x, y + h, z, scratch.q3)) return
    drawQuadFast(
        scratch,
        scratch.q0[0], scratch.q0[1],
        scratch.q1[0], scratch.q1[1],
        scratch.q2[0], scratch.q2[1],
        scratch.q3[0], scratch.q3[1],
        color
    )
}

private fun DrawScope.drawGroundBoxSlabFast(
    camera: Camera3D,
    scratch: RenderScratch,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    height: Float,
    topColor: Color,
    southSideColor: Color,
    sideColor: Color
) {
    val bx = scratch.bx
    val by = scratch.by
    val pBuf = scratch.pBuf

    if (!camera.projectInto(x, y, 0f, pBuf)) return; bx[0] = pBuf[0]; by[0] = pBuf[1]
    if (!camera.projectInto(x + w, y, 0f, pBuf)) return; bx[1] = pBuf[0]; by[1] = pBuf[1]
    if (!camera.projectInto(x + w, y + h, 0f, pBuf)) return; bx[2] = pBuf[0]; by[2] = pBuf[1]
    if (!camera.projectInto(x, y + h, 0f, pBuf)) return; bx[3] = pBuf[0]; by[3] = pBuf[1]
    if (!camera.projectInto(x, y, height, pBuf)) return; bx[4] = pBuf[0]; by[4] = pBuf[1]
    if (!camera.projectInto(x + w, y, height, pBuf)) return; bx[5] = pBuf[0]; by[5] = pBuf[1]
    if (!camera.projectInto(x + w, y + h, height, pBuf)) return; bx[6] = pBuf[0]; by[6] = pBuf[1]
    if (!camera.projectInto(x, y + h, height, pBuf)) return; bx[7] = pBuf[0]; by[7] = pBuf[1]

    if (x > camera.targetX) {
        drawQuadFast(scratch, bx[0], by[0], bx[3], by[3], bx[7], by[7], bx[4], by[4], sideColor)
    } else if (x + w < camera.targetX) {
        drawQuadFast(scratch, bx[1], by[1], bx[2], by[2], bx[6], by[6], bx[5], by[5], sideColor)
    }
    drawQuadFast(scratch, bx[3], by[3], bx[2], by[2], bx[6], by[6], bx[7], by[7], southSideColor)
    drawQuadFast(scratch, bx[4], by[4], bx[5], by[5], bx[6], by[6], bx[7], by[7], topColor)
}

private fun DrawScope.drawGroundEllipse3DFast(
    camera: Camera3D,
    scratch: RenderScratch,
    cx: Float,
    cy: Float,
    radius: Float,
    z: Float,
    sinPitch: Float,
    color: Color
) {
    if (!camera.projectInto(cx, cy, z, scratch.pBuf)) return
    val rx = radius * scratch.pBuf[3]
    val ry = rx * sinPitch
    drawOval(color = color, topLeft = Offset(scratch.pBuf[0] - rx, scratch.pBuf[1] - ry), size = Size(rx * 2f, ry * 2f))
}

private fun DrawScope.drawGroundEllipseStroke3DFast(
    camera: Camera3D,
    scratch: RenderScratch,
    cx: Float,
    cy: Float,
    radius: Float,
    z: Float,
    sinPitch: Float,
    color: Color,
    strokeWidth: Float
) {
    if (!camera.projectInto(cx, cy, z, scratch.pBuf)) return
    val rx = radius * scratch.pBuf[3]
    val ry = rx * sinPitch
    drawOval(
        color = color,
        topLeft = Offset(scratch.pBuf[0] - rx, scratch.pBuf[1] - ry),
        size = Size(rx * 2f, ry * 2f),
        style = Stroke(strokeWidth)
    )
}

private fun DrawScope.drawQuadFast(
    scratch: RenderScratch,
    x0: Float, y0: Float,
    x1: Float, y1: Float,
    x2: Float, y2: Float,
    x3: Float, y3: Float,
    color: Color
) {
    val path = scratch.quadPath
    path.rewind()
    path.moveTo(x0, y0)
    path.lineTo(x1, y1)
    path.lineTo(x2, y2)
    path.lineTo(x3, y3)
    path.close()
    drawPath(path, color = color)
}

private fun DrawScope.drawCrown3DFast(scratch: RenderScratch, cx: Float, cy: Float, size: Float) {
    val path = scratch.crownPath
    path.rewind()
    path.moveTo(cx - size, cy + size * 0.45f)
    path.lineTo(cx - size * 1.05f, cy - size * 0.35f)
    path.lineTo(cx - size * 0.42f, cy + size * 0.08f)
    path.lineTo(cx, cy - size * 0.65f)
    path.lineTo(cx + size * 0.42f, cy + size * 0.08f)
    path.lineTo(cx + size * 1.05f, cy - size * 0.35f)
    path.lineTo(cx + size, cy + size * 0.45f)
    path.close()
    drawPath(path, color = Color(0xFFFFC300))
    drawPath(path, color = Color(0xFF78350F), style = Stroke(width = 2.2f))
}

private fun shade(color: Color, mul: Float): Color = Color(
    red = (color.red * mul).coerceIn(0f, 1f),
    green = (color.green * mul).coerceIn(0f, 1f),
    blue = (color.blue * mul).coerceIn(0f, 1f),
    alpha = color.alpha
)
