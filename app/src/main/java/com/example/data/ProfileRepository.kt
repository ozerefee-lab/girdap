package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Instant-load local persistence using SharedPreferences for both Guest and signed-in players.
 */
class ProfileRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): PlayerProfile {
        val unlockedRaw = prefs.getStringSet(KEY_UNLOCKED_SKINS, null) ?: setOf("classic")
        val unlocked = unlockedRaw.toMutableSet().apply { add("classic") }
        val claimedRaw = prefs.getStringSet(KEY_CLAIMED_MISSIONS, null) ?: emptySet()
        val mapName = prefs.getString(KEY_SELECTED_MAP, MapId.CITY.name) ?: MapId.CITY.name
        val modeName = prefs.getString(KEY_SELECTED_MODE, GameMode.CLASSIC.name) ?: GameMode.CLASSIC.name
        val gfxName = prefs.getString(KEY_GRAPHICS, GraphicsQuality.MEDIUM.name) ?: GraphicsQuality.MEDIUM.name
        val trailName = prefs.getString(KEY_TRAIL, TrailStyle.SPARK.name) ?: TrailStyle.SPARK.name

        return PlayerProfile(
            nickname = prefs.getString(KEY_NICKNAME, "Misafir")?.ifBlank { "Misafir" } ?: "Misafir",
            coins = prefs.getInt(KEY_COINS, 250),
            unlockedSkinIds = unlocked,
            selectedSkinId = prefs.getString(KEY_SELECTED_SKIN, "classic") ?: "classic",
            selectedMapId = runCatching { MapId.valueOf(mapName) }.getOrDefault(MapId.CITY),
            selectedMode = runCatching { GameMode.valueOf(modeName) }.getOrDefault(GameMode.CLASSIC),
            bestScore = prefs.getInt(KEY_BEST_SCORE, 0),
            wins = prefs.getInt(KEY_WINS, 0),
            totalMatches = prefs.getInt(KEY_MATCHES, 0),
            totalSwallowed = prefs.getInt(KEY_TOTAL_SWALLOWED, 0),
            totalRivalsEaten = prefs.getInt(KEY_TOTAL_RIVALS, 0),
            totalScoreAccum = prefs.getInt(KEY_TOTAL_SCORE, 0),
            claimedMissionIds = claimedRaw.toSet(),
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true),
            useJoystick = prefs.getBoolean(KEY_USE_JOYSTICK, true),
            joystickScale = prefs.getFloat(KEY_JOYSTICK_SCALE, 1.0f).coerceIn(0.8f, 1.25f),
            graphicsQuality = runCatching { GraphicsQuality.valueOf(gfxName) }.getOrDefault(GraphicsQuality.MEDIUM),
            trailStyle = runCatching { TrailStyle.valueOf(trailName) }.getOrDefault(TrailStyle.SPARK),
            showFps = prefs.getBoolean(KEY_SHOW_FPS, false),
            showMinimap = prefs.getBoolean(KEY_SHOW_MINIMAP, true),
            lastDailyClaimDay = prefs.getLong(KEY_DAILY_DAY, 0L),
            dailyStreak = prefs.getInt(KEY_DAILY_STREAK, 0),
            currentStage = prefs.getInt(KEY_CURRENT_STAGE, 1).coerceAtLeast(1),
            highestStage = prefs.getInt(KEY_HIGHEST_STAGE, 1).coerceAtLeast(1),
            recentMatches = decodeMatches(prefs.getString(KEY_RECENT_MATCHES, null))
        )
    }

    fun save(profile: PlayerProfile) {
        prefs.edit()
            .putString(KEY_NICKNAME, profile.nickname)
            .putInt(KEY_COINS, profile.coins)
            .putStringSet(KEY_UNLOCKED_SKINS, profile.unlockedSkinIds)
            .putString(KEY_SELECTED_SKIN, profile.selectedSkinId)
            .putString(KEY_SELECTED_MAP, profile.selectedMapId.name)
            .putString(KEY_SELECTED_MODE, profile.selectedMode.name)
            .putInt(KEY_BEST_SCORE, profile.bestScore)
            .putInt(KEY_WINS, profile.wins)
            .putInt(KEY_MATCHES, profile.totalMatches)
            .putInt(KEY_TOTAL_SWALLOWED, profile.totalSwallowed)
            .putInt(KEY_TOTAL_RIVALS, profile.totalRivalsEaten)
            .putInt(KEY_TOTAL_SCORE, profile.totalScoreAccum)
            .putStringSet(KEY_CLAIMED_MISSIONS, profile.claimedMissionIds)
            .putBoolean(KEY_SOUND, profile.soundEnabled)
            .putBoolean(KEY_VIBRATION, profile.vibrationEnabled)
            .putBoolean(KEY_USE_JOYSTICK, profile.useJoystick)
            .putFloat(KEY_JOYSTICK_SCALE, profile.joystickScale)
            .putString(KEY_GRAPHICS, profile.graphicsQuality.name)
            .putString(KEY_TRAIL, profile.trailStyle.name)
            .putBoolean(KEY_SHOW_FPS, profile.showFps)
            .putBoolean(KEY_SHOW_MINIMAP, profile.showMinimap)
            .putLong(KEY_DAILY_DAY, profile.lastDailyClaimDay)
            .putInt(KEY_DAILY_STREAK, profile.dailyStreak)
            .putInt(KEY_CURRENT_STAGE, profile.currentStage)
            .putInt(KEY_HIGHEST_STAGE, profile.highestStage)
            .putString(KEY_RECENT_MATCHES, encodeMatches(profile.recentMatches.take(40)))
            .apply()
    }

    fun isGuestPreferred(): Boolean = prefs.getBoolean(KEY_PREFER_GUEST, false)

    fun setGuestPreferred(value: Boolean) {
        prefs.edit().putBoolean(KEY_PREFER_GUEST, value).apply()
    }

    private fun encodeMatches(matches: List<MatchRecord>): String {
        val arr = JSONArray()
        matches.forEach { m ->
            val obj = JSONObject()
                .put("ts", m.timestampMs)
                .put("mode", m.mode.name)
                .put("map", m.mapId.name)
                .put("rank", m.rank)
                .put("score", m.score)
                .put("swallowed", m.swallowed)
                .put("rivals", m.rivalsEaten)
                .put("coins", m.coinsEarned)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeMatches(raw: String?): List<MatchRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        MatchRecord(
                            timestampMs = obj.optLong("ts"),
                            mode = runCatching { GameMode.valueOf(obj.optString("mode")) }.getOrDefault(GameMode.CLASSIC),
                            mapId = runCatching { MapId.valueOf(obj.optString("map")) }.getOrDefault(MapId.CITY),
                            rank = obj.optInt("rank", 1),
                            score = obj.optInt("score", 0),
                            swallowed = obj.optInt("swallowed", 0),
                            rivalsEaten = obj.optInt("rivals", 0),
                            coinsEarned = obj.optInt("coins", 0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val PREFS_NAME = "vortexio_profile_prefs"
        private const val KEY_NICKNAME = "nickname"
        private const val KEY_COINS = "coins"
        private const val KEY_UNLOCKED_SKINS = "unlocked_skins"
        private const val KEY_SELECTED_SKIN = "selected_skin"
        private const val KEY_SELECTED_MAP = "selected_map"
        private const val KEY_SELECTED_MODE = "selected_mode"
        private const val KEY_BEST_SCORE = "best_score"
        private const val KEY_WINS = "wins"
        private const val KEY_MATCHES = "matches"
        private const val KEY_TOTAL_SWALLOWED = "total_swallowed"
        private const val KEY_TOTAL_RIVALS = "total_rivals"
        private const val KEY_TOTAL_SCORE = "total_score"
        private const val KEY_CLAIMED_MISSIONS = "claimed_missions"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_VIBRATION = "vibration_enabled"
        private const val KEY_USE_JOYSTICK = "use_joystick"
        private const val KEY_JOYSTICK_SCALE = "joystick_scale"
        private const val KEY_GRAPHICS = "graphics_quality"
        private const val KEY_TRAIL = "trail_style"
        private const val KEY_SHOW_FPS = "show_fps"
        private const val KEY_SHOW_MINIMAP = "show_minimap"
        private const val KEY_DAILY_DAY = "daily_claim_day"
        private const val KEY_DAILY_STREAK = "daily_streak"
        private const val KEY_CURRENT_STAGE = "current_stage"
        private const val KEY_HIGHEST_STAGE = "highest_stage"
        private const val KEY_RECENT_MATCHES = "recent_matches"
        private const val KEY_PREFER_GUEST = "prefer_guest"
    }
}
