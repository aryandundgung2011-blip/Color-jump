package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CharacterCatalog
import com.example.model.CharacterDef
import com.example.model.CritterExpression
import com.example.model.PlayerProfile
import com.example.ui.components.CartoonButton
import com.example.ui.components.CoinPill
import com.example.ui.components.CritterAvatarCanvas
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.BerryCoralDark
import com.example.ui.theme.CloudWhite
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.HoneyGoldDark
import com.example.ui.theme.PlumInk
import com.example.ui.theme.PlumMuted
import com.example.ui.theme.SkyCyanBottom
import com.example.ui.theme.SkyCyanTop
import com.example.ui.theme.SunnyMint
import com.example.ui.theme.SunnyMintDark
import kotlin.math.PI

@Composable
fun CharactersScreen(
    profile: PlayerProfile,
    isBusy: Boolean,
    onUnlockOrEquip: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val bobTransition = rememberInfiniteTransition(label = "shop_bob")
    val phase by bobTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bob_phase"
    )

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
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.label_characters_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = CloudWhite
                    )
                    Text(
                        text = stringResource(R.string.label_characters_subtitle),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = PlumInk.copy(alpha = 0.78f),
                        maxLines = 2
                    )
                }
                CoinPill(coins = profile.totalCoins)
            }

            Spacer(Modifier.height(14.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(CharacterCatalog.all, key = { _, it -> it.id }) { index, def ->
                    val unlocked = def.id == "pip" || def.id in profile.unlockedCharacterIds
                    val equipped = def.id == profile.selectedCharacterId
                    val canAfford = profile.totalCoins >= def.price
                    CharacterCard(
                        def = def,
                        unlocked = unlocked,
                        equipped = equipped,
                        canAfford = canAfford,
                        isBusy = isBusy,
                        bobPhase = phase + index * 0.9f,
                        onClick = { onUnlockOrEquip(def.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CharacterCard(
    def: CharacterDef,
    unlocked: Boolean,
    equipped: Boolean,
    canAfford: Boolean,
    isBusy: Boolean,
    bobPhase: Float,
    onClick: () -> Unit
) {
    val borderColor = when {
        equipped -> SunnyMint
        unlocked -> def.bodyColor.copy(alpha = 0.55f)
        else -> CloudWhite
    }
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = CloudWhite.copy(alpha = 0.96f),
        shadowElevation = if (equipped) 10.dp else 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (equipped) 3.dp else 2.dp,
                color = borderColor,
                shape = RoundedCornerShape(26.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Live animated critter stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                def.highlightColor.copy(alpha = 0.55f),
                                def.bodyColor.copy(alpha = 0.22f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                CritterAvatarCanvas(
                    character = def,
                    modifier = Modifier.size(92.dp),
                    expression = if (equipped) CritterExpression.EXCITED else CritterExpression.HAPPY,
                    bobPhase = bobPhase
                )
                if (!unlocked) {
                    Surface(
                        shape = CircleShape,
                        color = PlumInk.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = stringResource(R.string.cd_lock_icon),
                            tint = CloudWhite,
                            modifier = Modifier
                                .padding(5.dp)
                                .size(14.dp)
                        )
                    }
                } else if (equipped) {
                    Surface(
                        shape = CircleShape,
                        color = SunnyMint,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = stringResource(R.string.action_equipped),
                            tint = CloudWhite,
                            modifier = Modifier
                                .padding(3.dp)
                                .size(16.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = def.name,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                color = PlumInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = def.title,
                style = MaterialTheme.typography.bodyMedium,
                color = PlumMuted,
                maxLines = 1
            )

            Spacer(Modifier.height(8.dp))

            // Trail color swatches
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                def.trailColors.take(4).forEach { col ->
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(col, CircleShape)
                            .border(1.dp, PlumInk.copy(alpha = 0.2f), CircleShape)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            when {
                equipped -> {
                    CartoonButton(
                        text = stringResource(R.string.action_equipped),
                        onClick = {},
                        enabled = false,
                        fillWidth = true,
                        height = 48.dp,
                        containerColor = SunnyMint,
                        shadowColor = SunnyMintDark,
                        contentColor = CloudWhite,
                        testTag = "character_equipped_${def.id}"
                    )
                }
                unlocked -> {
                    CartoonButton(
                        text = stringResource(R.string.action_equip),
                        onClick = onClick,
                        enabled = !isBusy,
                        fillWidth = true,
                        height = 48.dp,
                        containerColor = SunnyMint,
                        shadowColor = SunnyMintDark,
                        testTag = "character_equip_${def.id}"
                    )
                }
                else -> {
                    CartoonButton(
                        text = def.price.toString(),
                        onClick = onClick,
                        enabled = !isBusy,
                        fillWidth = true,
                        height = 48.dp,
                        containerColor = if (canAfford) HoneyGold else BerryCoral.copy(alpha = 0.55f),
                        shadowColor = if (canAfford) HoneyGoldDark else BerryCoralDark.copy(alpha = 0.55f),
                        contentColor = if (canAfford) PlumInk else CloudWhite,
                        testTag = "character_unlock_${def.id}",
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = if (canAfford) PlumInk else CloudWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
            }
        }
    }
}
