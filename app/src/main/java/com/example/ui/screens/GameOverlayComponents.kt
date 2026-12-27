package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.RunSummary
import com.example.ui.components.CartoonButton
import com.example.ui.components.CoinPill
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.BerryCoralDark
import com.example.ui.theme.CloudWhite
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.HoneyGoldDark
import com.example.ui.theme.PlumInk
import com.example.ui.theme.PlumMuted
import com.example.ui.theme.SunnyMint
import com.example.ui.theme.SunnyMintDark

@Composable
fun HomeOverlay(
    bestScore: Long,
    totalCoins: Long,
    musicEnabled: Boolean,
    sfxEnabled: Boolean,
    onToggleMusic: () -> Unit,
    onToggleSfx: () -> Unit,
    onPlayClicked: () -> Unit,
    onEditNameClicked: () -> Unit,
    onSignOutClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val bobTransition = rememberInfiniteTransition(label = "home_title_bob")
    val titleFloat by bobTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "title_float"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top utility bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CoinPill(coins = totalCoins)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SoundIconButton(
                    icon = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                    active = musicEnabled,
                    contentDescription = stringResource(R.string.cd_toggle_music),
                    testTag = "toggle_music_button",
                    onClick = onToggleMusic
                )
                SoundIconButton(
                    icon = if (sfxEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    active = sfxEnabled,
                    contentDescription = stringResource(R.string.cd_toggle_sfx),
                    testTag = "toggle_sfx_button",
                    onClick = onToggleSfx
                )
                Box {
                    SoundIconButton(
                        icon = Icons.Rounded.MoreVert,
                        active = true,
                        contentDescription = stringResource(R.string.cd_player_menu),
                        testTag = "player_menu_button",
                        onClick = { menuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_edit_name)) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEditNameClicked()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_sign_out)) },
                            leadingIcon = { Icon(Icons.Rounded.Logout, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onSignOutClicked()
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        // Floating cartoon title + best badge above the bouncing critter
        Column(
            modifier = Modifier.offset(y = titleFloat.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = BerryCoral,
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = "COLOR",
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 36.sp),
                        color = CloudWhite,
                        modifier = Modifier
                            .border(2.5.dp, CloudWhite.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SunnyMint,
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = "JUMP",
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 36.sp),
                        color = CloudWhite,
                        modifier = Modifier
                            .border(2.5.dp, CloudWhite.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = CircleShape,
                color = CloudWhite.copy(alpha = 0.92f),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = stringResource(R.string.cd_crown_icon),
                        tint = HoneyGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${stringResource(R.string.label_best)}: $bestScore",
                        style = MaterialTheme.typography.titleMedium,
                        color = PlumInk
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        // Main Play CTA anchored in the comfortable lower thumb zone
        CartoonButton(
            text = stringResource(R.string.action_play),
            onClick = onPlayClicked,
            containerColor = BerryCoral,
            shadowColor = BerryCoralDark,
            height = 66.dp,
            fillWidth = true,
            modifier = Modifier.widthIn(max = 260.dp),
            testTag = "play_button",
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = CloudWhite,
                    modifier = Modifier.size(30.dp)
                )
            }
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.label_tap_to_jump),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
            color = PlumInk.copy(alpha = 0.72f)
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun PlayingHud(
    score: Long,
    coinsCollected: Long,
    comboCount: Int,
    musicEnabled: Boolean,
    sfxEnabled: Boolean,
    onToggleMusic: () -> Unit,
    onToggleSfx: () -> Unit,
    onPauseClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(horizontalAlignment = Alignment.Start) {
            CoinPill(coins = coinsCollected, compact = true)
            Spacer(Modifier.height(6.dp))
            AnimatedVisibility(visible = comboCount >= 3) {
                Surface(
                    shape = CircleShape,
                    color = HoneyGold,
                    shadowElevation = 3.dp
                ) {
                    Text(
                        text = "x$comboCount!",
                        style = MaterialTheme.typography.labelLarge,
                        color = PlumInk,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Giant readable live score counter
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PlumInk.copy(alpha = 0.24f)
        ) {
            Text(
                text = score.toString(),
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 44.sp),
                color = CloudWhite,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            SoundIconButton(
                icon = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                active = musicEnabled,
                contentDescription = stringResource(R.string.cd_toggle_music),
                testTag = "hud_toggle_music",
                onClick = onToggleMusic
            )
            SoundIconButton(
                icon = if (sfxEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                active = sfxEnabled,
                contentDescription = stringResource(R.string.cd_toggle_sfx),
                testTag = "hud_toggle_sfx",
                onClick = onToggleSfx
            )
            SoundIconButton(
                icon = Icons.Rounded.Pause,
                active = true,
                contentDescription = stringResource(R.string.cd_pause),
                testTag = "pause_button",
                onClick = onPauseClicked
            )
        }
    }
}

@Composable
fun PauseOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = CloudWhite.copy(alpha = 0.97f),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .border(3.dp, CloudWhite, RoundedCornerShape(30.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_paused),
                    style = MaterialTheme.typography.headlineLarge,
                    color = PlumInk
                )
                Spacer(Modifier.height(4.dp))
                CartoonButton(
                    text = stringResource(R.string.action_resume),
                    onClick = onResume,
                    fillWidth = true,
                    containerColor = SunnyMint,
                    shadowColor = SunnyMintDark,
                    testTag = "resume_button",
                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = CloudWhite) }
                )
                CartoonButton(
                    text = stringResource(R.string.action_restart),
                    onClick = onRestart,
                    fillWidth = true,
                    containerColor = HoneyGold,
                    shadowColor = HoneyGoldDark,
                    contentColor = PlumInk,
                    testTag = "pause_restart_button",
                    leadingIcon = { Icon(Icons.Rounded.Refresh, null, tint = PlumInk) }
                )
                CartoonButton(
                    text = stringResource(R.string.action_home),
                    onClick = onHome,
                    fillWidth = true,
                    containerColor = BerryCoral,
                    shadowColor = BerryCoralDark,
                    testTag = "pause_home_button",
                    leadingIcon = { Icon(Icons.Rounded.Home, null, tint = CloudWhite) }
                )
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    summary: RunSummary,
    onRestart: () -> Unit,
    onHome: () -> Unit,
    onOpenCharacters: () -> Unit,
    onOpenLeaderboard: () -> Unit
) {
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = 0.65f, stiffness = 400f), initialScale = 0.85f)
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = CloudWhite.copy(alpha = 0.97f),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .padding(horizontal = 24.dp)
                .border(3.dp, if (summary.isNewBest) HoneyGold else CloudWhite, RoundedCornerShape(32.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (summary.isNewBest) {
                    Surface(
                        shape = CircleShape,
                        color = HoneyGold
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = PlumInk,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.label_new_best),
                                style = MaterialTheme.typography.labelLarge,
                                color = PlumInk
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                } else {
                    Text(
                        text = stringResource(R.string.label_game_over),
                        style = MaterialTheme.typography.headlineLarge,
                        color = BerryCoral
                    )
                    Spacer(Modifier.height(4.dp))
                }

                // Score & Coins summary cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = stringResource(R.string.label_score),
                        value = summary.score.toString(),
                        bg = Color(0xFFFFF0F4),
                        accent = BerryCoral,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = stringResource(R.string.label_best),
                        value = summary.bestAfterRun.toString(),
                        bg = Color(0xFFFFF8E1),
                        accent = HoneyGoldDark,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = stringResource(R.string.label_coins),
                        value = "+${summary.coinsCollected}",
                        bg = Color(0xFFE8FBF5),
                        accent = SunnyMintDark,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(20.dp))

                CartoonButton(
                    text = stringResource(R.string.action_play_again),
                    onClick = onRestart,
                    fillWidth = true,
                    height = 60.dp,
                    containerColor = BerryCoral,
                    shadowColor = BerryCoralDark,
                    testTag = "play_again_button",
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = CloudWhite,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CartoonButton(
                        text = stringResource(R.string.tab_characters),
                        onClick = onOpenCharacters,
                        height = 48.dp,
                        fillWidth = true,
                        containerColor = SunnyMint,
                        shadowColor = SunnyMintDark,
                        modifier = Modifier.weight(1f),
                        testTag = "gameover_critters_button",
                        leadingIcon = {
                            Icon(Icons.Rounded.Pets, null, tint = CloudWhite, modifier = Modifier.size(18.dp))
                        }
                    )
                    CartoonButton(
                        text = "Ranks",
                        onClick = onOpenLeaderboard,
                        height = 48.dp,
                        fillWidth = true,
                        containerColor = HoneyGold,
                        shadowColor = HoneyGoldDark,
                        contentColor = PlumInk,
                        modifier = Modifier.weight(1f),
                        testTag = "gameover_ranks_button",
                        leadingIcon = {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = PlumInk, modifier = Modifier.size(18.dp))
                        }
                    )
                }

                Spacer(Modifier.height(8.dp))
                IconButton(
                    onClick = onHome,
                    modifier = Modifier.testTag("gameover_home_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = stringResource(R.string.action_home),
                            tint = PlumMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    bg: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(bg, RoundedCornerShape(20.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp),
            color = PlumInk,
            maxLines = 1
        )
    }
}

@Composable
fun SoundIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(
                    if (active) CloudWhite.copy(alpha = 0.92f) else PlumInk.copy(alpha = 0.35f),
                    CircleShape
                )
                .border(
                    width = 1.5.dp,
                    color = CloudWhite.copy(alpha = 0.7f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) PlumInk else CloudWhite,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
