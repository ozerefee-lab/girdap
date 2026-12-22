package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameMode
import com.example.data.HudSnapshot
import com.example.game.GameEngine
import com.example.ui.theme.HoleCoral
import com.example.ui.theme.HoleCyan
import com.example.ui.theme.HoleGold
import com.example.ui.theme.HoleHudDark
import com.example.ui.theme.HoleInk
import com.example.ui.theme.HoleMint
import com.example.ui.theme.HoleScrim
import kotlin.math.ceil

@Composable
fun GameHud(
    hud: HudSnapshot,
    useJoystick: Boolean,
    joystickScale: Float = 1.0f,
    joystickAccent: Color,
    showFps: Boolean = false,
    fpsProvider: () -> Int = { 60 },
    showMinimap: Boolean = true,
    engine: GameEngine? = null,
    frameTick: () -> Long = { 0L },
    onJoystickVector: (Float, Float) -> Unit,
    onBoost: () -> Unit,
    onPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalSec = ceil(hud.timeRemainingSec).toInt().coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    val timeStr = String.format("%02d:%02d", mins, secs)
    val urgent = totalSec <= 10 && totalSec > 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Top-Left: Live Mini Leaderboard (Top 5) in Classic / Battle
        if (hud.gameMode != GameMode.SOLO) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = HoleHudDark,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .widthIn(min = 126.dp, max = 160.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                    hud.leaderboard.take(5).forEach { entry ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 1.5.dp)
                                .then(
                                    if (entry.isPlayer) Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0x38FFFFFF))
                                        .padding(horizontal = 4.dp)
                                    else Modifier
                                )
                        ) {
                            Text(
                                text = "${entry.rank}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.rank == 1) HoleGold else Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.width(14.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (entry.alive) entry.color else Color.Gray)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.isPlayer) HoleGold else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${entry.score}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.isPlayer) HoleGold else Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        } else {
            // Solo mode: City completion progress card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = HoleHudDark,
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        text = "${stringResource(R.string.city_percent)}: %${hud.cityPercent}",
                        style = MaterialTheme.typography.labelLarge,
                        color = HoleCyan
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { (hud.cityPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .width(110.dp)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = HoleCyan,
                        trackColor = Color(0x44FFFFFF),
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }

        // Top-Center: Match Timer + Mode Status
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (urgent) HoleCoral else Color(0xEBFFFFFF),
                shadowElevation = 6.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = if (urgent) Color.White else HoleInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (urgent) Color.White else HoleInk
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = HoleHudDark
                ) {
                    Text(
                        text = "BÖLÜM ${hud.stageNumber} • ${hud.stageDistrict}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = HoleCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                if (hud.gameMode == GameMode.BATTLE) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = HoleHudDark
                    ) {
                        Text(
                            text = "${stringResource(R.string.alive_count)}: ${hud.aliveCount}/${hud.totalCompetitors}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Top-Right: Optional FPS Pill + Score Pill + Pause Button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            if (showFps) {
                val fps = fpsProvider()
                Surface(
                    shape = RoundedCornerShape(50),
                    color = HoleHudDark
                ) {
                    Text(
                        text = "$fps FPS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = when {
                            fps >= 45 -> HoleMint
                            fps >= 28 -> HoleGold
                            else -> HoleCoral
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = HoleHudDark
            ) {
                Text(
                    text = "${hud.score}",
                    style = MaterialTheme.typography.titleMedium,
                    color = HoleGold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
            Surface(
                shape = CircleShape,
                color = Color(0xEBFFFFFF),
                shadowElevation = 6.dp
            ) {
                IconButton(
                    onClick = onPause,
                    modifier = Modifier.testTag("pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = stringResource(R.string.cd_pause),
                        tint = HoleInk,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Ring Size Symbols + Growth Gauge (clearly shows current ring size S/M/L/XL/XXL/MAX!)
        val sizeTier = when {
            hud.playerRadius >= 135f -> 6
            hud.playerRadius >= 100f -> 5
            hud.playerRadius >= 72f -> 4
            hud.playerRadius >= 52f -> 3
            hud.playerRadius >= 36f -> 2
            else -> 1
        }
        val sizeBadges = listOf("S", "M", "L", "XL", "2XL", "★")
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(if (useJoystick) Alignment.TopCenter else Alignment.BottomCenter)
                .padding(top = if (useJoystick) 64.dp else 0.dp, bottom = if (useJoystick) 0.dp else 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = HoleHudDark
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    sizeBadges.forEachIndexed { idx, label ->
                        val tierNum = idx + 1
                        val unlocked = sizeTier >= tierNum
                        val isCurrent = sizeTier == tierNum
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .size((16 + idx * 2).coerceAtMost(24).dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isCurrent -> HoleGold
                                        unlocked -> HoleCyan
                                        else -> Color(0x38FFFFFF)
                                    }
                                )
                                .then(
                                    if (isCurrent) Modifier.border(1.5.dp, Color.White, CircleShape) else Modifier
                                )
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = (7.5f + idx * 0.4f).coerceAtMost(9f).sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = if (unlocked) HoleInk else Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "Ø${(hud.playerRadius * 2).toInt()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = HoleGold
                    )
                    if (hud.comboCount >= 3) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "x${hud.comboCount}",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            color = HoleCoral
                        )
                    }
                }
            }
            Spacer(Modifier.height(3.dp))
            LinearProgressIndicator(
                progress = { hud.levelProgress },
                modifier = Modifier
                    .width(142.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = HoleCyan,
                trackColor = Color(0x550F172A),
                strokeCap = StrokeCap.Round
            )
        }

        // Active Power-Up Countdown Pills
        if (hud.magnetTimer > 0f || hud.speedTimer > 0f || hud.doubleScoreTimer > 0f || hud.freezeTimer > 0f) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (useJoystick) 108.dp else 48.dp)
            ) {
                if (hud.magnetTimer > 0f) {
                    PowerUpBadge("MIKNATIS ${ceil(hud.magnetTimer).toInt()}s", Color(0xFFA855F7))
                }
                if (hud.speedTimer > 0f) {
                    PowerUpBadge("TURBO ${ceil(hud.speedTimer).toInt()}s", Color(0xFFF59E0B))
                }
                if (hud.doubleScoreTimer > 0f) {
                    PowerUpBadge("2X ${ceil(hud.doubleScoreTimer).toInt()}s", Color(0xFF22C55E))
                }
                if (hud.freezeTimer > 0f) {
                    PowerUpBadge("BUZ ${ceil(hud.freezeTimer).toInt()}s", Color(0xFF38BDF8))
                }
            }
        }

        // Ultra-light Mini-Map Radar (top-right below score bar)
        if (showMinimap && engine != null) {
            MiniMapRadar(
                engine = engine,
                frameTick = frameTick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 58.dp, end = 2.dp)
            )
        }

        // Subtle drag hint
        AnimatedVisibility(
            visible = hud.showDragHint,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (useJoystick) 152.dp else 56.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = HoleHudDark
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Swipe,
                        contentDescription = null,
                        tint = HoleCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(if (useJoystick) R.string.joystick_hint else R.string.drag_hint),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }

        // Tactile Virtual Analog Joystick (bottom-left)
        if (useJoystick) {
            VirtualJoystick(
                accentColor = joystickAccent,
                onVectorChange = onJoystickVector,
                sizeDp = (136f * joystickScale.coerceIn(0.75f, 1.3f)).dp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 12.dp)
            )
        }

        // Turbo Boost Button (bottom-right)
        TurboBoostButton(
            readyRatio = hud.boostReadyRatio,
            isActive = hud.boostActive,
            onTrigger = onBoost,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = if (useJoystick) 42.dp else 62.dp)
        )

        // Respawn Overlay if player was swallowed
        if (hud.respawnTimer > 0f && !hud.eliminatedPermanently) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x66000000)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = HoleHudDark,
                    shadowElevation = 12.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp)
                    ) {
                        Text(
                            text = "${hud.killerName} ${stringResource(R.string.swallowed_by)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = HoleCoral
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${stringResource(R.string.respawn_in)} ${ceil(hud.respawnTimer).toInt()}",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 32.sp),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PauseDialogOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HoleScrim)
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            shadowElevation = 16.dp,
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 320.dp)
                .fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = stringResource(R.string.paused),
                    style = MaterialTheme.typography.headlineMedium,
                    color = HoleInk
                )
                Spacer(Modifier.height(20.dp))
                PauseActionButton(
                    icon = Icons.Rounded.PlayArrow,
                    text = stringResource(R.string.resume),
                    bg = HoleCyan,
                    onClick = onResume,
                    testTag = "resume_button"
                )
                Spacer(Modifier.height(10.dp))
                PauseActionButton(
                    icon = Icons.Rounded.Refresh,
                    text = stringResource(R.string.restart),
                    bg = HoleGold,
                    textColor = HoleInk,
                    onClick = onRestart,
                    testTag = "restart_button"
                )
                Spacer(Modifier.height(10.dp))
                PauseActionButton(
                    icon = Icons.Rounded.Home,
                    text = stringResource(R.string.main_menu),
                    bg = Color(0xFFEDF2F7),
                    textColor = HoleInk,
                    onClick = onMainMenu,
                    testTag = "pause_menu_button"
                )
            }
        }
    }
}

@Composable
private fun PauseActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    bg: Color,
    textColor: Color = Color.White,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = textColor, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(text = text, style = MaterialTheme.typography.labelLarge, color = textColor)
        }
    }
}

@Composable
private fun PowerUpBadge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color,
        shadowElevation = 4.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun MiniMapRadar(
    engine: GameEngine,
    frameTick: () -> Long,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xA60F172A),
        modifier = modifier
            .size(72.dp)
            .border(1.5.dp, Color(0x66FFFFFF), RoundedCornerShape(14.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            if (frameTick() < 0L) return@Canvas
            val ws = engine.world.worldSize.coerceAtLeast(1f)
            val sx = size.width / ws
            val sy = size.height / ws

            // Subtle road grid lines
            val roadCol = Color(0x38FFFFFF)
            for (rc in engine.world.roadCenters) {
                val px = rc * sx
                val py = rc * sy
                drawLine(roadCol, Offset(px, 0f), Offset(px, size.height), strokeWidth = 1f)
                drawLine(roadCol, Offset(0f, py), Offset(size.width, py), strokeWidth = 1f)
            }
            // Power-up dots
            for (pu in engine.powerUps) {
                if (!pu.active) continue
                drawCircle(pu.kind.color, radius = 2.4f, center = Offset(pu.x * sx, pu.y * sy))
            }
            // Holes
            val playerR = engine.playerHole.radius
            for (h in engine.holes) {
                if (!h.alive) continue
                val col = when {
                    h.isPlayer -> Color.White
                    h.radius > playerR * 1.1f -> HoleCoral
                    else -> HoleMint
                }
                drawCircle(
                    color = col,
                    radius = if (h.isPlayer) 4.2f else 3f,
                    center = Offset(h.x * sx, h.y * sy)
                )
            }
        }
    }
}
