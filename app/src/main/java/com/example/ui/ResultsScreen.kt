package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ConfettiPiece
import com.example.data.GameMode
import com.example.data.HudSnapshot
import com.example.ui.theme.HoleCoral
import com.example.ui.theme.HoleCyan
import com.example.ui.theme.HoleCyanDark
import com.example.ui.theme.HoleGold
import com.example.ui.theme.HoleGoldDark
import com.example.ui.theme.HoleInk
import com.example.ui.theme.HoleMint
import com.example.ui.theme.HoleMuted
import com.example.ui.theme.HoleScrim

@Composable
fun ResultsScreen(
    hud: HudSnapshot,
    confetti: List<ConfettiPiece>,
    frameTick: () -> Long,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit,
    onOpenSkins: () -> Unit
) {
    val isChampion = (hud.gameMode != GameMode.SOLO && hud.rank == 1) ||
        (hud.gameMode == GameMode.SOLO && hud.cityPercent >= 80)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HoleScrim)
    ) {
        // Animated confetti celebration canvas
        if (confetti.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (frameTick() < 0L) return@Canvas
                confetti.forEach { piece ->
                    val px = piece.x * size.width
                    val py = piece.y * size.height
                    rotate(piece.angle, pivot = Offset(px, py)) {
                        drawRect(
                            color = piece.color,
                            topLeft = Offset(px - piece.w * 0.5f, py - piece.h * 0.5f),
                            size = Size(piece.w, piece.h)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .widthIn(max = 480.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = Color.White,
                shadowElevation = 20.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(20.dp)
                ) {
                    // Rank / Trophy badge
                    Surface(
                        shape = CircleShape,
                        color = if (isChampion) HoleGold else if (hud.rank <= 3) HoleCyan else Color(0xFFEDF2F7),
                        modifier = Modifier.size(76.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = if (isChampion) HoleInk else if (hud.rank <= 3) Color.White else HoleMuted,
                                modifier = Modifier.size(42.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = when {
                            hud.eliminatedPermanently -> stringResource(R.string.eliminated)
                            isChampion -> stringResource(R.string.champion)
                            else -> stringResource(R.string.match_finished)
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (hud.eliminatedPermanently) HoleCoral else HoleInk
                    )

                    if (hud.isNewRecord) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = HoleGold
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = HoleInk, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.new_record),
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                    color = HoleInk
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Stats Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ResultStatCard(
                            label = stringResource(R.string.stat_rank),
                            value = if (hud.gameMode == GameMode.SOLO) "%${hud.cityPercent}" else "#${hud.rank}",
                            color = HoleCyanDark,
                            modifier = Modifier.weight(1f)
                        )
                        ResultStatCard(
                            label = stringResource(R.string.stat_score),
                            value = "${hud.score}",
                            color = HoleInk,
                            modifier = Modifier.weight(1f)
                        )
                        ResultStatCard(
                            label = stringResource(R.string.stat_objects),
                            value = "${hud.swallowedCount}",
                            color = HoleMint,
                            modifier = Modifier.weight(1f)
                        )
                        ResultStatCard(
                            label = stringResource(R.string.stat_rivals),
                            value = "${hud.rivalsEaten}",
                            color = HoleCoral,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Coins earned pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFF8E1)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = HoleGoldDark,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "+${hud.coinsEarnedLastMatch} ${stringResource(R.string.stat_coins)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = HoleInk
                            )
                        }
                    }

                    // Standings table (Classic & Battle)
                    if (hud.gameMode != GameMode.SOLO && hud.leaderboard.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFFF1F5F9),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                hud.leaderboard.forEach { entry ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (entry.isPlayer) Color(0x2800C2B8) else Color.Transparent)
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "#${entry.rank}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                            color = if (entry.rank == 1) HoleGoldDark else HoleMuted,
                                            modifier = Modifier.width(30.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(entry.color)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = entry.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (entry.isPlayer) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = HoleInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${entry.score}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                            color = if (entry.isPlayer) HoleCyanDark else HoleInk
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Primary CTA: Play Again
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = HoleCyan,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .clickable { onPlayAgain() }
                            .testTag("play_again_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.play_again),
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                                color = Color.White
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFFEDF2F7),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onMainMenu() }
                                .testTag("results_menu_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.Home, contentDescription = null, tint = HoleInk, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.main_menu), style = MaterialTheme.typography.labelLarge, color = HoleInk)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = HoleCoral,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onOpenSkins() }
                                .testTag("results_skins_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.Palette, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.skins_title), style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultStatCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF1F5F9),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = color,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = HoleMuted,
                maxLines = 1
            )
        }
    }
}
