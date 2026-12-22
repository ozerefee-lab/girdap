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
 * Generates wide, lively, sunlit 3D worlds with broad 4-lane boulevards,
 * parks, businesses (cafes, bakeries, markets, gas stations, offices),
 * roaming animals (dogs, cats, birds, cows), diverse trees, cruising traffic,
 * iconic world landmarks (Eiffel Tower, Colosseum, Statue of Liberty, Pyramids),
 * space planets (Mars, Moon, Saturn), and 1000+ unique procedural stage districts.
 */
object MapGenerator {
    const val WORLD_SIZE = 4420f
    private const val ROAD_WIDTH = 196f // Wide grand 4-lane boulevards!
    private const val GRID_COUNT = 7 // 7x7 giant city blocks (49 blocks!)

    private val districtPrefixes = listOf(
        "Kuzey", "Güney", "Doğu", "Batı", "Merkez", "Eski", "Yeni", "Sahil", "Park", "Yüksek",
        "Güneşli", "Yıldız", "Altın", "Gümüş", "Zümrüt", "Mavi", "Büyük", "Küçük", "Modern", "Tarihi"
    )

    private val mapBaseDistricts = mapOf(
        MapId.CITY to listOf("Meydan", "Bulvar", "Kuleler", "Bahçe", "Liman", "Tepesi", "Çarşı", "Cadde"),
        MapId.DESERT to listOf("Giza", "Vaha", "Sfenks", "Kumul", "Nil", "Tapınak", "Kervan", "Kanyon"),
        MapId.JAPAN to listOf("Shibuya", "Shinjuku", "Ginza", "Asakusa", "Akihabara", "Sakura", "Kyoto", "Harajuku"),
        MapId.SNOW to listOf("Alpler", "Buzul", "Kışlık", "Köy", "Zirve", "Çamlık", "Vadi", "Kristal"),
        MapId.NIGHT to listOf("Neon", "Siber", "Lazer", "Metro", "Plazma", "Kule", "Disko", "Vektör"),
        MapId.BEACH to listOf("Kumsal", "Palmiye", "Lagün", "Marina", "Körfez", "İskele", "Sörf", "Mercan"),
        MapId.PARIS to listOf("Eyfel", "Montmartre", "Louvre", "Seine", "Champs", "Marais", "Bastille", "Saint"),
        MapId.USA to listOf("Manhattan", "Brooklyn", "Broadway", "Queens", "Hollywood", "Miami", "SoHo", "Liberty"),
        MapId.ITALY to listOf("Kolezyum", "Roma", "Venedik", "Floransa", "Milano", "Pisa", "Napoli", "Toscana"),
        MapId.LONDON to listOf("Westminster", "Soho", "Camden", "Thames", "Kensington", "Mayfair", "Greenwich", "Tower"),
        MapId.ISTANBUL to listOf("Taksim", "Kadıköy", "Beşiktaş", "Galata", "Üsküdar", "Ortaköy", "Sultanahmet", "Bebek"),
        MapId.MARS to listOf("Kızıl Krater", "Olympus", "Valles", "Üs-Alpha", "Demir Vadi", "Toz Ovası", "Kubbe", "Kutup"),
        MapId.MOON to listOf("Krater", "Mare", "Apollo", "Sessiz Deniz", "Gümüş Tepe", "Üs-Beta", "Uydular", "Yörünge"),
        MapId.SATURN to listOf("Halka", "Titan", "Ametist", "Altın Kuşak", "Yıldız Üssü", "Bulutsu", "Buz Halkası", "Vadi")
    )

    fun districtNameFor(mapId: MapId, stageNumber: Int): String {
        val baseList = mapBaseDistricts[mapId] ?: listOf("Merkez")
        val s = (stageNumber - 1).coerceAtLeast(0)
        val base = baseList[s % baseList.size]
        val prefix = districtPrefixes[(s / baseList.size) % districtPrefixes.size]
        val zone = (s / (baseList.size * districtPrefixes.size)) + 1
        return if (zone > 1) "$prefix $base #$zone" else "$prefix $base"
    }

    fun generate(mapId: MapId, seed: Int = Random.nextInt()): WorldLayout {
        val rng = Random(seed)
        val isSpace = mapId == MapId.MARS || mapId == MapId.MOON || mapId == MapId.SATURN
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
                val isCenterPark = (row == 3 && col == 3)
                val isOtherPark = (row == 0 && col == 6) || (row == 6 && col == 0) ||
                    (row == 1 && col == 5) || (row == 5 && col == 1) ||
                    (row == 2 && col == 4) || (row == 4 && col == 2) ||
                    (row == 0 && col == 2) || (row == 6 && col == 4)
                blocks.add(
                    CityBlockRect(
                        x = bx,
                        y = by,
                        w = blockSize,
                        h = blockSize,
                        isPark = isCenterPark || isOtherPark,
                        hasPond = isCenterPark || (row == 1 && col == 5) || (row == 5 && col == 1)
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

        fun pickTreeKind(): PropKind = when (mapId) {
            MapId.BEACH, MapId.DESERT -> PropKind.PALM_TREE
            MapId.SNOW, MapId.ITALY, MapId.LONDON -> PropKind.PINE_TREE
            MapId.MARS, MapId.MOON, MapId.SATURN -> PropKind.PLANET_ROCK
            else -> when (rng.nextInt(3)) {
                0 -> PropKind.PINE_TREE
                1 -> PropKind.PALM_TREE
                else -> PropKind.TREE
            }
        }

        fun pickLandmarkKind(): PropKind = when (mapId) {
            MapId.PARIS -> PropKind.EIFFEL_TOWER
            MapId.USA -> PropKind.STATUE_LIBERTY
            MapId.ITALY -> PropKind.COLOSSEUM
            MapId.DESERT -> PropKind.PYRAMID
            MapId.JAPAN -> PropKind.TORII
            else -> PropKind.MEGA_TOWER
        }

        val personShirts = listOf(
            Color(0xFFEF4444), Color(0xFF3B82F6), Color(0xFF10B981),
            Color(0xFFF59E0B), Color(0xFFEC4899), Color(0xFF8B5CF6), Color(0xFF14B8A6)
        )
        val carColors = listOf(
            Color(0xFFEF4444), Color(0xFF3B82F6), Color(0xFF10B981),
            Color(0xFFFFFFFF), Color(0xFFF97316), Color(0xFF6366F1), Color(0xFF06B6D4)
        )
        val dogColors = listOf(Color(0xFFD97706), Color(0xFF92400E), Color(0xFFFDE68A), Color(0xFF78716C))
        val catColors = listOf(Color(0xFFF97316), Color(0xFF1F2937), Color(0xFFF1F5F9), Color(0xFF9CA3AF))

        // Populate every block
        for ((index, block) in blocks.withIndex()) {
            val pad = 26f
            // Corner street lamps / cycling traffic lights
            val corners = listOf(
                block.x + 18f to block.y + 18f,
                block.x + block.w - 18f to block.y + 18f,
                block.x + 18f to block.y + block.h - 18f,
                block.x + block.w - 18f to block.y + block.h - 18f
            )
            corners.forEachIndexed { cIdx, (cx, cy) ->
                val isTrafficCorner = (cIdx == 1 || cIdx == 2) && (index % 2 == 0)
                if (isTrafficCorner) {
                    addProp(
                        kind = PropKind.TRAFFIC_LIGHT,
                        x = cx, y = cy,
                        roof = Color(0xFF1E293B),
                        facade = Color(0xFF334155),
                        accent = Color(0xFF22C55E)
                    )
                } else {
                    addProp(
                        kind = PropKind.LAMP,
                        x = cx, y = cy,
                        roof = if (isSpace) Color(0xFF38BDF8) else Color(0xFFFEF08A),
                        facade = Color(0xFF334155),
                        accent = if (isSpace) Color(0xFF7DD3FC) else Color(0xFFFDE047)
                    )
                }
            }

            // Sidewalk scatter: cones, hydrants, bins, mailboxes, flowers, vending
            val sidewalkProps = 9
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
                    isSpace && roll < 0.45f -> addProp(PropKind.PLANET_ROCK, sx, sy, mapId.accentTreePrimary, mapId.accentTreeSecondary, scale = 0.65f)
                    roll < 0.24f -> addProp(PropKind.CONE, sx, sy, Color(0xFFFF6B00), Color(0xFFFFFFFF))
                    roll < 0.42f -> addProp(PropKind.HYDRANT, sx, sy, Color(0xFFEF4444), Color(0xFFDC2626))
                    roll < 0.62f -> addProp(PropKind.TRASH_BIN, sx, sy, Color(0xFF64748B), Color(0xFF334155), Color(0xFF94A3B8))
                    roll < 0.78f -> addProp(PropKind.MAILBOX, sx, sy, Color(0xFF2563EB), Color(0xFF1D4ED8))
                    roll < 0.88f && mapId == MapId.JAPAN -> addProp(PropKind.VENDING, sx, sy, Color(0xFFEF4444), Color(0xFFF8FAFC), Color(0xFF38BDF8))
                    else -> addProp(PropKind.FLOWER_BED, sx, sy, Color(0xFFF472B6), Color(0xFF4ADE80), Color(0xFFFACC15))
                }
            }

            // Walking & jogging people patrolling sidewalks & park paths!
            val pedCount = if (block.isPark) 9 else 7
            for (p in 0 until pedCount) {
                val horiz = p % 2 == 0
                val dir = if (rng.nextBoolean()) 1f else -1f
                val isJogger = p % 3 == 0
                val speed = (if (isJogger) 38f else 20f) + rng.nextFloat() * 14f
                val shirt = personShirts[rng.nextInt(personShirts.size)]
                val inInnerPark = block.isPark && p >= 6
                if (horiz) {
                    val py = if (inInnerPark) {
                        block.y + 68f + rng.nextFloat() * (block.h - 136f)
                    } else if (rng.nextBoolean()) block.y + 20f else block.y + block.h - 20f
                    val px = block.x + 40f + rng.nextFloat() * (block.w - 80f)
                    addProp(
                        kind = PropKind.PERSON,
                        x = px, y = py,
                        roof = if (isSpace) Color(0xFFF8FAFC) else Color(0xFFF5CBA7),
                        facade = if (isSpace) Color(0xFFE2E8F0) else shirt,
                        accent = if (isSpace) Color(0xFF38BDF8) else Color(0xFF1E293B),
                        vx = dir * speed, isMobile = true, horiz = true,
                        pMin = block.x + 28f, pMax = block.x + block.w - 28f
                    )
                } else {
                    val px = if (inInnerPark) {
                        block.x + 68f + rng.nextFloat() * (block.w - 136f)
                    } else if (rng.nextBoolean()) block.x + 20f else block.x + block.w - 20f
                    val py = block.y + 40f + rng.nextFloat() * (block.h - 80f)
                    addProp(
                        kind = PropKind.PERSON,
                        x = px, y = py,
                        roof = if (isSpace) Color(0xFFF8FAFC) else Color(0xFFF5CBA7),
                        facade = if (isSpace) Color(0xFFE2E8F0) else shirt,
                        accent = if (isSpace) Color(0xFF38BDF8) else Color(0xFF1E293B),
                        vy = dir * speed, isMobile = true, horiz = false,
                        pMin = block.y + 28f, pMax = block.y + block.h - 28f
                    )
                }
            }

            // Cute roaming animals on Earth cities & parks (dogs, cats, birds, cows!)
            if (!isSpace) {
                val animalCount = if (block.isPark) 5 else 2
                for (a in 0 until animalCount) {
                    val roll = rng.nextFloat()
                    val aKind = when {
                        block.isPark && roll < 0.25f -> PropKind.COW
                        roll < 0.50f -> PropKind.DOG
                        roll < 0.78f -> PropKind.CAT
                        else -> PropKind.BIRD
                    }
                    val ax = block.x + 48f + rng.nextFloat() * (block.w - 96f)
                    val ay = block.y + 48f + rng.nextFloat() * (block.h - 96f)
                    val dir = if (rng.nextBoolean()) 1f else -1f
                    val horiz = rng.nextBoolean()
                    val spd = when (aKind) {
                        PropKind.COW -> 11f
                        PropKind.BIRD -> 44f
                        PropKind.DOG -> 30f
                        else -> 20f
                    }
                    val aRoof = when (aKind) {
                        PropKind.DOG -> dogColors[rng.nextInt(dogColors.size)]
                        PropKind.CAT -> catColors[rng.nextInt(catColors.size)]
                        PropKind.BIRD -> Color(0xFF38BDF8)
                        else -> Color(0xFFF8FAFC)
                    }
                    val aFacade = when (aKind) {
                        PropKind.COW -> Color(0xFF1E293B)
                        PropKind.BIRD -> Color(0xFFFACC15)
                        else -> aRoof
                    }
                    addProp(
                        kind = aKind,
                        x = ax, y = ay,
                        roof = aRoof,
                        facade = aFacade,
                        accent = Color(0xFF1E293B),
                        vx = if (horiz) dir * spd else 0f,
                        vy = if (!horiz) dir * spd else 0f,
                        isMobile = true,
                        horiz = horiz,
                        pMin = (if (horiz) block.x else block.y) + 36f,
                        pMax = (if (horiz) block.x + block.w else block.y + block.h) - 36f
                    )
                }
            }

            val cx = block.x + block.w * 0.5f
            val cy = block.y + block.h * 0.5f

            if (block.isPark) {
                if (block.hasPond) {
                    val centerpiece = when {
                        index == 24 && (mapId == MapId.PARIS || mapId == MapId.USA || mapId == MapId.ITALY) -> pickLandmarkKind()
                        mapId == MapId.JAPAN -> PropKind.TORII
                        else -> PropKind.FOUNTAIN
                    }
                    addProp(
                        kind = centerpiece,
                        x = cx, y = cy,
                        roof = when (centerpiece) {
                            PropKind.EIFFEL_TOWER -> Color(0xFFB45309)
                            PropKind.STATUE_LIBERTY -> Color(0xFF2DD4BF)
                            PropKind.COLOSSEUM -> Color(0xFFE7D3B4)
                            PropKind.TORII -> Color(0xFFDC2626)
                            else -> Color(0xFF38BDF8)
                        },
                        facade = when (centerpiece) {
                            PropKind.EIFFEL_TOWER -> Color(0xFF92400E)
                            PropKind.STATUE_LIBERTY -> Color(0xFF0D9488)
                            PropKind.COLOSSEUM -> Color(0xFFD6BE9A)
                            PropKind.TORII -> Color(0xFFB91C1C)
                            else -> Color(0xFFCBD5E1)
                        },
                        accent = Color(0xFFFEF08A)
                    )
                }
                val bDist = 96f
                listOf(
                    Triple(cx, cy - bDist, 0f),
                    Triple(cx, cy + bDist, 0f),
                    Triple(cx - bDist, cy, (PI / 2).toFloat()),
                    Triple(cx + bDist, cy, (PI / 2).toFloat())
                ).forEach { (bx, by, rot) ->
                    addProp(PropKind.BENCH, bx, by, Color(0xFFB45309), Color(0xFF78350F), rot = rot)
                }
                for (t in 0 until 12) {
                    val ang = t * (2f * PI.toFloat() / 12f) + rng.nextFloat() * 0.25f
                    val dist = 132f + rng.nextFloat() * 44f
                    val tx = (cx + kotlin.math.cos(ang) * dist).coerceIn(block.x + 48f, block.x + block.w - 48f)
                    val ty = (cy + kotlin.math.sin(ang) * dist).coerceIn(block.y + 48f, block.y + block.h - 48f)
                    when {
                        mapId == MapId.DESERT && t % 2 == 0 -> addProp(PropKind.CACTUS, tx, ty, Color(0xFF2F855A), Color(0xFF276749), scale = 0.9f + rng.nextFloat() * 0.35f)
                        mapId == MapId.SNOW && t % 3 == 0 -> addProp(PropKind.SNOWMAN, tx, ty, Color(0xFFFFFFFF), Color(0xFFE2E8F0), Color(0xFFFB923C))
                        else -> addProp(
                            pickTreeKind(), tx, ty,
                            mapId.accentTreePrimary, mapId.accentTreeSecondary,
                            Color(0xFF78350F), scale = 0.85f + rng.nextFloat() * 0.4f
                        )
                    }
                }
                for (b in 0 until 10) {
                    val bx = block.x + 56f + rng.nextFloat() * (block.w - 112f)
                    val by = block.y + 56f + rng.nextFloat() * (block.h - 112f)
                    val dx = bx - cx; val dy = by - cy
                    if (dx * dx + dy * dy > 65f * 65f) {
                        addProp(PropKind.BUSH, bx, by, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                    }
                }
            } else {
                val blockType = (index + seed.and(3)) % 5
                val bPal = mapId.buildingPalettes
                val hPal = mapId.smallHousePalettes

                when (blockType) {
                    0 -> {
                        // Dramatic landmark or skyscraper + office + house + kiosk + trees
                        val p = bPal[rng.nextInt(bPal.size)]
                        val mainKind = when {
                            index % 5 == 0 -> pickLandmarkKind()
                            isSpace -> PropKind.MEGA_TOWER
                            else -> PropKind.SKYSCRAPER
                        }
                        addProp(mainKind, cx - 44f, cy - 36f, p.first, p.second, Color(0xFFFEF08A), scale = 0.96f)
                        val p2 = bPal[rng.nextInt(bPal.size)]
                        addProp(PropKind.OFFICE, cx + 100f, cy - 50f, p2.first, p2.second, Color(0xFFE0F2FE), scale = 0.90f)
                        val p3 = hPal[rng.nextInt(hPal.size)]
                        addProp(PropKind.HOUSE, cx + 80f, cy + 86f, p3.first, p3.second, Color(0xFFFEF3C7))
                        addProp(PropKind.CAFE, cx - 84f, cy + 88f, Color(0xFFEF4444), Color(0xFFFFFBEB), Color(0xFFFFFFFF))
                        addProp(pickTreeKind(), cx - 128f, cy + 54f, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                        addProp(PropKind.BUSH, cx + 12f, cy + 120f, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                    }
                    1 -> {
                        // Business plaza: Market + Bakery + Gas station + Office
                        val p1 = bPal[rng.nextInt(bPal.size)]
                        addProp(PropKind.BUILDING_TALL, cx - 78f, cy - 68f, p1.first, p1.second, Color(0xFFBAE6FD), scale = 0.92f)
                        addProp(PropKind.MARKET, cx + 82f, cy - 72f, Color(0xFF22C55E), Color(0xFFF8FAFC), Color(0xFFFACC15))
                        addProp(PropKind.GAS_STATION, cx + 76f, cy + 78f, Color(0xFFEF4444), Color(0xFFE2E8F0), Color(0xFF38BDF8))
                        addProp(PropKind.BAKERY, cx - 76f, cy + 78f, Color(0xFFF59E0B), Color(0xFFFFFBEB), Color(0xFF92400E))
                        addProp(PropKind.VENDING, cx, cy, Color(0xFF0EA5E9), Color(0xFFF8FAFC), Color(0xFFF43F5E))
                        addProp(PropKind.BENCH, cx, cy + 38f, Color(0xFFB45309), Color(0xFF78350F))
                    }
                    2 -> {
                        // Cozy neighborhood: houses + cafe + bakery + lush trees
                        val offsets = listOf(-88f to -82f, 84f to -82f, -88f to 80f, 84f to 80f)
                        offsets.forEachIndexed { oIdx, (ox, oy) ->
                            val hp = hPal[rng.nextInt(hPal.size)]
                            val kind = if (oIdx == 1) PropKind.CAFE else if (oIdx == 2) PropKind.BAKERY else PropKind.HOUSE
                            addProp(kind, cx + ox, cy + oy, hp.first, hp.second, Color(0xFFFEF3C7))
                        }
                        if (mapId == MapId.JAPAN) {
                            addProp(PropKind.TORII, cx, cy, Color(0xFFDC2626), Color(0xFF991B1B), Color(0xFFFDE047))
                        } else {
                            val mp = bPal[rng.nextInt(bPal.size)]
                            addProp(PropKind.BUILDING_MID, cx, cy, mp.first, mp.second, Color(0xFFE0F2FE), scale = 0.82f)
                        }
                        addProp(pickTreeKind(), cx, cy - 88f, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                        addProp(pickTreeKind(), cx, cy + 88f, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                        addProp(pickTreeKind(), cx - 98f, cy, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                        addProp(pickTreeKind(), cx + 98f, cy, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                    }
                    3 -> {
                        // Downtown skyscraper & office quartet
                        val p1 = bPal[rng.nextInt(bPal.size)]
                        val p2 = bPal[rng.nextInt(bPal.size)]
                        val p3 = bPal[rng.nextInt(bPal.size)]
                        val p4 = hPal[rng.nextInt(hPal.size)]
                        val leadTower = if (mapId == MapId.DESERT) PropKind.PYRAMID else PropKind.SKYSCRAPER
                        addProp(leadTower, cx - 72f, cy + 12f, p1.first, p1.second, Color(0xFFDBEAFE), scale = 0.92f)
                        addProp(PropKind.OFFICE, cx + 80f, cy - 70f, p2.first, p2.second, Color(0xFFDBEAFE), scale = 0.92f)
                        addProp(PropKind.BUILDING_MID, cx + 80f, cy + 72f, p3.first, p3.second, Color(0xFFDBEAFE))
                        addProp(PropKind.MARKET, cx - 76f, cy - 82f, p4.first, p4.second, Color(0xFFFEF3C7), scale = 0.88f)
                        addProp(pickTreeKind(), cx - 120f, cy - 52f, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                    }
                    else -> {
                        // Mixed shopping district with iconic cafe, gas station & trees
                        val p1 = bPal[rng.nextInt(bPal.size)]
                        addProp(PropKind.OFFICE, cx - 74f, cy - 70f, p1.first, p1.second, Color(0xFFBAE6FD), scale = 0.88f)
                        addProp(PropKind.CAFE, cx + 78f, cy - 72f, Color(0xFFEC4899), Color(0xFFFFF1F2), Color(0xFFFFFFFF))
                        addProp(PropKind.MARKET, cx - 74f, cy + 76f, Color(0xFF0EA5E9), Color(0xFFF8FAFC), Color(0xFFFACC15))
                        addProp(PropKind.KIOSK, cx + 82f, cy + 78f, Color(0xFFEF4444), Color(0xFFFFFBEB), Color(0xFFF59E0B))
                        addProp(pickTreeKind(), cx, cy - 22f, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                        addProp(pickTreeKind(), cx + 10f, cy + 54f, mapId.accentTreePrimary, mapId.accentTreeSecondary)
                    }
                }

                repeat(5) {
                    val bx = block.x + pad + 20f + rng.nextFloat() * (block.w - pad * 2f - 40f)
                    val by = block.y + pad + 20f + rng.nextFloat() * (block.h - pad * 2f - 40f)
                    addProp(
                        when {
                            isSpace -> PropKind.PLANET_ROCK
                            mapId == MapId.SNOW && rng.nextBoolean() -> PropKind.SNOWMAN
                            else -> PropKind.BUSH
                        },
                        bx, by,
                        if (mapId == MapId.SNOW) Color(0xFFFFFFFF) else mapId.accentTreePrimary,
                        mapId.accentTreeSecondary
                    )
                }
            }
        }

        // Wide boulevard traffic: cars, taxis, police, buses, trucks, motorbikes & space rovers!
        roadCenters.forEachIndexed { idx, rc ->
            val laneOffset = 52f
            val carCountH = if (idx == 0 || idx == roadCenters.lastIndex) 3 else 5
            for (c in 0 until carCountH) {
                val goRight = c % 2 == 0
                val laneY = rc + if (goRight) laneOffset else -laneOffset
                val startX = 180f + c * (WORLD_SIZE - 360f) / carCountH + rng.nextFloat() * 140f
                val roll = rng.nextFloat()
                val kind = when {
                    isSpace && roll < 0.55f -> PropKind.SPACE_ROVER
                    roll < 0.14f -> PropKind.BUS
                    roll < 0.28f -> PropKind.TRUCK
                    roll < 0.44f -> PropKind.MOTORBIKE
                    roll < 0.62f -> PropKind.TAXI
                    roll < 0.74f -> PropKind.POLICE
                    else -> PropKind.CAR
                }
                val color = when (kind) {
                    PropKind.TAXI -> Color(0xFFFACC15)
                    PropKind.POLICE -> Color(0xFF1E293B)
                    PropKind.BUS -> if (mapId == MapId.LONDON) Color(0xFFDC2626) else Color(0xFF2563EB)
                    PropKind.TRUCK -> Color(0xFFF8FAFC)
                    PropKind.MOTORBIKE -> Color(0xFFEF4444)
                    PropKind.SPACE_ROVER -> Color(0xFFE2E8F0)
                    else -> carColors[rng.nextInt(carColors.size)]
                }
                val speed = when (kind) {
                    PropKind.BUS, PropKind.TRUCK -> 48f
                    PropKind.MOTORBIKE -> 96f
                    PropKind.SPACE_ROVER -> 52f
                    else -> 72f
                } + rng.nextFloat() * 20f
                addProp(
                    kind = kind,
                    x = startX, y = laneY,
                    roof = color, facade = color,
                    accent = if (kind == PropKind.POLICE) Color(0xFFEF4444) else Color(0xFFBAE6FD),
                    rot = if (goRight) 0f else PI.toFloat(),
                    vx = if (goRight) speed else -speed,
                    isMobile = true, horiz = true,
                    pMin = 110f, pMax = WORLD_SIZE - 110f
                )
            }
            val carCountV = if (idx == 0 || idx == roadCenters.lastIndex) 3 else 5
            for (c in 0 until carCountV) {
                val goDown = c % 2 == 0
                val laneX = rc + if (goDown) -laneOffset else laneOffset
                val startY = 200f + c * (WORLD_SIZE - 400f) / carCountV + rng.nextFloat() * 120f
                val roll = rng.nextFloat()
                val kind = when {
                    isSpace && roll < 0.55f -> PropKind.SPACE_ROVER
                    roll < 0.14f -> PropKind.BUS
                    roll < 0.28f -> PropKind.TRUCK
                    roll < 0.44f -> PropKind.MOTORBIKE
                    roll < 0.62f -> PropKind.TAXI
                    roll < 0.74f -> PropKind.POLICE
                    else -> PropKind.CAR
                }
                val color = when (kind) {
                    PropKind.TAXI -> Color(0xFFFACC15)
                    PropKind.POLICE -> Color(0xFF1E293B)
                    PropKind.BUS -> if (mapId == MapId.LONDON) Color(0xFFDC2626) else Color(0xFF0EA5E9)
                    PropKind.TRUCK -> Color(0xFFE2E8F0)
                    PropKind.MOTORBIKE -> Color(0xFF3B82F6)
                    PropKind.SPACE_ROVER -> Color(0xFFCBD5E1)
                    else -> carColors[rng.nextInt(carColors.size)]
                }
                val speed = when (kind) {
                    PropKind.BUS, PropKind.TRUCK -> 48f
                    PropKind.MOTORBIKE -> 96f
                    PropKind.SPACE_ROVER -> 52f
                    else -> 72f
                } + rng.nextFloat() * 20f
                addProp(
                    kind = kind,
                    x = laneX, y = startY,
                    roof = color, facade = color,
                    accent = if (kind == PropKind.POLICE) Color(0xFFEF4444) else Color(0xFFBAE6FD),
                    rot = if (goDown) (PI / 2).toFloat() else (-PI / 2).toFloat(),
                    vy = if (goDown) speed else -speed,
                    isMobile = true, horiz = false,
                    pMin = 110f, pMax = WORLD_SIZE - 110f
                )
            }
        }

        // Starter cluster of tiny items + pets + strolling people right around opening plaza!
        val center = WORLD_SIZE * 0.5f
        for (i in 0 until 32) {
            val ang = i * (2f * PI.toFloat() / 32f)
            val rad = 74f + (i % 4) * 26f
            val px = center + kotlin.math.cos(ang) * rad
            val py = center + kotlin.math.sin(ang) * rad
            val kind = when (i % 5) {
                0 -> PropKind.CONE
                1 -> PropKind.TRASH_BIN
                2 -> PropKind.HYDRANT
                3 -> PropKind.MAILBOX
                else -> if (isSpace) PropKind.PLANET_ROCK else PropKind.FLOWER_BED
            }
            addProp(
                kind = kind,
                x = px, y = py,
                roof = when (kind) {
                    PropKind.CONE -> Color(0xFFFF6B00)
                    PropKind.HYDRANT -> Color(0xFFEF4444)
                    PropKind.MAILBOX -> Color(0xFF2563EB)
                    PropKind.FLOWER_BED -> Color(0xFFF472B6)
                    PropKind.PLANET_ROCK -> mapId.accentTreePrimary
                    else -> Color(0xFF64748B)
                },
                facade = if (kind == PropKind.CONE) Color(0xFFFFFFFF) else Color(0xFF334155)
            )
        }
        for (i in 0 until 10) {
            val ang = i * (2f * PI.toFloat() / 10f)
            val rad = 98f + (i % 2) * 36f
            val sx = center + kotlin.math.cos(ang) * rad
            val sy = center + kotlin.math.sin(ang) * rad
            val shirt = personShirts[i % personShirts.size]
            val dir = if (i % 2 == 0) 1f else -1f
            val kind = if (!isSpace && i % 3 == 0) {
                if (i % 2 == 0) PropKind.DOG else PropKind.CAT
            } else PropKind.PERSON
            addProp(
                kind = kind,
                x = sx, y = sy,
                roof = when (kind) {
                    PropKind.DOG -> Color(0xFFD97706)
                    PropKind.CAT -> Color(0xFFF97316)
                    else -> Color(0xFFF5CBA7)
                },
                facade = if (kind == PropKind.PERSON) shirt else Color(0xFFD97706),
                accent = Color(0xFF1E293B),
                vx = if (i % 2 == 0) dir * 22f else 0f,
                vy = if (i % 2 == 1) dir * 22f else 0f,
                isMobile = true,
                horiz = (i % 2 == 0),
                pMin = center - 190f, pMax = center + 190f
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
