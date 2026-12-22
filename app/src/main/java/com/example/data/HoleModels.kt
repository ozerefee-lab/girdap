package com.example.data

import androidx.compose.ui.graphics.Color

enum class GameMode(val durationSec: Float) {
    CLASSIC(120f),
    BATTLE(120f),
    SOLO(120f),
    BLITZ(60f)
}

enum class GraphicsQuality(
    val viewScale: Float,
    val drawShadows: Boolean,
    val drawClouds: Boolean,
    val drawCrosswalks: Boolean,
    val drawDetails: Boolean,
    val drawWindows: Boolean,
    val drawCurbs: Boolean,
    val maxSparks: Int
) {
    ULTRA_LOW(0.56f, false, false, false, false, false, false, 20),
    LOW(0.68f, false, false, false, false, true, true, 40),
    MEDIUM(0.88f, true, false, true, true, true, true, 70),
    HIGH(1.0f, true, true, true, true, true, true, 100)
}

enum class TrailStyle(val accentColor: Color) {
    NONE(Color.Transparent),
    SPARK(Color(0xFF2EC4B6)),
    STAR(Color(0xFFFFD166)),
    FIRE(Color(0xFFFF6D00)),
    ICE(Color(0xFF7DD3FC))
}

enum class PowerUpKind(val label: String, val color: Color) {
    MAGNET("MIKNATIS", Color(0xFFA855F7)),
    SPEED("TURBO", Color(0xFFF59E0B)),
    DOUBLE("2X", Color(0xFF22C55E)),
    FREEZE("BUZ", Color(0xFF38BDF8))
}

class MapPowerUp(
    val id: Int,
    val kind: PowerUpKind,
    var x: Float,
    var y: Float,
    var active: Boolean = true,
    var bobPhase: Float = 0f
)

data class MissionDef(
    val id: String,
    val title: String,
    val target: Int,
    val rewardCoins: Int
)

data class BadgeDef(
    val id: String,
    val title: String,
    val desc: String,
    val color: Color
)

enum class MapId(
    val groundColor: Color,
    val roadColor: Color,
    val roadLineColor: Color,
    val sidewalkColor: Color,
    val sidewalkEdgeColor: Color,
    val parkColor: Color,
    val parkBorderColor: Color,
    val waterColor: Color,
    val accentTreePrimary: Color,
    val accentTreeSecondary: Color,
    val buildingPalettes: List<Pair<Color, Color>>, // roof, facade
    val smallHousePalettes: List<Pair<Color, Color>>,
    val previewSwatch: Color,
    val borderColor: Color,
    val skyTopColor: Color,
    val fogColor: Color
) {
    CITY(
        groundColor = Color(0xFFDCE4EC),
        roadColor = Color(0xFF425165),
        roadLineColor = Color(0xFFF1F5F9),
        sidewalkColor = Color(0xFFEBEFF4),
        sidewalkEdgeColor = Color(0xFFCBD5E1),
        parkColor = Color(0xFF71D370),
        parkBorderColor = Color(0xFF53AE52),
        waterColor = Color(0xFF38BDF8),
        accentTreePrimary = Color(0xFF2EA04B),
        accentTreeSecondary = Color(0xFF4CC36A),
        buildingPalettes = listOf(
            Color(0xFF5B9BD5) to Color(0xFF3E7CB1),
            Color(0xFFEF6C57) to Color(0xFFD4523E),
            Color(0xFFF6BD60) to Color(0xFFD99E42),
            Color(0xFF7F9CF5) to Color(0xFF5E7CE2),
            Color(0xFF4FD1C5) to Color(0xFF31A89D),
            Color(0xFFF194B4) to Color(0xFFD16D91),
            Color(0xFF94A3B8) to Color(0xFF64748B)
        ),
        smallHousePalettes = listOf(
            Color(0xFFE76F51) to Color(0xFFFDF3E7),
            Color(0xFF457B9D) to Color(0xFFF1F5F9),
            Color(0xFF2A9D8F) to Color(0xFFF4F9F4),
            Color(0xFFF4A261) to Color(0xFFFFF8EE)
        ),
        previewSwatch = Color(0xFF4FD1C5),
        borderColor = Color(0xFF334155),
        skyTopColor = Color(0xFF7CC4FA),
        fogColor = Color(0xFFD6EAFA)
    ),
    DESERT(
        groundColor = Color(0xFFF3D5A5),
        roadColor = Color(0xFFBA8D5B),
        roadLineColor = Color(0xFFFFEED0),
        sidewalkColor = Color(0xFFF7E1B8),
        sidewalkEdgeColor = Color(0xFFD8B580),
        parkColor = Color(0xFF83C978),
        parkBorderColor = Color(0xFF5FA654),
        waterColor = Color(0xFF22D3EE),
        accentTreePrimary = Color(0xFF2F855A),
        accentTreeSecondary = Color(0xFF48BB78),
        buildingPalettes = listOf(
            Color(0xFFE5A96C) to Color(0xFFC88B4E),
            Color(0xFFD97757) to Color(0xFFB8593B),
            Color(0xFFECBE7A) to Color(0xFFD19F58),
            Color(0xFFF2D0A4) to Color(0xFFD6B080),
            Color(0xFF6BA6A8) to Color(0xFF4A8385)
        ),
        smallHousePalettes = listOf(
            Color(0xFFD97757) to Color(0xFFFCEBD2),
            Color(0xFFCA8A04) to Color(0xFFFFF4DC),
            Color(0xFF0D9488) to Color(0xFFF8E6CE)
        ),
        previewSwatch = Color(0xFFF4A261),
        borderColor = Color(0xFF9C6639),
        skyTopColor = Color(0xFFFBBF72),
        fogColor = Color(0xFFFBE5C3)
    ),
    JAPAN(
        groundColor = Color(0xFFE8E2D9),
        roadColor = Color(0xFF4A4E59),
        roadLineColor = Color(0xFFFFE4EC),
        sidewalkColor = Color(0xFFF5EFE6),
        sidewalkEdgeColor = Color(0xFFD5CCC0),
        parkColor = Color(0xFF91D18B),
        parkBorderColor = Color(0xFF6FB369),
        waterColor = Color(0xFF60C5F1),
        accentTreePrimary = Color(0xFFFF9EC4),
        accentTreeSecondary = Color(0xFFFFC1DB),
        buildingPalettes = listOf(
            Color(0xFFDC2626) to Color(0xFFFDF2E9),
            Color(0xFF334155) to Color(0xFFECE6DC),
            Color(0xFFD9466E) to Color(0xFFF5ECE8),
            Color(0xFF4B5563) to Color(0xFF6B7280),
            Color(0xFF2563EB) to Color(0xFFF1F5F9)
        ),
        smallHousePalettes = listOf(
            Color(0xFFB91C1C) to Color(0xFFFFF5EE),
            Color(0xFF374151) to Color(0xFFF5F0E6),
            Color(0xFFEC4899) to Color(0xFFFFF1F5)
        ),
        previewSwatch = Color(0xFFFF8AB8),
        borderColor = Color(0xFF5D4037),
        skyTopColor = Color(0xFFFFB5D0),
        fogColor = Color(0xFFFFE8F0)
    ),
    SNOW(
        groundColor = Color(0xFFEEF6FC),
        roadColor = Color(0xFF64788E),
        roadLineColor = Color(0xFFFFFFFF),
        sidewalkColor = Color(0xFFF7FBFF),
        sidewalkEdgeColor = Color(0xFFCEE0EE),
        parkColor = Color(0xFFDCEEFB),
        parkBorderColor = Color(0xFFB6D7EE),
        waterColor = Color(0xFF7DD3FC),
        accentTreePrimary = Color(0xFF1E6F5C),
        accentTreeSecondary = Color(0xFFEAF7FF),
        buildingPalettes = listOf(
            Color(0xFF3B82F6) to Color(0xFF2563EB),
            Color(0xFFEF4444) to Color(0xFFF8FAFC),
            Color(0xFF8B5CF6) to Color(0xFF6D28D9),
            Color(0xFF14B8A6) to Color(0xFF0F766E),
            Color(0xFF60A5FA) to Color(0xFFE2E8F0)
        ),
        smallHousePalettes = listOf(
            Color(0xFF8B4513) to Color(0xFFD99A6C),
            Color(0xFFDC2626) to Color(0xFFF8FAFC),
            Color(0xFF0284C7) to Color(0xFFEFF6FF)
        ),
        previewSwatch = Color(0xFF7DD3FC),
        borderColor = Color(0xFF475569),
        skyTopColor = Color(0xFF93C5FD),
        fogColor = Color(0xFFE6F2FC)
    ),
    NIGHT(
        groundColor = Color(0xFF1E293B),
        roadColor = Color(0xFF0F172A),
        roadLineColor = Color(0xFF38BDF8),
        sidewalkColor = Color(0xFF334155),
        sidewalkEdgeColor = Color(0xFF1E293B),
        parkColor = Color(0xFF14532D),
        parkBorderColor = Color(0xFF22C55E),
        waterColor = Color(0xFF06B6D4),
        accentTreePrimary = Color(0xFF0D9488),
        accentTreeSecondary = Color(0xFF2DD4BF),
        buildingPalettes = listOf(
            Color(0xFF4338CA) to Color(0xFF1E1B4B),
            Color(0xFF0F766E) to Color(0xFF134E4A),
            Color(0xFFBE185D) to Color(0xFF4C0519),
            Color(0xFF3730A3) to Color(0xFF172554),
            Color(0xFF6D28D9) to Color(0xFF2E1065)
        ),
        smallHousePalettes = listOf(
            Color(0xFFEC4899) to Color(0xFF312E81),
            Color(0xFF06B6D4) to Color(0xFF1E293B),
            Color(0xFF8B5CF6) to Color(0xFF0F172A)
        ),
        previewSwatch = Color(0xFFA855F7),
        borderColor = Color(0xFF38BDF8),
        skyTopColor = Color(0xFF090E1A),
        fogColor = Color(0xFF1E1B4B)
    ),
    BEACH(
        groundColor = Color(0xFFFDE68A),
        roadColor = Color(0xFFD6B98C),
        roadLineColor = Color(0xFFFFFFFF),
        sidewalkColor = Color(0xFFFEF3C7),
        sidewalkEdgeColor = Color(0xFFE5C17A),
        parkColor = Color(0xFF4ADE80),
        parkBorderColor = Color(0xFF22C55E),
        waterColor = Color(0xFF06B6D4),
        accentTreePrimary = Color(0xFF16A34A),
        accentTreeSecondary = Color(0xFF4ADE80),
        buildingPalettes = listOf(
            Color(0xFF06B6D4) to Color(0xFFFFFFFF),
            Color(0xFFFB7185) to Color(0xFFFFF1F2),
            Color(0xFFFBBF24) to Color(0xFFFFFBEB),
            Color(0xFF38BDF8) to Color(0xFFF0F9FF),
            Color(0xFF34D399) to Color(0xFFECFDF5)
        ),
        smallHousePalettes = listOf(
            Color(0xFFFB7185) to Color(0xFFFFF7ED),
            Color(0xFF0EA5E9) to Color(0xFFFFFFFF),
            Color(0xFFF59E0B) to Color(0xFFFEFCE8)
        ),
        previewSwatch = Color(0xFF22D3EE),
        borderColor = Color(0xFF0891B2),
        skyTopColor = Color(0xFF38BDF8),
        fogColor = Color(0xFFBAE6FD)
    )
}

data class HoleSkin(
    val id: String,
    val name: String,
    val cost: Int,
    val outerRim: Color,
    val midRim: Color,
    val glowColor: Color,
    val innerCore: Color,
    val patternType: SkinPattern = SkinPattern.RING
)

enum class SkinPattern {
    RING,
    SPIRAL,
    STARBURST,
    DASHED,
    CROWN_GLOW,
    PULSE_DUAL
}

enum class PropKind(
    val tier: Int,
    val swallowRadius: Float,
    val points: Int,
    val mass: Float,
    val baseW: Float,
    val baseH: Float,
    val visualHeight: Float,
    val isCircle: Boolean = false
) {
    // Tier 1 - tiny & ultra satisfying start swallows
    CONE(1, 14f, 1, 1.0f, 11f, 11f, 14f, true),
    HYDRANT(1, 15f, 1, 1.1f, 12f, 12f, 16f, true),
    TRASH_BIN(1, 16f, 1, 1.3f, 14f, 14f, 18f, true),
    PERSON(1, 16f, 2, 1.6f, 11f, 11f, 20f, true),
    MAILBOX(1, 17f, 1, 1.3f, 13f, 13f, 18f, false),
    FLOWER_BED(1, 18f, 1, 1.2f, 20f, 16f, 6f, false),

    // Tier 2 - park & street props
    BUSH(2, 22f, 2, 2.2f, 26f, 24f, 16f, true),
    BENCH(2, 24f, 2, 2.4f, 32f, 14f, 13f, false),
    LAMP(2, 21f, 2, 2.0f, 12f, 12f, 44f, true),
    TRAFFIC_LIGHT(2, 22f, 3, 2.4f, 12f, 12f, 52f, true),
    VENDING(2, 26f, 3, 2.8f, 20f, 28f, 30f, false),
    SNOWMAN(2, 25f, 3, 2.8f, 22f, 22f, 30f, true),
    CACTUS(2, 24f, 2, 2.5f, 18f, 18f, 34f, true),

    // Tier 3 - trees & vehicles
    TREE(3, 34f, 4, 4.5f, 38f, 38f, 50f, true),
    CAR(3, 37f, 5, 6.2f, 48f, 26f, 22f, false),
    TAXI(3, 37f, 5, 6.4f, 48f, 26f, 22f, false),
    POLICE(3, 39f, 6, 6.8f, 50f, 27f, 23f, false),
    KIOSK(3, 38f, 6, 6.5f, 44f, 36f, 32f, false),

    // Tier 4 - big vehicles & houses
    BUS(4, 52f, 10, 12.5f, 84f, 32f, 30f, false),
    HOUSE(4, 56f, 12, 16.0f, 68f, 62f, 56f, false),
    FOUNTAIN(4, 58f, 14, 18.0f, 84f, 84f, 26f, true),
    TORII(4, 54f, 12, 15.0f, 66f, 26f, 58f, false),

    // Tier 5 & 6 & 7 - towering city blocks & landmarks
    BUILDING_MID(5, 76f, 22, 30.0f, 94f, 88f, 122f, false),
    BUILDING_TALL(5, 98f, 38, 48.0f, 110f, 106f, 186f, false),
    PYRAMID(5, 94f, 36, 44.0f, 116f, 116f, 118f, false),
    SKYSCRAPER(6, 120f, 62, 72.0f, 130f, 122f, 246f, false),
    MEGA_TOWER(7, 142f, 96, 112.0f, 138f, 134f, 305f, false)
}

class WorldProp(
    val id: Int,
    val kind: PropKind,
    var x: Float,
    var y: Float,
    val width: Float,
    val height: Float,
    val visualHeight: Float,
    var rotationRad: Float,
    val roofColor: Color,
    val facadeColor: Color,
    val accentColor: Color = Color.White,
    // Dynamic motion (pedestrians / vehicles)
    var vx: Float = 0f,
    var vy: Float = 0f,
    val isMobile: Boolean = false,
    val patrolAxisHorizontal: Boolean = true,
    val patrolMin: Float = 0f,
    val patrolMax: Float = 0f,
    // Swallow state
    var state: Int = STATE_ALIVE, // 0 alive, 1 falling, 2 swallowed
    var fallingByHoleId: Int = -1,
    var fallProgress: Float = 0f,
    var fallStartX: Float = 0f,
    var fallStartY: Float = 0f,
    var animPhase: Float = 0f
) {
    companion object {
        const val STATE_ALIVE = 0
        const val STATE_FALLING = 1
        const val STATE_SWALLOWED = 2
    }
}

class HoleEntity(
    val id: Int,
    var name: String,
    val isPlayer: Boolean,
    var skin: HoleSkin,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var mass: Float = 0f,
    var radius: Float = STARTING_RADIUS,
    var targetRadius: Float = STARTING_RADIUS,
    var score: Int = 0,
    var swallowedCount: Int = 0,
    var rivalsEaten: Int = 0,
    var level: Int = 1,
    var maxRadiusReached: Float = STARTING_RADIUS,
    var alive: Boolean = true,
    var eliminatedPermanently: Boolean = false,
    var respawnTimer: Float = 0f,
    var lastKillerName: String = "",
    var pulseTimer: Float = 0f,
    var spinAngle: Float = 0f,
    var aiRetargetTimer: Float = 0f,
    var aiTargetX: Float = x,
    var aiTargetY: Float = y,
    var shieldTimer: Float = 0f
) {
    companion object {
        const val STARTING_RADIUS = 27f
        const val MAX_RADIUS = 210f
    }
}

class FloatingText(
    val text: String,
    var x: Float,
    var y: Float,
    val color: Color,
    var life: Float = 1f,
    val maxLife: Float = 0.95f,
    val scale: Float = 1f
)

class BurstSpark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    val radius: Float,
    var life: Float = 1f
)

class ConfettiPiece(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var angle: Float,
    var spin: Float,
    val color: Color,
    val w: Float,
    val h: Float
)

data class HoleRankItem(
    val id: Int,
    val name: String,
    val score: Int,
    val swallowedCount: Int,
    val rivalsEaten: Int,
    val isPlayer: Boolean,
    val color: Color,
    val alive: Boolean,
    val rank: Int
)

data class MatchRecord(
    val timestampMs: Long,
    val mode: GameMode,
    val mapId: MapId,
    val rank: Int,
    val score: Int,
    val swallowed: Int,
    val rivalsEaten: Int,
    val coinsEarned: Int
)

data class PlayerProfile(
    val nickname: String = "Misafir",
    val coins: Int = 250,
    val unlockedSkinIds: Set<String> = setOf("classic"),
    val selectedSkinId: String = "classic",
    val selectedMapId: MapId = MapId.CITY,
    val selectedMode: GameMode = GameMode.CLASSIC,
    val bestScore: Int = 0,
    val wins: Int = 0,
    val totalMatches: Int = 0,
    val totalSwallowed: Int = 0,
    val totalRivalsEaten: Int = 0,
    val totalScoreAccum: Int = 0,
    val claimedMissionIds: Set<String> = emptySet(),
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val useJoystick: Boolean = true,
    val joystickScale: Float = 1.0f, // 0.84f small, 1.0f normal, 1.2f large
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val trailStyle: TrailStyle = TrailStyle.SPARK,
    val showFps: Boolean = false,
    val showMinimap: Boolean = true,
    val lastDailyClaimDay: Long = 0L,
    val dailyStreak: Int = 0,
    val recentMatches: List<MatchRecord> = emptyList()
)

enum class AppScreen {
    MENU,
    PLAYING,
    PAUSED,
    RESULTS
}

data class HudSnapshot(
    val screen: AppScreen = AppScreen.MENU,
    val timeRemainingSec: Float = 120f,
    val score: Int = 0,
    val rank: Int = 1,
    val level: Int = 1,
    val levelProgress: Float = 0f,
    val swallowedCount: Int = 0,
    val totalWorldProps: Int = 1,
    val cityPercent: Int = 0,
    val rivalsEaten: Int = 0,
    val maxRadius: Float = HoleEntity.STARTING_RADIUS,
    val aliveCount: Int = 8,
    val totalCompetitors: Int = 8,
    val respawnTimer: Float = 0f,
    val killerName: String = "",
    val eliminatedPermanently: Boolean = false,
    val leaderboard: List<HoleRankItem> = emptyList(),
    val coinsEarnedLastMatch: Int = 0,
    val isNewRecord: Boolean = false,
    val showDragHint: Boolean = true,
    val comboCount: Int = 0,
    val gameMode: GameMode = GameMode.CLASSIC,
    val mapId: MapId = MapId.CITY,
    val boostReadyRatio: Float = 1f,
    val boostActive: Boolean = false,
    val magnetTimer: Float = 0f,
    val speedTimer: Float = 0f,
    val doubleScoreTimer: Float = 0f,
    val freezeTimer: Float = 0f,
    val frameTick: Long = 0L
)

data class CityBlockRect(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val isPark: Boolean = false,
    val hasPond: Boolean = false
)

data class RoadStripe(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float
)

data class WorldLayout(
    val mapId: MapId,
    val worldSize: Float,
    val roadWidth: Float,
    val roadCenters: List<Float>,
    val blocks: List<CityBlockRect>,
    val props: List<WorldProp>,
    val totalEdibleProps: Int
)
