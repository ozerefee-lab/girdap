package com.example.data

import androidx.compose.ui.graphics.Color

object HoleCatalog {

    val skins: List<HoleSkin> = listOf(
        HoleSkin(
            id = "classic",
            name = "Klasik",
            cost = 0,
            outerRim = Color(0xFF00C2B8),
            midRim = Color(0xFF0B3C49),
            glowColor = Color(0xFF2EC4B6),
            innerCore = Color(0xFF04070B),
            patternType = SkinPattern.RING
        ),
        HoleSkin(
            id = "coral",
            name = "Mercan",
            cost = 150,
            outerRim = Color(0xFFFF5A5F),
            midRim = Color(0xFF6B1D24),
            glowColor = Color(0xFFFF8C8F),
            innerCore = Color(0xFF0C0406),
            patternType = SkinPattern.RING
        ),
        HoleSkin(
            id = "lava",
            name = "Lav",
            cost = 250,
            outerRim = Color(0xFFFF6D00),
            midRim = Color(0xFF7F1D1D),
            glowColor = Color(0xFFFFAB00),
            innerCore = Color(0xFF140500),
            patternType = SkinPattern.STARBURST
        ),
        HoleSkin(
            id = "galaxy",
            name = "Galaksi",
            cost = 400,
            outerRim = Color(0xFFA855F7),
            midRim = Color(0xFF2E1065),
            glowColor = Color(0xFF38BDF8),
            innerCore = Color(0xFF04020F),
            patternType = SkinPattern.SPIRAL
        ),
        HoleSkin(
            id = "gold",
            name = "Altın",
            cost = 600,
            outerRim = Color(0xFFFFD166),
            midRim = Color(0xFF7C5600),
            glowColor = Color(0xFFFFE58F),
            innerCore = Color(0xFF0F0B02),
            patternType = SkinPattern.CROWN_GLOW
        ),
        HoleSkin(
            id = "sakura",
            name = "Sakura",
            cost = 350,
            outerRim = Color(0xFFFF7EB6),
            midRim = Color(0xFF7A1E48),
            glowColor = Color(0xFFFFC1DB),
            innerCore = Color(0xFF14040C),
            patternType = SkinPattern.SPIRAL
        ),
        HoleSkin(
            id = "arctic",
            name = "Buzul",
            cost = 300,
            outerRim = Color(0xFF38BDF8),
            midRim = Color(0xFF0C4A6E),
            glowColor = Color(0xFFBAE6FD),
            innerCore = Color(0xFF020B14),
            patternType = SkinPattern.DASHED
        ),
        HoleSkin(
            id = "toxic",
            name = "Zehir",
            cost = 450,
            outerRim = Color(0xFF84CC16),
            midRim = Color(0xFF1A3A05),
            glowColor = Color(0xFFBEF264),
            innerCore = Color(0xFF030A01),
            patternType = SkinPattern.PULSE_DUAL
        ),
        HoleSkin(
            id = "matrix",
            name = "Matris",
            cost = 550,
            outerRim = Color(0xFF10B981),
            midRim = Color(0xFF064E3B),
            glowColor = Color(0xFF6EE7B7),
            innerCore = Color(0xFF010806),
            patternType = SkinPattern.DASHED
        ),
        HoleSkin(
            id = "sunset",
            name = "Gün Batımı",
            cost = 500,
            outerRim = Color(0xFFFB7185),
            midRim = Color(0xFF9A3412),
            glowColor = Color(0xFFFBBF24),
            innerCore = Color(0xFF140307),
            patternType = SkinPattern.STARBURST
        ),
        HoleSkin(
            id = "royal",
            name = "Kraliyet",
            cost = 750,
            outerRim = Color(0xFF6366F1),
            midRim = Color(0xFF1E1B4B),
            glowColor = Color(0xFFFBBF24),
            innerCore = Color(0xFF050411),
            patternType = SkinPattern.CROWN_GLOW
        ),
        HoleSkin(
            id = "emerald",
            name = "Zümrüt",
            cost = 650,
            outerRim = Color(0xFF2DD4BF),
            midRim = Color(0xFF134E4A),
            glowColor = Color(0xFF99F6E4),
            innerCore = Color(0xFF020C0A),
            patternType = SkinPattern.PULSE_DUAL
        ),
        HoleSkin(
            id = "neon",
            name = "Neon Pembe",
            cost = 480,
            outerRim = Color(0xFFF43F5E),
            midRim = Color(0xFF4C0519),
            glowColor = Color(0xFF38BDF8),
            innerCore = Color(0xFF09020A),
            patternType = SkinPattern.SPIRAL
        ),
        HoleSkin(
            id = "cyber",
            name = "Siber",
            cost = 700,
            outerRim = Color(0xFF22D3EE),
            midRim = Color(0xFF082F49),
            glowColor = Color(0xFFF472B6),
            innerCore = Color(0xFF01060D),
            patternType = SkinPattern.STARBURST
        ),
        HoleSkin(
            id = "ocean",
            name = "Okyanus",
            cost = 320,
            outerRim = Color(0xFF0EA5E9),
            midRim = Color(0xFF075985),
            glowColor = Color(0xFF7DD3FC),
            innerCore = Color(0xFF020D19),
            patternType = SkinPattern.RING
        ),
        HoleSkin(
            id = "solar",
            name = "Güneş",
            cost = 800,
            outerRim = Color(0xFFFACC15),
            midRim = Color(0xFF92400E),
            glowColor = Color(0xFFFB923C),
            innerCore = Color(0xFF130801),
            patternType = SkinPattern.CROWN_GLOW
        ),
        HoleSkin(
            id = "void",
            name = "Kara Delik",
            cost = 900,
            outerRim = Color(0xFF818CF8),
            midRim = Color(0xFF0F172A),
            glowColor = Color(0xFFC084FC),
            innerCore = Color(0xFF000000),
            patternType = SkinPattern.SPIRAL
        ),
        HoleSkin(
            id = "frost",
            name = "Kristal",
            cost = 520,
            outerRim = Color(0xFF67E8F9),
            midRim = Color(0xFF155E75),
            glowColor = Color(0xFFE0F2FE),
            innerCore = Color(0xFF04141D),
            patternType = SkinPattern.STARBURST
        ),
        HoleSkin(
            id = "dragon",
            name = "Ejderha",
            cost = 1000,
            outerRim = Color(0xFFDC2626),
            midRim = Color(0xFF450A0A),
            glowColor = Color(0xFFFBBF24),
            innerCore = Color(0xFF110202),
            patternType = SkinPattern.PULSE_DUAL
        ),
        HoleSkin(
            id = "rainbow",
            name = "Gökkuşağı",
            cost = 1200,
            outerRim = Color(0xFFEC4899),
            midRim = Color(0xFF1D4ED8),
            glowColor = Color(0xFF4ADE80),
            innerCore = Color(0xFF080414),
            patternType = SkinPattern.CROWN_GLOW
        )
    )

    val dailyRewardAmounts: IntArray = intArrayOf(60, 100, 140, 180, 220, 300, 500)

    val badges: List<BadgeDef> = listOf(
        BadgeDef("first_win", "İlk Zafer", "1 kez #1 ol", Color(0xFFF59E0B)),
        BadgeDef("swallow_100", "Şehir Canavarı", "100 nesne yut", Color(0xFF00C2B8)),
        BadgeDef("hunter_5", "Usta Avcı", "5 rakip yut", Color(0xFFFF5A5F)),
        BadgeDef("collector_5", "Koleksiyoncu", "5 kostüm aç", Color(0xFFA855F7)),
        BadgeDef("veteran_10", "Efsane Oyuncu", "10 maç tamamla", Color(0xFF22C55E)),
        BadgeDef("high_500", "Süper Skor", "Tek maçta 500+ skor", Color(0xFF3B82F6))
    )

    val missions: List<MissionDef> = listOf(
        MissionDef("swallow_50", "50 nesne yut", 50, 80),
        MissionDef("swallow_150", "150 nesne yut", 150, 180),
        MissionDef("win_1", "1 kez #1 ol (Klasik/Savaş)", 1, 150),
        MissionDef("rivals_3", "3 rakip delik yut", 3, 160),
        MissionDef("score_1000", "Toplam 1000 skora ulaş", 1000, 220),
        MissionDef("matches_3", "3 maç tamamla", 3, 120)
    )

    val aiBotNames: List<String> = listOf(
        "Ege", "Maya", "Kaan", "Nova", "Deniz", "Leo", "Zeynep",
        "Max", "Arda", "Luna", "Emre", "Chloe", "Bora", "Sofia",
        "Can", "Mila", "Tuna", "Iris", "Rüzgar", "Nehir"
    )

    val botRimSkins: List<HoleSkin> = listOf(
        skins[1], skins[2], skins[3], skins[4], skins[5], skins[6], skins[7], skins[9], skins[10], skins[12], skins[13]
    )

    fun skinById(id: String): HoleSkin = skins.firstOrNull { it.id == id } ?: skins.first()

    // Mass thresholds for leveling up (Levels 1..9)
    val levelMassThresholds: FloatArray = floatArrayOf(
        0f, 35f, 95f, 200f, 360f, 600f, 950f, 1450f, 2200f
    )
}
