package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CloudLeaderboardEntry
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
import com.example.ui.theme.HoleMint
import com.example.ui.theme.HoleMuted
import com.example.ui.theme.HoleScrim

@Composable
fun SkinsShopOverlay(
    profile: PlayerProfile,
    spinAngleRad: Float,
    feedbackMessage: String?,
    onSelectOrBuy: (String) -> Unit,
    onClose: () -> Unit
) {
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
                .widthIn(max = 520.dp)
                .heightIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.skins_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = HoleInk
                    )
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
                            modifier = Modifier.testTag("skins_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close),
                                tint = HoleInk
                            )
                        }
                    }
                }

                if (feedbackMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = HoleCoral,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = feedbackMessage,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 132.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f, fill = true)
                ) {
                    items(HoleCatalog.skins, key = { it.id }) { skin ->
                        val unlocked = profile.unlockedSkinIds.contains(skin.id)
                        val equipped = profile.selectedSkinId == skin.id
                        val canAfford = profile.coins >= skin.cost

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color.White,
                            shadowElevation = if (equipped) 6.dp else 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (equipped) 3.dp else 1.dp,
                                    color = if (equipped) HoleCyan else Color(0xFFE2E8F0),
                                    shape = RoundedCornerShape(22.dp)
                                )
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { onSelectOrBuy(skin.id) }
                                .testTag("skin_card_${skin.id}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(86.dp)
                                ) {
                                    SkinHolePreview(
                                        skin = skin,
                                        spinAngleRad = spinAngleRad,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (!unlocked) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xBB0F172A)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = skin.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                    color = HoleInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = when {
                                        equipped -> HoleMint
                                        unlocked -> HoleCyan
                                        canAfford -> HoleGold
                                        else -> Color(0xFFE2E8F0)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        when {
                                            equipped -> {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = stringResource(R.string.equipped),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White
                                                )
                                            }
                                            unlocked -> {
                                                Text(
                                                    text = stringResource(R.string.equip),
                                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                                    color = Color.White
                                                )
                                            }
                                            else -> {
                                                Icon(
                                                    imageVector = Icons.Rounded.MonetizationOn,
                                                    contentDescription = null,
                                                    tint = if (canAfford) HoleInk else HoleMuted,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    text = "${skin.cost}",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                                    color = if (canAfford) HoleInk else HoleMuted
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

@Composable
fun LeaderboardOverlay(
    profile: PlayerProfile,
    currentUserId: String,
    isGuest: Boolean,
    globalState: GlobalLeaderboardUiState,
    onRetryGlobal: () -> Unit,
    onRequestSignIn: () -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = Skorlarım, 1 = Rekorlar, 2 = Global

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
                .heightIn(max = 650.dp)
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
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = HoleGold,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.leaderboard_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = HoleInk
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("leaderboard_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = HoleInk
                        )
                    }
                }

                // Segmented tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tabs = listOf(
                        stringResource(R.string.tab_my_scores),
                        stringResource(R.string.tab_map_records),
                        stringResource(R.string.tab_global)
                    )
                    tabs.forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) HoleCyan else Color(0xFFE2E8F0),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedTab = idx }
                                .testTag("leaderboard_tab_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = if (active) Color.White else HoleInk,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                when (selectedTab) {
                    0 -> {
                        // Personal summary stats
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryStatBox(
                                label = stringResource(R.string.best_score_label),
                                value = "${profile.bestScore}",
                                accent = HoleGoldDark,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatBox(
                                label = stringResource(R.string.wins_label),
                                value = "${profile.wins}",
                                accent = HoleMint,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatBox(
                                label = stringResource(R.string.matches_label),
                                value = "${profile.totalMatches}",
                                accent = HoleCyanDark,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatBox(
                                label = stringResource(R.string.stat_objects),
                                value = "${profile.totalSwallowed}",
                                accent = HoleCoral,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        if (profile.recentMatches.isEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(28.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.no_matches_yet),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = HoleMuted
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(profile.recentMatches) { m ->
                                    val modeLabel = when (m.mode) {
                                        GameMode.CLASSIC -> stringResource(R.string.mode_classic)
                                        GameMode.BATTLE -> stringResource(R.string.mode_battle)
                                        GameMode.SOLO -> stringResource(R.string.mode_solo)
                                        GameMode.BLITZ -> stringResource(R.string.mode_blitz)
                                    }
                                    val mapLabel = when (m.mapId) {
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
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White,
                                        shadowElevation = 1.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (m.rank == 1) HoleGold else Color(0xFFEDF2F7),
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "#${m.rank}",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                                        color = HoleInk
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "$modeLabel • $mapLabel",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                                    color = HoleInk
                                                )
                                                Text(
                                                    text = "${stringResource(R.string.stat_objects)}: ${m.swallowed}  •  +${m.coinsEarned}",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                                    color = HoleMuted
                                                )
                                            }
                                            Text(
                                                text = "${m.score}",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = HoleCyanDark
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        // Best records broken down by map & mode
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(MapId.entries) { map ->
                                val mapMatches = profile.recentMatches.filter { it.mapId == map }
                                val bestOnMap = mapMatches.maxOfOrNull { it.score } ?: 0
                                val winsOnMap = mapMatches.count { it.rank == 1 && it.mode != GameMode.SOLO }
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
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.White,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(14.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(map.previewSwatch)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = label, style = MaterialTheme.typography.titleMedium, color = HoleInk)
                                            Text(
                                                text = "${stringResource(R.string.matches_label)}: ${mapMatches.size}  •  ${stringResource(R.string.wins_label)}: $winsOnMap",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                                color = HoleMuted
                                            )
                                        }
                                        Text(
                                            text = "$bestOnMap",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = HoleCyanDark
                                        )
                                    }
                                }
                            }
                            items(GameMode.entries) { mode ->
                                val modeMatches = profile.recentMatches.filter { it.mode == mode }
                                val bestOnMode = modeMatches.maxOfOrNull { it.score } ?: 0
                                val label = when (mode) {
                                    GameMode.CLASSIC -> stringResource(R.string.mode_classic)
                                    GameMode.BATTLE -> stringResource(R.string.mode_battle)
                                    GameMode.SOLO -> stringResource(R.string.mode_solo)
                                    GameMode.BLITZ -> stringResource(R.string.mode_blitz)
                                }
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0xFFEDF2F7),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Text(text = "$label (${stringResource(R.string.stat_best)})", style = MaterialTheme.typography.titleMedium, color = HoleInk)
                                        Text(text = "$bestOnMode", style = MaterialTheme.typography.titleLarge, color = HoleGoldDark)
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        GlobalLeaderboardTab(
                            state = globalState,
                            currentUserId = currentUserId,
                            isGuest = isGuest,
                            onRetry = onRetryGlobal,
                            onRequestSignIn = onRequestSignIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalLeaderboardTab(
    state: GlobalLeaderboardUiState,
    currentUserId: String,
    isGuest: Boolean,
    onRetry: () -> Unit,
    onRequestSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isGuest) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.padding(24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = HoleCyanDark,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.global_guest_prompt),
                        style = MaterialTheme.typography.bodyLarge,
                        color = HoleInk,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onRequestSignIn,
                        colors = ButtonDefaults.buttonColors(containerColor = HoleCyan),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("global_guest_signin_button")
                    ) {
                        Text(text = stringResource(R.string.google_sign_in_button))
                    }
                }
            }
        }
        return
    }
    when (state) {
        is GlobalLeaderboardUiState.Loading -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier.padding(28.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = HoleCyan, strokeWidth = 3.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.global_loading),
                        style = MaterialTheme.typography.bodyLarge,
                        color = HoleMuted
                    )
                }
            }
        }
        is GlobalLeaderboardUiState.Error -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier.padding(24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    shadowElevation = 2.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(22.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = HoleCoral,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.global_error),
                            style = MaterialTheme.typography.titleMedium,
                            color = HoleInk,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = HoleCyan),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("global_retry_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(text = stringResource(R.string.retry))
                        }
                    }
                }
            }
        }
        is GlobalLeaderboardUiState.Success -> {
            val entries = state.entries
            Column(modifier = modifier) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(HoleMint)
                    )
                    Text(
                        text = stringResource(R.string.global_live_badge),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = HoleMint
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "• ${entries.size} oyuncu",
                        style = MaterialTheme.typography.labelSmall,
                        color = HoleMuted
                    )
                }
                if (entries.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(28.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.global_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = HoleMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(entries.withIndex().toList(), key = { (_, e) -> e.userId.ifBlank { e.docId } }) { (idx, entry) ->
                            GlobalRankRow(
                                rank = idx + 1,
                                entry = entry,
                                isMe = entry.userId == currentUserId || entry.docId == currentUserId
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalRankRow(
    rank: Int,
    entry: CloudLeaderboardEntry,
    isMe: Boolean
) {
    val skin = HoleCatalog.skinById(entry.skinId)
    val badgeBg = when (rank) {
        1 -> Color(0xFFFFC300)
        2 -> Color(0xFFCBD5E1)
        3 -> Color(0xFFD97757)
        else -> Color(0xFFEDF2F7)
    }
    val mapLabel = when (MapId.entries.firstOrNull { it.name == entry.favoriteMap } ?: MapId.CITY) {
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
        shape = RoundedCornerShape(16.dp),
        color = if (isMe) Color(0xFFE6FAF8) else Color.White,
        shadowElevation = if (isMe) 4.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isMe) Modifier.border(2.dp, HoleCyan, RoundedCornerShape(16.dp))
                else Modifier
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = badgeBg,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        color = if (rank == 3) Color.White else HoleInk
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(skin.innerCore)
                    .border(3.5.dp, skin.outerRim, CircleShape)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.displayName.ifBlank { "Oyuncu" },
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = HoleInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isMe) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = HoleCyan
                        ) {
                            Text(
                                text = stringResource(R.string.global_you_badge),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "$mapLabel • ${stringResource(R.string.wins_label)}: ${entry.wins} • ${stringResource(R.string.matches_label)}: ${entry.totalMatches}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                    color = HoleMuted,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = "${entry.bestScore}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (rank == 1) HoleGoldDark else HoleCyanDark
            )
        }
    }
}

@Composable
private fun SummaryStatBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = HoleMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EditNameDialogOverlay(
    currentName: String,
    onSave: (String) -> Unit,
    onCancel: () -> Unit
) {
    var draft by remember(currentName) { mutableStateOf(currentName) }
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
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 340.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.player_name_hint),
                    style = MaterialTheme.typography.titleLarge,
                    color = HoleInk
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 14) draft = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nickname_input")
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("name_cancel_button")
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                    Button(
                        onClick = { onSave(draft) },
                        colors = ButtonDefaults.buttonColors(containerColor = HoleCyan),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("name_save_button")
                    ) {
                        Text(stringResource(R.string.save))
                    }
                }
            }
        }
    }
}
