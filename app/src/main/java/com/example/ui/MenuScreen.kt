package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameMode
import com.example.data.HoleCatalog
import com.example.data.MapId
import com.example.data.PlayerProfile
import com.example.ui.theme.HoleCoral
import com.example.ui.theme.HoleCyan
import com.example.ui.theme.HoleCyanDark
import com.example.ui.theme.HoleGold
import com.example.ui.theme.HoleGoldDark
import com.example.ui.theme.HoleInk
import com.example.ui.theme.HoleViolet

@Composable
fun MenuScreen(
    profile: PlayerProfile,
    isGuest: Boolean,
    hasClaimableMission: Boolean,
    canClaimDaily: Boolean,
    dailyRewardCoins: Int,
    spinAngleRad: Float,
    onPlay: () -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onSelectMap: (MapId) -> Unit,
    onOpenSkins: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenMissions: () -> Unit,
    onOpenSettings: () -> Unit,
    onClaimDaily: () -> Unit,
    onEditName: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleControlMode: () -> Unit,
    onAccountAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "menu_pulse")
    val playScale by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "play_scale"
    )
    val equippedSkin = HoleCatalog.skinById(profile.selectedSkinId)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0x660E1726),
                        Color(0x280E1726),
                        Color(0x770E1726)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD bar: Player Name + Best Score + Coins
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xEBFFFFFF),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onEditName() }
                            .testTag("edit_name_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(equippedSkin.outerRim)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = profile.nickname,
                                style = MaterialTheme.typography.titleMedium,
                                color = HoleInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.cd_edit_name),
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xEBFFFFFF),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onAccountAction() }
                            .testTag("sign_out_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isGuest) Icons.AutoMirrored.Rounded.Login else Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = stringResource(if (isGuest) R.string.google_sign_in_button else R.string.cd_sign_out),
                                tint = if (isGuest) HoleCyanDark else HoleCoral,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBadgePill(
                        icon = Icons.Rounded.EmojiEvents,
                        iconTint = HoleGoldDark,
                        text = "${profile.bestScore}",
                        cd = stringResource(R.string.cd_trophy_icon)
                    )
                    StatBadgePill(
                        icon = Icons.Rounded.MonetizationOn,
                        iconTint = HoleGold,
                        text = "${profile.coins}",
                        cd = stringResource(R.string.cd_coin_icon)
                    )
                }
            }

            if (canClaimDaily) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = HoleGold,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onClaimDaily() }
                        .testTag("daily_reward_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = HoleInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.daily_reward_title)}: +$dailyRewardCoins",
                            style = MaterialTheme.typography.labelLarge,
                            color = HoleInk
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Iconic Center Hero Title + Live Animated Equipped Vortex
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SkinHolePreview(
                    skin = equippedSkin,
                    spinAngleRad = spinAngleRad,
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .clickable { onOpenSkins() }
                        .testTag("hero_skin_preview")
                )
                Spacer(Modifier.height(6.dp))
                // 3D Extruded Game Title
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.game_title),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 58.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = HoleCyanDark,
                        modifier = Modifier.offset(x = 0.dp, y = 5.dp)
                    )
                    Text(
                        text = stringResource(R.string.game_title),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 58.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White
                    )
                }
                Text(
                    text = stringResource(R.string.game_subtitle),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = HoleCyanDark
                    ) {
                        Text(
                            text = "BÖLÜM ${profile.currentStage} • ${com.example.game.MapGenerator.districtNameFor(profile.selectedMapId, profile.currentStage)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xBB0F172A)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = HoleCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${stringResource(R.string.ad_free_badge)} • 3D ARENA",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Mode selector pills (Classic, Battle, Solo)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xCC0F172A),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GameMode.entries.forEach { mode ->
                            val selected = profile.selectedMode == mode
                            val label = when (mode) {
                                GameMode.CLASSIC -> stringResource(R.string.mode_classic)
                                GameMode.BATTLE -> stringResource(R.string.mode_battle)
                                GameMode.SOLO -> stringResource(R.string.mode_solo)
                                GameMode.BLITZ -> stringResource(R.string.mode_blitz)
                            }
                            val accent = when (mode) {
                                GameMode.CLASSIC -> HoleCyan
                                GameMode.BATTLE -> HoleCoral
                                GameMode.SOLO -> HoleViolet
                                GameMode.BLITZ -> HoleGoldDark
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) accent else Color(0x28FFFFFF),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectMode(mode) }
                                    .testTag("mode_${mode.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = when (profile.selectedMode) {
                            GameMode.CLASSIC -> stringResource(R.string.mode_classic_desc)
                            GameMode.BATTLE -> stringResource(R.string.mode_battle_desc)
                            GameMode.SOLO -> stringResource(R.string.mode_solo_desc)
                            GameMode.BLITZ -> stringResource(R.string.mode_blitz_desc)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )

                    Spacer(Modifier.height(10.dp))

                    // Map selector chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MapId.entries.forEach { map ->
                            val selected = profile.selectedMapId == map
                            val label = when (map) {
                                MapId.CITY -> stringResource(R.string.map_city)
                                MapId.DESERT -> stringResource(R.string.map_desert)
                                MapId.JAPAN -> stringResource(R.string.map_japan)
                                MapId.SNOW -> stringResource(R.string.map_snow)
                                MapId.NIGHT -> stringResource(R.string.map_night)
                                MapId.BEACH -> stringResource(R.string.map_beach)
                                MapId.PARIS -> stringResource(R.string.map_paris)
                                MapId.USA -> stringResource(R.string.map_usa)
                                MapId.ITALY -> stringResource(R.string.map_italy)
                                MapId.LONDON -> stringResource(R.string.map_london)
                                MapId.ISTANBUL -> stringResource(R.string.map_istanbul)
                                MapId.MARS -> stringResource(R.string.map_mars)
                                MapId.MOON -> stringResource(R.string.map_moon)
                                MapId.SATURN -> stringResource(R.string.map_saturn)
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) Color.White else Color(0x22FFFFFF),
                                modifier = Modifier
                                    .height(48.dp)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) map.previewSwatch else Color.White.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(50)
                                    )
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onSelectMap(map) }
                                    .testTag("map_${map.name.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(map.previewSwatch)
                                            .border(1.5.dp, Color.White, CircleShape)
                                    )
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) HoleInk else Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Control Mode Toggle (Joystick / Serbest)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (profile.useJoystick) HoleCyan else Color(0x28FFFFFF),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { if (!profile.useJoystick) onToggleControlMode() }
                                .testTag("control_joystick_chip")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    text = stringResource(R.string.control_joystick),
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = Color.White
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (!profile.useJoystick) HoleCyan else Color(0x28FFFFFF),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { if (profile.useJoystick) onToggleControlMode() }
                                .testTag("control_touch_chip")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    text = stringResource(R.string.control_touch),
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Iconic 3D chunky pulsing PLAY button
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .height(68.dp)
                    .scale(playScale)
                    .clip(RoundedCornerShape(34.dp))
                    .background(HoleCyanDark)
                    .clickable { onPlay() }
                    .testTag("play_button"),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(61.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF22E5DA), HoleCyan)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.play_button),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 28.sp,
                                letterSpacing = 1.5.sp
                            ),
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Bottom quick action bar (Skins, Leaderboard, Missions, Settings)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MenuQuickButton(
                    icon = Icons.Rounded.Palette,
                    label = stringResource(R.string.skins_title),
                    accent = HoleCoral,
                    onClick = onOpenSkins,
                    testTag = "skins_button",
                    modifier = Modifier.weight(1f)
                )
                MenuQuickButton(
                    icon = Icons.Rounded.Leaderboard,
                    label = stringResource(R.string.leaderboard_title),
                    accent = HoleGold,
                    onClick = onOpenLeaderboard,
                    testTag = "leaderboard_button",
                    modifier = Modifier.weight(1f)
                )
                Box {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xEBFFFFFF),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .clickable { onOpenMissions() }
                            .testTag("missions_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.TaskAlt,
                                contentDescription = stringResource(R.string.cd_missions),
                                tint = HoleCyanDark,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    if (hasClaimableMission) {
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(HoleCoral)
                                .border(2.dp, Color.White, CircleShape)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xEBFFFFFF),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .clickable { onOpenSettings() }
                        .testTag("settings_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = HoleInk,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatBadgePill(
    icon: ImageVector,
    iconTint: Color,
    text: String,
    cd: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xEBFFFFFF),
        shadowElevation = 6.dp,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = cd,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = HoleInk
            )
        }
    }
}

@Composable
private fun MenuQuickButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xEBFFFFFF),
        shadowElevation = 6.dp,
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = HoleInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
