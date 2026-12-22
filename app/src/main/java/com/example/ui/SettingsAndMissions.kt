package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BadgeDef
import com.example.data.GraphicsQuality
import com.example.data.HoleCatalog
import com.example.data.MissionDef
import com.example.data.PlayerProfile
import com.example.data.TrailStyle
import com.example.ui.theme.HoleCoral
import com.example.ui.theme.HoleCyan
import com.example.ui.theme.HoleCyanDark
import com.example.ui.theme.HoleGold
import com.example.ui.theme.HoleGoldDark
import com.example.ui.theme.HoleInk
import com.example.ui.theme.HoleMint
import com.example.ui.theme.HoleMuted
import com.example.ui.theme.HoleScrim

fun missionProgressFor(mission: MissionDef, profile: PlayerProfile): Int {
    return when (mission.id) {
        "swallow_50", "swallow_150" -> profile.totalSwallowed
        "win_1" -> profile.wins
        "rivals_3" -> profile.totalRivalsEaten
        "score_1000" -> profile.totalScoreAccum
        "matches_3" -> profile.totalMatches
        else -> 0
    }.coerceAtMost(mission.target)
}

fun hasClaimableMission(profile: PlayerProfile): Boolean {
    return HoleCatalog.missions.any { m ->
        !profile.claimedMissionIds.contains(m.id) && missionProgressFor(m, profile) >= m.target
    }
}

fun isBadgeUnlocked(badge: BadgeDef, profile: PlayerProfile): Boolean {
    return when (badge.id) {
        "first_win" -> profile.wins >= 1
        "swallow_100" -> profile.totalSwallowed >= 100
        "hunter_5" -> profile.totalRivalsEaten >= 5
        "collector_5" -> profile.unlockedSkinIds.size >= 5
        "veteran_10" -> profile.totalMatches >= 10
        "high_500" -> profile.bestScore >= 500
        else -> false
    }
}

@Composable
fun SettingsOverlay(
    profile: PlayerProfile,
    isGuest: Boolean,
    onSaveNickname: (String) -> Unit,
    onSelectGraphicsQuality: (GraphicsQuality) -> Unit,
    onToggleControlMode: () -> Unit,
    onSelectJoystickScale: (Float) -> Unit,
    onSelectTrailStyle: (TrailStyle) -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleShowFps: () -> Unit,
    onToggleShowMinimap: () -> Unit,
    onAccountAction: () -> Unit,
    onClose: () -> Unit
) {
    var nameDraft by remember(profile.nickname) { mutableStateOf(profile.nickname) }
    var showPrivacy by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HoleScrim)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFFF8FAFC),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .heightIn(max = 700.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = HoleCyanDark,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = HoleInk
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = HoleInk
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    // Ad-Free badge banner
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFE6FAF8),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, HoleCyan, RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = HoleCyanDark,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "%100 ${stringResource(R.string.ad_free_badge)} • VORTEXIO",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                    color = HoleCyanDark
                                )
                                Text(
                                    text = if (isGuest) stringResource(R.string.guest_mode_label) else "Bulut Kaydı Aktif",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = HoleMuted
                                )
                            }
                        }
                    }

                    // Player nickname editor
                    SettingsCard {
                        Text(
                            text = stringResource(R.string.player_name_hint),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = HoleInk
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = nameDraft,
                                onValueChange = { if (it.length <= 14) nameDraft = it },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_name_input")
                            )
                            Button(
                                onClick = { onSaveNickname(nameDraft) },
                                colors = ButtonDefaults.buttonColors(containerColor = HoleCyan),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("settings_name_save_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Save,
                                    contentDescription = stringResource(R.string.save),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Graphics & FPS selector
                    SettingsCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = HoleCyanDark, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.settings_graphics),
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                color = HoleInk
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when (profile.graphicsQuality) {
                                GraphicsQuality.ULTRA_LOW -> "Süper Hız: Her telefon ve tablette maksimum akıcılık"
                                GraphicsQuality.LOW -> "Eski telefonlar için yüksek FPS (gölgeler kapalı)"
                                GraphicsQuality.MEDIUM -> "Dengeli kalite ve akıcı performans"
                                GraphicsQuality.HIGH -> "Tüm gölgeler, bulutlar ve maksimum görüş alanı"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = HoleMuted
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val opts = listOf(
                                GraphicsQuality.ULTRA_LOW to R.string.graphics_ultra_low,
                                GraphicsQuality.LOW to R.string.graphics_low,
                                GraphicsQuality.MEDIUM to R.string.graphics_medium,
                                GraphicsQuality.HIGH to R.string.graphics_high
                            )
                            opts.forEach { (q, strId) ->
                                OptionPill(
                                    label = stringResource(strId),
                                    selected = profile.graphicsQuality == q,
                                    accent = if (q == GraphicsQuality.ULTRA_LOW) HoleMint else HoleCyan,
                                    onClick = { onSelectGraphicsQuality(q) },
                                    testTag = "graphics_${q.name.lowercase()}",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Control Mode & Joystick Size
                    SettingsCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = HoleCyanDark, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.settings_joystick_size),
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                color = HoleInk
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OptionPill(
                                label = stringResource(R.string.control_joystick),
                                selected = profile.useJoystick,
                                accent = HoleCyanDark,
                                onClick = { if (!profile.useJoystick) onToggleControlMode() },
                                testTag = "settings_control_joystick",
                                modifier = Modifier.weight(1f)
                            )
                            OptionPill(
                                label = stringResource(R.string.control_touch),
                                selected = !profile.useJoystick,
                                accent = HoleCyanDark,
                                onClick = { if (profile.useJoystick) onToggleControlMode() },
                                testTag = "settings_control_touch",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val sizes = listOf(
                                0.84f to R.string.size_small,
                                1.0f to R.string.size_medium,
                                1.2f to R.string.size_large
                            )
                            sizes.forEach { (sc, strId) ->
                                val isSel = kotlin.math.abs(profile.joystickScale - sc) < 0.05f
                                OptionPill(
                                    label = stringResource(strId),
                                    selected = isSel,
                                    accent = HoleGoldDark,
                                    onClick = { onSelectJoystickScale(sc) },
                                    testTag = "joy_size_${strId}",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Trail FX customization
                    SettingsCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = HoleCoral, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.settings_trail),
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                color = HoleInk
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            val trails = listOf(
                                TrailStyle.NONE to R.string.trail_none,
                                TrailStyle.SPARK to R.string.trail_spark,
                                TrailStyle.STAR to R.string.trail_star,
                                TrailStyle.FIRE to R.string.trail_fire,
                                TrailStyle.ICE to R.string.trail_ice
                            )
                            trails.forEach { (style, strId) ->
                                val sel = profile.trailStyle == style
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (sel) Color(0xFF0F172A) else Color(0xFFEDF2F7),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onSelectTrailStyle(style) }
                                        .testTag("trail_${style.name.lowercase()}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        if (style != TrailStyle.NONE) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(style.accentColor)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = stringResource(strId),
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                            color = if (sel) Color.White else HoleInk
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Sound & Vibration switches
                    SettingsCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (profile.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                    contentDescription = null,
                                    tint = HoleCyanDark,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.settings_sound),
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                    color = HoleInk
                                )
                            }
                            Switch(
                                checked = profile.soundEnabled,
                                onCheckedChange = { onToggleSound() },
                                colors = SwitchDefaults.colors(checkedTrackColor = HoleCyan),
                                modifier = Modifier.testTag("settings_sound_switch")
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Vibration,
                                    contentDescription = null,
                                    tint = HoleCyanDark,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.settings_vibration),
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                    color = HoleInk
                                )
                            }
                            Switch(
                                checked = profile.vibrationEnabled,
                                onCheckedChange = { onToggleVibration() },
                                colors = SwitchDefaults.colors(checkedTrackColor = HoleCyan),
                                modifier = Modifier.testTag("settings_vibration_switch")
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = null,
                                    tint = HoleCyanDark,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.settings_show_fps),
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                    color = HoleInk
                                )
                            }
                            Switch(
                                checked = profile.showFps,
                                onCheckedChange = { onToggleShowFps() },
                                colors = SwitchDefaults.colors(checkedTrackColor = HoleCyan),
                                modifier = Modifier.testTag("settings_fps_switch")
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Radar,
                                    contentDescription = null,
                                    tint = HoleCyanDark,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.settings_show_minimap),
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                    color = HoleInk
                                )
                            }
                            Switch(
                                checked = profile.showMinimap,
                                onCheckedChange = { onToggleShowMinimap() },
                                colors = SwitchDefaults.colors(checkedTrackColor = HoleCyan),
                                modifier = Modifier.testTag("settings_minimap_switch")
                            )
                        }
                    }

                    // Privacy & Safety Info Button
                    OutlinedButton(
                        onClick = { showPrivacy = true },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_privacy_button")
                    ) {
                        Icon(
                            Icons.Rounded.PrivacyTip,
                            contentDescription = null,
                            tint = HoleCyanDark,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.privacy_button),
                            style = MaterialTheme.typography.labelLarge,
                            color = HoleInk
                        )
                    }

                    // Account Action Button (Sign In for Guest / Sign Out for Google user)
                    if (isGuest) {
                        Button(
                            onClick = onAccountAction,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("settings_google_sign_in")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.google_sign_in_button),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onAccountAction,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("settings_sign_out")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                tint = HoleCoral,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.sign_out_button),
                                style = MaterialTheme.typography.labelLarge,
                                color = HoleCoral
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                }
            }
        }
        if (showPrivacy) {
            PrivacyInfoOverlay(onClose = { showPrivacy = false })
        }
    }
}

@Composable
private fun PrivacyInfoOverlay(onClose: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HoleScrim)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.privacy_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = HoleInk
                    )
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = HoleInk)
                    }
                }
                Text(
                    text = "• Vortexio %100 reklamsızdır ve oyun içi satın alma içermez.\n" +
                        "• Misafir Modu tüm verileri yalnızca cihazında saklar.\n" +
                        "• Google ile giriş opsiyoneldir ve sadece skor/sıralama verilerini kaydeder.\n" +
                        "• Tehlikeli izin (kamera, mikrofon, konum, dosya) istemez.\n" +
                        "• Google Play'de yayınlarken 18 yaş altı geliştiricilerin bir ebeveyn/veli hesabı üzerinden yayınlaması gerekir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HoleMuted
                )
                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(containerColor = HoleCyan),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Tamam", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            content()
        }
    }
}

@Composable
private fun OptionPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent else Color(0xFFEDF2F7),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = if (selected) Color.White else HoleInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MissionsOverlay(
    profile: PlayerProfile,
    onClaimMission: (String) -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = Görevler, 1 = Rozetler

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HoleScrim)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFFF8FAFC),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .heightIn(max = 660.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (selectedTab == 0) Icons.Rounded.TaskAlt else Icons.Rounded.MilitaryTech,
                            contentDescription = null,
                            tint = if (selectedTab == 0) HoleMint else HoleGoldDark,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(if (selectedTab == 0) R.string.missions_title else R.string.tab_badges),
                            style = MaterialTheme.typography.headlineMedium,
                            color = HoleInk
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatBadgePill(
                            icon = Icons.Rounded.MonetizationOn,
                            iconTint = HoleGold,
                            text = "${profile.coins}",
                            cd = stringResource(R.string.cd_coin_icon)
                        )
                        Spacer(Modifier.width(4.dp))
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("missions_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close),
                                tint = HoleInk
                            )
                        }
                    }
                }

                // Segmented tabs: Görevler / Rozetler
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    OptionPill(
                        label = stringResource(R.string.tab_missions),
                        selected = selectedTab == 0,
                        accent = HoleMint,
                        onClick = { selectedTab = 0 },
                        testTag = "missions_tab_0",
                        modifier = Modifier.weight(1f)
                    )
                    OptionPill(
                        label = stringResource(R.string.tab_badges),
                        selected = selectedTab == 1,
                        accent = HoleGoldDark,
                        onClick = { selectedTab = 1 },
                        testTag = "missions_tab_1",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (selectedTab == 1) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        items(HoleCatalog.badges, key = { it.id }) { badge ->
                            val unlocked = isBadgeUnlocked(badge, profile)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White,
                                shadowElevation = if (unlocked) 4.dp else 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (unlocked) Modifier.border(2.dp, badge.color, RoundedCornerShape(20.dp))
                                        else Modifier
                                    )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (unlocked) badge.color else Color(0xFFE2E8F0),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.MilitaryTech,
                                                contentDescription = null,
                                                tint = if (unlocked) Color.White else HoleMuted,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = badge.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                            color = if (unlocked) HoleInk else HoleMuted
                                        )
                                        Text(
                                            text = badge.desc,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                            color = HoleMuted
                                        )
                                    }
                                    if (unlocked) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = badge.color,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(HoleCatalog.missions, key = { it.id }) { mission ->
                        val cur = missionProgressFor(mission, profile)
                        val claimed = profile.claimedMissionIds.contains(mission.id)
                        val complete = cur >= mission.target
                        val ratio = (cur.toFloat() / mission.target.coerceAtLeast(1)).coerceIn(0f, 1f)

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White,
                            shadowElevation = if (complete && !claimed) 5.dp else 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (complete && !claimed) Modifier.border(2.dp, HoleGold, RoundedCornerShape(20.dp))
                                    else Modifier
                                )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mission.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                        color = HoleInk
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = if (complete) HoleMint else HoleCyan,
                                        trackColor = Color(0xFFE2E8F0),
                                        strokeCap = StrokeCap.Round
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "$cur / ${mission.target}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HoleMuted
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.MonetizationOn,
                                                contentDescription = null,
                                                tint = HoleGold,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(2.dp))
                                            Text(
                                                text = "+${mission.rewardCoins}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = HoleGoldDark
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                when {
                                    claimed -> {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color(0xFFE6FAF8),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = HoleMint,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = stringResource(R.string.claimed),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = HoleMint
                                                )
                                            }
                                        }
                                    }
                                    complete -> {
                                        Button(
                                            onClick = { onClaimMission(mission.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = HoleGold),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("claim_mission_${mission.id}")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.claim),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = HoleInk
                                            )
                                        }
                                    }
                                    else -> {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color(0xFFEDF2F7),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            ) {
                                                Text(
                                                    text = "${(ratio * 100).toInt()}%",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                                    color = HoleMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }
}
