package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CharacterCatalog
import com.example.model.CritterExpression
import com.example.model.LeaderboardEntry
import com.example.model.PlayerProfile
import com.example.model.UiState
import com.example.ui.components.CartoonButton
import com.example.ui.components.CritterAvatarCanvas
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.BerryCoralDark
import com.example.ui.theme.CloudWhite
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.MedalBronze
import com.example.ui.theme.MedalGold
import com.example.ui.theme.MedalSilver
import com.example.ui.theme.PlumInk
import com.example.ui.theme.PlumMuted
import com.example.ui.theme.SkyCyanBottom
import com.example.ui.theme.SkyCyanTop
import com.example.ui.theme.SunnyMint

@Composable
fun LeaderboardScreen(
    profile: PlayerProfile,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(SkyCyanTop, SkyCyanBottom, Color(0xFFFFF5E8)))
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.label_leaderboard_title),
                style = MaterialTheme.typography.headlineLarge,
                color = CloudWhite
            )
            Text(
                text = stringResource(R.string.label_leaderboard_subtitle),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = PlumInk.copy(alpha = 0.78f)
            )

            Spacer(Modifier.height(14.dp))

            // Player's personal rank highlight card
            val entries = (leaderboardState as? UiState.Success)?.data.orEmpty()
            val myRankIndex = entries.indexOfFirst { it.userId == profile.userId }
            PlayerRankBanner(
                profile = profile,
                rank = if (myRankIndex >= 0) myRankIndex + 1 else null
            )

            Spacer(Modifier.height(14.dp))

            when (leaderboardState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = CloudWhite, strokeWidth = 4.dp)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.label_loading),
                                style = MaterialTheme.typography.titleMedium,
                                color = PlumInk
                            )
                        }
                    }
                }
                is UiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = CloudWhite.copy(alpha = 0.95f),
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = BerryCoral,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.error_leaderboard_load),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                color = PlumInk,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(14.dp))
                            CartoonButton(
                                text = stringResource(R.string.action_retry),
                                onClick = onRetry,
                                containerColor = BerryCoral,
                                shadowColor = BerryCoralDark,
                                testTag = "leaderboard_retry_button",
                                leadingIcon = {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CloudWhite)
                                }
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    if (leaderboardState.data.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = CloudWhite.copy(alpha = 0.95f),
                            shadowElevation = 6.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = HoneyGold,
                                    modifier = Modifier.size(52.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.label_leaderboard_empty),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PlumInk,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(
                                items = leaderboardState.data,
                                key = { _, entry -> entry.userId.ifBlank { entry.id } }
                            ) { index, entry ->
                                LeaderboardRow(
                                    rank = index + 1,
                                    entry = entry,
                                    isCurrentUser = entry.userId == profile.userId
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerRankBanner(profile: PlayerProfile, rank: Int?) {
    val def = CharacterCatalog.byId(profile.selectedCharacterId)
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = PlumInk,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .background(def.highlightColor.copy(alpha = 0.25f), CircleShape)
                    .border(2.dp, def.bodyColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                CritterAvatarCanvas(
                    character = def,
                    modifier = Modifier.size(46.dp),
                    expression = CritterExpression.EXCITED
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (rank != null) "RANK #$rank • ${profile.displayName}" else profile.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = CloudWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (rank != null) {
                        "${profile.totalRuns} runs played"
                    } else {
                        stringResource(R.string.label_unranked)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = CloudWhite.copy(alpha = 0.72f)
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(R.string.label_best),
                    style = MaterialTheme.typography.labelSmall,
                    color = HoneyGold
                )
                Text(
                    text = profile.bestScore.toString(),
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                    color = CloudWhite
                )
            }
        }
    }
}

@Composable
private fun LeaderboardRow(
    rank: Int,
    entry: LeaderboardEntry,
    isCurrentUser: Boolean
) {
    val def = CharacterCatalog.byId(entry.selectedCharacterId)
    val badgeColor = when (rank) {
        1 -> MedalGold
        2 -> MedalSilver
        3 -> MedalBronze
        else -> Color(0xFFEAF0FA)
    }
    val borderColor = when {
        isCurrentUser -> SunnyMint
        rank == 1 -> MedalGold
        else -> CloudWhite
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isCurrentUser) Color(0xFFEFFFFA) else CloudWhite.copy(alpha = 0.96f),
        shadowElevation = if (rank <= 3 || isCurrentUser) 6.dp else 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(if (isCurrentUser || rank == 1) 2.5.dp else 1.dp, borderColor, RoundedCornerShape(22.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rank medal badge
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(badgeColor, CircleShape)
                    .border(1.5.dp, CloudWhite, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = rank.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = PlumInk
                )
            }

            Spacer(Modifier.width(10.dp))

            // Character avatar
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(def.highlightColor.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                CritterAvatarCanvas(
                    character = def,
                    modifier = Modifier.size(38.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isCurrentUser) "${entry.displayName} (You)" else entry.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = PlumInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = def.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = PlumMuted
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (rank == 1) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = stringResource(R.string.cd_crown_icon),
                        tint = HoneyGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = entry.bestScore.toString(),
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                    color = PlumInk
                )
            }
        }
    }
}
