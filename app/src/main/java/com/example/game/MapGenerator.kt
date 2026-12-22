package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.CityBlockRect
import com.example.data.MapId
import com.example.data.PropKind
import com.example.data.WorldLayout
import com.example.data.WorldProp
import kotlin.math.PI
import kotlin.random.Random

/**
 * Generates a bright, structured, isometric-friendly city grid with streets, crosswalks,
 * central parks, dense starter prop clusters, animated pedestrians, and cruising traffic.
 */
object MapGenerator {
    const val WORLD_SIZE = 2400f
    private const val ROAD_WIDTH = 132f
    private const val GRID_COUNT = 4 // 4x4 city blocks

    fun generate(mapId: MapId, seed: Int = Random.nextInt()): WorldLayout {
        val rng = Random(seed)
        val totalRoadSpace = (GRID_COUNT + 1) * ROAD_WIDTH
        val blockSize = (WORLD_SIZE - totalRoadSpace) / GRID_COUNT

        val roadCenters = List(GRID_COUNT + 1) { idx ->
            ROAD_WIDTH * 0.5f + idx * (blockSize + ROAD_WIDTH)
        }

        val blocks = mutableListOf<CityBlockRect>()
        for (row in 0 until GRID_COUNT) {
            for (col in 0 until GRID_COUNT) {
                val bx = ROAD_WIDTH + col * (blockSize + ROAD_WIDTH)
                val by = ROAD_WIDTH + row * (blockSize + ROAD_WIDTH)
                val isCenterPark = (row == 1 || row == 2) && (col == 1 || col == 2) && (row + col == 3)
                val isCornerPark = (row == 0 && col == 3) || (row == 3 && col == 0)
                val isPark = isCenterPark || isCornerPark
                blocks.add(
                    CityBlockRect(
                        x = bx,
                        y = by,
                        w = blockSize,
                        h = blockSize,
                        isPark = isPark,
                        hasPond = isCenterPark
                    )
                )
            }
        }

        val props = mutableListOf<WorldProp>()
        var nextId = 1

        fun addProp(
            kind: PropKind,
            x: Float,
            y: Float,
            roof: Color,
            facade: Color,
            accent: Color = Color.White,
            rot: Float = 0f,
            scale: Float = 1f,
            vx: Float = 0f,
            vy: Float = 0f,
            isMobile: Boolean = false,
            horiz: Boolean = true,
            pMin: Float = 0f,
            pMax: Float = 0f
        ) {
            props.add(
                WorldProp(
                    id = nextId++,
                    kind = kind,
                    x = x,
                    y = y,
                    width = kind.baseW * scale,
                    height = kind.baseH * scale,
                    visualHeight = kind.visualHeight * scale,
                    rotationRad = rot,
                    roofColor = roof,
                    facadeColor = facade,
                    accentColor = accent,
                    vx = vx,
                    vy = vy,
                    isMobile = isMobile,
                    patrolAxisHorizontal = horiz,
                    patrolMin = pMin,
                    patrolMax = pMax,
                    animPhase = rng.nextFloat() * (2f * PI.toFloat())
                )
            )
        }

        val personShirts = listOf(
            Color(0xFFEF4444), Color(0xFF3B82F6), Color(0xFF10B981),
            Color(0xFFF59E0B), Color(0xFFEC4899), Color(0xFF8B5CF6), Color(0xFF14B8A6)
        )
        val carColors = listOf(
            Color(0xFFEF4444), Color(0xFF3B82F6), Color(0xFF10B981),
            Color(0xFFFFFFFF), Color(0xFFF97316), Color(0xFF6366F1), Color(0xFF06B6D4)
        )

        // Populate every block
        for ((index, block) in blocks.withIndex()) {
            val pad = 26f
            // Corner street lamps (plus realistic cycling traffic lights on inner blocks!)
            val corners = listOf(
                block.x + 18f to block.y + 18f,
                block.x + block.w - 18f to block.y + 18f,
                block.x + 18f to block.y + block.h - 18f,
                block.x + block.w - 18f to block.h - 18f + block.y
            )
            corners.forEachIndexed { cIdx, (cx, cy) ->
                val isTrafficCorner = (cIdx == 1 || cIdx == 2) && (index % 2 == 0)
                if (isTrafficCorner) {
                    addProp(
                        kind = PropKind.TRAFFIC_LIGHT,
                        x = cx,
                        y = cy,
                        roof = Color(0xFF1E293B),
                        facade = Color(0xFF334155),
                        accent = Color(0xFF22C55E)
                    )
                } else {
                    addProp(
                        kind = PropKind.LAMP,
                        x = cx,
                        y = cy,
                        roof = Color(0xFFFEF08A),
                        facade = Color(0xFF334155),
                        accent = Color(0xFFFDE047)
                    )
                }
            }

            // Sidewalk scatter: cones, hydrants, bins, mailboxes, flowers
            val sidewalkProps = 14
            for (i in 0 until sidewalkProps) {
                val side = i % 4
                val t = 0.14f + rng.nextFloat() * 0.72f
                val sx: Float
                val sy: Float
                when (side) {
                    0 -> { sx = block.x + block.w * t; sy = block.y + 16f + rng.nextFloat() * 14f }
                    1 -> { sx = block.x + block.w - 16f - rng.nextFloat() * 14f; sy = block.y + block.h * t }
                    2 -> { sx = block.x + block.w * t; sy = block.y + block.h - 16f - rng.nextFloat() * 14f }
                    else -> { sx = block.x + 16f + rng.nextFloat() * 14f; sy = block.y + block.h * t }
                }
                val roll = rng.nextFloat()
                when {
                    roll < 0.25f -> addProp(PropKind.CONE, sx, sy, Color(0xFFFF6B00), Color(0xFFFFFFFF))
                    roll < 0.45f -> addProp(PropKind.HYDRANT, sx, sy, Color(0xFFEF4444), Color(0xFFDC2626))
                    roll < 0.65f -> addProp(PropKind.TRASH_BIN, sx, sy, Color(0xFF64748B), Color(0xFF334155), Color(0xFF94A3B8))
                    roll < 0.80f -> addProp(PropKind.MAILBOX, sx, sy, Color(0xFF2563EB), Color(0xFF1D4ED8))
                    roll < 0.90f && mapId == MapId.JAPAN -> addProp(PropKind.VENDING, sx, sy, Color(0xFFEF4444), Color(0xFFF8FAFC), Color(0xFF38BDF8))
                    else -> addProp(PropKind.FLOWER_BED, sx, sy, Color(0xFFF472B6), Color(0xFF4ADE80), Color(0xFFFACC15))
                }
            }

            // Walking pedestrians patrolling the sidewalk!
            val pedCount = 6
            for (p in 0 until pedCount) {
                val horiz = p % 2 == 0
                val dir = if (rng.nextBoolean()) 1f else -1f
                val speed = 26f + rng.nextFloat() * 24f
                val shirt = personShirts[rng.nextInt(personShirts.size)]
                if (horiz) {
                    val py = if (rng.nextBoolean()) block.y + 20f else block.y + block.h - 20f
                    val px = block.x + 40f + rng.nextFloat() * (block.w - 80f)
                    addProp(
                        kind = PropKind.PERSON,
                        x = px, y = py,
                        roof = Color(0xFFF5CBA7), facade = shirt, accent = Color(0xFF1E293B),
                        vx = dir * speed, isMobile = true, horiz = true,
                        pMin = block.x + 28f, pMax = block.x + block.w - 28f
                    )
                } else {
                    val px = if (rng.nextBoolean()) block.x + 20f else block.x + block.w - 20f
                    val py = block.y + 40f + rng.nextFloat() * (block.h - 80f)
                    addProp(
                        kind = PropKind.PERSON,
                        x = px, y = py,
                        roof = Color(0xFFF5CBA7), facade = shirt, accent = Color(0xFF1E293B),
                        vy = dir * speed, isMobile = true, horiz = false,
                        pMin = block.y + 28f, pMax = block.y + block.h - 28f
                    )
                }
            }

            val cx = block.x + block.w * 0.5f
            val cy = block.y + block.h * 0.5f

            if (block.isPark) {
                // Central fountain / torii / snowman plaza + lush trees, bushes, benches
                if (block.hasPond) {
                    val centerpiece = when (mapId) {
                        MapId.JAPAN -> PropKind.TORII
                        MapId.DESERT -> PropKind.FOUNTAIN
                        MapId.SNOW -> PropKind.FOUNTAIN
                        MapId.CITY -> PropKind.FOUNTAIN
                        MapId.NIGHT -> PropKind.FOUNTAIN
                        MapId.BEACH -> PropKind.FOUNTAIN
                    }
                    addProp(
                        kind = centerpiece,
                        x = cx, y = cy,
                        roof = if (mapId == MapId.JAPAN) Color(0xFFDC2626) else Color(0xFF38BDF8),
                        facade = if (mapId == MapId.JAPAN) Color(0xFFB91C1C) else Color(0xFFCBD5E1),
                        accent = Color(0xFFBAE6FD)
                    )
                }
                // Ring of benches around park plaza
                val bDist = 96f
                listOf(
                    Triple(cx, cy - bDist, 0f),
                    Triple(cx, cy + bDist, 0f),
                    Triple(cx - bDist, cy, (PI / 2).toFloat()),
                    Triple(cx + bDist, cy, (PI / 2).toFloat())
                ).forEach { (bx, by, rot) ->
                    addProp(PropKind.BENCH, bx, by, Color(0xFFB45309), Color(0xFF78350F), rot = rot)
                }
                // Trees / cacti / snowmen ring
                for (t in 0 until 12) {
                    val ang = t * (2f * PI.toFloat() / 12f) + rng.nextFloat() * 0.25f
                    val dist = 135f + rng.nextFloat() * 48f
                    val tx = (cx + kotlin.math.cos(ang) * dist).coerceIn(block.x + 48f, block.x + block.w - 48f)
                    val ty = (cy + kotlin.math.sin(ang) * dist).coerceIn(block.y + 48f, block.y + block.h - 48f)
                    when {
                        mapId == MapId.DESERT && t % 2 == 0 -> addProp(
                            PropKind.CACTUS, tx, ty, Color(0xFF2F855A), Color(0xFF276749), scale = 0.9f + rng.nextFloat() * 0.35f
                        )
                        mapId == MapId.SNOW && t % 3 == 0 -> addProp(
                            PropKind.SNOWMAN, tx, ty, Color(0xFFFFFFFF), Color(0xFFE2E8F0), Color(0xFFFB923C)
                        )
                        else -> addProp(
                            PropKind.TREE, tx, ty,
                            mapId.accentTreePrimary, mapId.accentTreeSecondary,
                            Color(0xFF78350F), scale = 0.85f + rng.nextFloat() * 0.4f
                        )
                    }
                }
                // Inner bushes & flowers
                for (b in 0 until 12) {
                    val bx = block.x + 56f + rng.nextFloat() * (block.w - 112f)
                    val by = block.y + 56f + rng.nextFloat() * (block.h - 112f)
                    val dx = bx - cx
                    val dy = by - cy
                    if (dx * dx + dy * dy > 65f * 65f) {
                        addProp(PropKind.BUSH, bx, by, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                    }
                }
            } else {
                // Urban city block — mix of skyscrapers, mid buildings, pyramids, small houses, kiosks
                val blockType = (index + seed.and(3)) % 4
                val bPal = mapId.buildingPalettes
                val hPal = mapId.smallHousePalettes

                when (blockType) {
                    0 -> {
                        // Dramatic MEGA_TOWER / Skyscraper centerpiece + mid-tower + house + kiosk
                        val p = bPal[rng.nextInt(bPal.size)]
                        val mainKind = when {
                            mapId == MapId.DESERT -> PropKind.PYRAMID
                            index % 3 == 0 -> PropKind.MEGA_TOWER
                            else -> PropKind.SKYSCRAPER
                        }
                        addProp(mainKind, cx - 44f, cy - 36f, p.first, p.second, Color(0xFFE0F2FE), scale = 0.98f)
                        val p2 = bPal[rng.nextInt(bPal.size)]
                        addProp(PropKind.BUILDING_TALL, cx + 102f, cy - 52f, p2.first, p2.second, Color(0xFFE0F2FE), scale = 0.90f)
                        val p3 = hPal[rng.nextInt(hPal.size)]
                        addProp(PropKind.HOUSE, cx + 82f, cy + 88f, p3.first, p3.second, Color(0xFFFEF3C7))
                        addProp(PropKind.KIOSK, cx - 88f, cy + 92f, Color(0xFFEF4444), Color(0xFFFFFBEB), Color(0xFFF59E0B))
                        addProp(PropKind.TREE, cx - 135f, cy + 72f, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                        addProp(PropKind.BUSH, cx + 12f, cy + 124f, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                    }
                    1 -> {
                        // 2 tall buildings + 2 small houses + park strip
                        val p1 = bPal[rng.nextInt(bPal.size)]
                        val p2 = bPal[rng.nextInt(bPal.size)]
                        addProp(
                            if (mapId == MapId.DESERT) PropKind.PYRAMID else PropKind.BUILDING_TALL,
                            cx - 80f, cy - 72f, p1.first, p1.second, Color(0xFFBAE6FD)
                        )
                        addProp(PropKind.BUILDING_MID, cx + 86f, cy + 72f, p2.first, p2.second, Color(0xFFBAE6FD))
                        val h1 = hPal[rng.nextInt(hPal.size)]
                        val h2 = hPal[rng.nextInt(hPal.size)]
                        addProp(PropKind.HOUSE, cx + 86f, cy - 82f, h1.first, h1.second, Color(0xFFFDE68A))
                        addProp(PropKind.HOUSE, cx - 86f, cy + 82f, h2.first, h2.second, Color(0xFFFDE68A))
                        addProp(PropKind.VENDING, cx, cy, Color(0xFF0EA5E9), Color(0xFFF8FAFC), Color(0xFFF43F5E))
                        addProp(PropKind.BENCH, cx, cy + 36f, Color(0xFFB45309), Color(0xFF78350F))
                    }
                    2 -> {
                        // Neighborhood of cozy houses + trees + bushes + kiosk
                        val offsets = listOf(
                            -92f to -86f, 88f to -86f,
                            -92f to 84f, 88f to 84f
                        )
                        offsets.forEach { (ox, oy) ->
                            val hp = hPal[rng.nextInt(hPal.size)]
                            addProp(PropKind.HOUSE, cx + ox, cy + oy, hp.first, hp.second, Color(0xFFFEF3C7))
                        }
                        if (mapId == MapId.JAPAN) {
                            addProp(PropKind.TORII, cx, cy, Color(0xFFDC2626), Color(0xFF991B1B), Color(0xFFFDE047))
                        } else {
                            addProp(PropKind.KIOSK, cx, cy, Color(0xFF10B981), Color(0xFFF8FAFC), Color(0xFFFACC15))
                        }
                        addProp(PropKind.TREE, cx, cy - 92f, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                        addProp(PropKind.TREE, cx, cy + 92f, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                        addProp(PropKind.TREE, cx - 102f, cy, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                        addProp(PropKind.TREE, cx + 102f, cy, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                    }
                    else -> {
                        // Downtown dense tower trio (skyscrapers + mega spire!)
                        val p1 = bPal[rng.nextInt(bPal.size)]
                        val p2 = bPal[rng.nextInt(bPal.size)]
                        val p3 = bPal[rng.nextInt(bPal.size)]
                        val leadTower = if (mapId == MapId.DESERT) PropKind.PYRAMID else PropKind.SKYSCRAPER
                        addProp(leadTower, cx - 76f, cy + 12f, p1.first, p1.second, Color(0xFFDBEAFE), scale = 0.94f)
                        addProp(PropKind.BUILDING_TALL, cx + 82f, cy - 72f, p2.first, p2.second, Color(0xFFDBEAFE), scale = 0.94f)
                        addProp(PropKind.BUILDING_MID, cx + 82f, cy + 72f, p3.first, p3.second, Color(0xFFDBEAFE))
                        addProp(PropKind.BENCH, cx - 14f, cy - 110f, Color(0xFFB45309), Color(0xFF78350F))
                        addProp(PropKind.TREE, cx - 78f, cy - 108f, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                    }
                }

                // Scatter a few bushes/crates/cones inside block gaps
                repeat(6) {
                    val bx = block.x + pad + 20f + rng.nextFloat() * (block.w - pad * 2f - 40f)
                    val by = block.y + pad + 20f + rng.nextFloat() * (block.h - pad * 2f - 40f)
                    addProp(
                        if (mapId == MapId.SNOW && rng.nextBoolean()) PropKind.SNOWMAN else PropKind.BUSH,
                        bx, by,
                        if (mapId == MapId.SNOW) Color(0xFFFFFFFF) else mapId.accentTreePrimary,
                        mapId.accentTreeSecondary
                    )
                }
            }
        }

        // Add cruising cars, taxis, police cars & buses along every avenue!
        roadCenters.forEachIndexed { idx, rc ->
            val laneOffset = 34f
            // Horizontal traffic
            val carCountH = if (idx == 0 || idx == roadCenters.lastIndex) 2 else 3
            for (c in 0 until carCountH) {
                val goRight = c % 2 == 0
                val laneY = rc + if (goRight) laneOffset else -laneOffset
                val startX = 180f + c * (WORLD_SIZE - 360f) / carCountH + rng.nextFloat() * 140f
                val roll = rng.nextFloat()
                val kind = when {
                    roll < 0.16f -> PropKind.BUS
                    roll < 0.40f -> PropKind.TAXI
                    roll < 0.54f -> PropKind.POLICE
                    else -> PropKind.CAR
                }
                val color = when (kind) {
                    PropKind.TAXI -> Color(0xFFFACC15)
                    PropKind.POLICE -> Color(0xFF1E293B)
                    PropKind.BUS -> Color(0xFF2563EB)
                    else -> carColors[rng.nextInt(carColors.size)]
                }
                val speed = (if (kind == PropKind.BUS) 78f else 118f) + rng.nextFloat() * 44f
                addProp(
                    kind = kind,
                    x = startX, y = laneY,
                    roof = color,
                    facade = color.copy(alpha = 1f),
                    accent = if (kind == PropKind.POLICE) Color(0xFFEF4444) else Color(0xFFBAE6FD),
                    rot = if (goRight) 0f else PI.toFloat(),
                    vx = if (goRight) speed else -speed,
                    isMobile = true,
                    horiz = true,
                    pMin = 92f, pMax = WORLD_SIZE - 92f
                )
            }
            // Vertical traffic
            val carCountV = if (idx == 0 || idx == roadCenters.lastIndex) 2 else 3
            for (c in 0 until carCountV) {
                val goDown = c % 2 == 0
                val laneX = rc + if (goDown) -laneOffset else laneOffset
                val startY = 200f + c * (WORLD_SIZE - 400f) / carCountV + rng.nextFloat() * 120f
                val roll = rng.nextFloat()
                val kind = when {
                    roll < 0.18f -> PropKind.BUS
                    roll < 0.42f -> PropKind.TAXI
                    roll < 0.55f -> PropKind.POLICE
                    else -> PropKind.CAR
                }
                val color = when (kind) {
                    PropKind.TAXI -> Color(0xFFFACC15)
                    PropKind.POLICE -> Color(0xFF1E293B)
                    PropKind.BUS -> Color(0xFF0EA5E9)
                    else -> carColors[rng.nextInt(carColors.size)]
                }
                val speed = (if (kind == PropKind.BUS) 78f else 118f) + rng.nextFloat() * 44f
                addProp(
                    kind = kind,
                    x = laneX, y = startY,
                    roof = color,
                    facade = color,
                    accent = if (kind == PropKind.POLICE) Color(0xFFEF4444) else Color(0xFFBAE6FD),
                    rot = if (goDown) (PI / 2).toFloat() else (-PI / 2).toFloat(),
                    vy = if (goDown) speed else -speed,
                    isMobile = true,
                    horiz = false,
                    pMin = 92f, pMax = WORLD_SIZE - 92f
                )
            }
        }

        // Guarantee extra dense cluster of tiny items right around central intersections so opening seconds pop!
        val center = WORLD_SIZE * 0.5f
        for (i in 0 until 28) {
            val ang = i * (2f * PI.toFloat() / 28f)
            val rad = 74f + (i % 4) * 26f
            val px = center + kotlin.math.cos(ang) * rad
            val py = center + kotlin.math.sin(ang) * rad
            val kind = when (i % 4) {
                0 -> PropKind.CONE
                1 -> PropKind.TRASH_BIN
                2 -> PropKind.HYDRANT
                else -> PropKind.MAILBOX
            }
            addProp(
                kind = kind,
                x = px, y = py,
                roof = when (kind) {
                    PropKind.CONE -> Color(0xFFFF6B00)
                    PropKind.HYDRANT -> Color(0xFFEF4444)
                    PropKind.MAILBOX -> Color(0xFF2563EB)
                    else -> Color(0xFF64748B)
                },
                facade = if (kind == PropKind.CONE) Color(0xFFFFFFFF) else Color(0xFF334155)
            )
        }

        return WorldLayout(
            mapId = mapId,
            worldSize = WORLD_SIZE,
            roadWidth = ROAD_WIDTH,
            roadCenters = roadCenters,
            blocks = blocks,
            props = props,
            totalEdibleProps = props.size
        )
    }
}
