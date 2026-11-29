package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CommanderState
import com.example.data.HeroCatalog
import com.example.data.HeroRarity
import com.example.data.HeroRecord
import com.example.data.RecruitOutcome
import com.example.ui.theme.BunkerBorder
import com.example.ui.theme.BunkerObsidian
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.BunkerSurfaceElevated
import com.example.ui.theme.MossSage
import com.example.ui.theme.RarityN
import com.example.ui.theme.RarityR
import com.example.ui.theme.RaritySR
import com.example.ui.theme.RaritySSR
import com.example.ui.theme.RarityUR
import com.example.ui.theme.SupplyGold
import com.example.ui.theme.TriageCrimson
import com.example.ui.theme.WarmBone

@Composable
fun HeroesScreen(
    state: CommanderState,
    heroes: List<HeroRecord>,
    isBusy: Boolean,
    latestOutcome: RecruitOutcome?,
    onRecruitSpin: () -> Unit,
    onDismissOutcome: () -> Unit,
    onTrainHero: (HeroRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedHero by remember { mutableStateOf<HeroRecord?>(null) }
    var showPoolDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BunkerObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            RecruitmentConsoleCard(
                state = state,
                isBusy = isBusy,
                onRecruitSpin = onRecruitSpin,
                onShowPool = { showPoolDialog = true },
                modifier = Modifier.widthIn(max = 680.dp)
            )
        }

        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECRUITED HEROES (${heroes.size})",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SupplyGold
                )
                Text(
                    text = "Tap card for dossier",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(heroes, key = { it.heroKey }) { hero ->
            HeroRosterCard(
                hero = hero,
                coins = state.coins,
                isBusy = isBusy,
                onClick = { selectedHero = hero },
                onTrain = { onTrainHero(hero) },
                modifier = Modifier.widthIn(max = 680.dp)
            )
        }
    }

    if (latestOutcome != null) {
        AlertDialog(
            onDismissRequest = onDismissOutcome,
            containerColor = BunkerSurface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = SupplyGold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (latestOutcome.guaranteedHero != null) {
                            "MILESTONE HERO RECRUITED!"
                        } else {
                            "SUPPLY SIGNAL #${latestOutcome.spinNumber}"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = SupplyGold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = latestOutcome.rewardSummary,
                        style = MaterialTheme.typography.titleMedium,
                        color = WarmBone
                    )
                    val hero = latestOutcome.guaranteedHero
                    if (hero != null) {
                        Text(
                            text = "${hero.role} · Skill: ${hero.skill}\nATK ${hero.attack} · DEF ${hero.defense} · HP ${hero.hp}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MossSage
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onDismissOutcome,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SupplyGold,
                        contentColor = BunkerObsidian
                    )
                ) {
                    Text("CONFIRM", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    val dossierHero = selectedHero
    if (dossierHero != null) {
        val bio = remember(dossierHero.heroKey) {
            (listOf(HeroCatalog.starterHero) + HeroCatalog.recruitPool)
                .firstOrNull { it.heroKey == dossierHero.heroKey }
                ?.bio ?: "Active compound survivor."
        }
        AlertDialog(
            onDismissRequest = { selectedHero = null },
            containerColor = BunkerSurface,
            title = {
                Text(
                    text = "${dossierHero.name} [${dossierHero.rarity}]",
                    style = MaterialTheme.typography.headlineSmall,
                    color = rarityColor(HeroRarity.safeFrom(dossierHero.rarity))
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${dossierHero.role} · Level ${dossierHero.level} (Copies: ${dossierHero.copies})",
                        style = MaterialTheme.typography.titleSmall,
                        color = SupplyGold
                    )
                    Text(
                        text = bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmBone
                    )
                    Text(
                        text = "Signature Skill: ${dossierHero.skill}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MossSage
                    )
                    Text(
                        text = "ATK ${dossierHero.attack}   DEF ${dossierHero.defense}   HP ${dossierHero.hp}",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmBone
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedHero = null }) {
                    Text("CLOSE", color = SupplyGold)
                }
            }
        )
    }

    if (showPoolDialog) {
        AlertDialog(
            onDismissRequest = { showPoolDialog = false },
            containerColor = BunkerSurface,
            title = {
                Text(
                    text = "RECRUITMENT RADIO ODDS",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SupplyGold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Guaranteed Hero Milestones: 30 (SSR), 60 (SSR), 150 (UR), and 400 (UR) cumulative spins.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmBone
                    )
                    Text(
                        text = "Standard supply drop odds: 2% 20 Coins · 20% 25 Wood · 20% 20 Water · 20% 20 Food · 20% 15 Metal · 18% 5 Medicine.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Featured Pool: ${HeroCatalog.recruitPool.joinToString { "${it.name} (${it.rarity.label})" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MossSage
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPoolDialog = false }) {
                    Text("GOT IT", color = SupplyGold)
                }
            }
        )
    }
}

@Composable
private fun RecruitmentConsoleCard(
    state: CommanderState,
    isBusy: Boolean,
    onRecruitSpin: () -> Unit,
    onShowPool: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nextMilestone = when {
        state.spinCount < 30L -> 30L
        state.spinCount < 60L -> 60L
        state.spinCount < 150L -> 150L
        else -> 400L
    }
    val progress = (state.spinCount.toFloat() / nextMilestone.toFloat()).coerceIn(0f, 1f)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = BunkerSurface),
        border = BorderStroke(1.dp, BunkerBorder)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_recruit_banner),
                    contentDescription = "Recruitment command desk and radio",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, BunkerObsidian.copy(alpha = 0.90f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = "SURVIVOR RECRUITMENT RADIO",
                        style = MaterialTheme.typography.headlineSmall,
                        color = SupplyGold
                    )
                    Text(
                        text = "Cards: ${state.cards} · Total Spins: ${state.spinCount} · Next Guarantee @ $nextMilestone",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmBone
                    )
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = SupplyGold,
                    trackColor = BunkerObsidian
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Guaranteed hero at 30 (SSR) / 60 (SSR) / 150 (UR) / 400 (UR) spins.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onRecruitSpin,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("recruit_spin_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SupplyGold,
                            contentColor = BunkerObsidian
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Style,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.recruit_card_cta),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = onShowPool,
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("recruit_odds_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BunkerBorder)
                    ) {
                        Text(
                            text = "ODDS",
                            style = MaterialTheme.typography.labelLarge,
                            color = WarmBone
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroRosterCard(
    hero: HeroRecord,
    coins: Long,
    isBusy: Boolean,
    onClick: () -> Unit,
    onTrain: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rarity = HeroRarity.safeFrom(hero.rarity)
    val badgeColor = rarityColor(rarity)
    val trainCost = (20L * hero.level).coerceAtMost(500L)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("hero_card_${hero.heroKey}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BunkerSurface),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = badgeColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, badgeColor)
                    ) {
                        Text(
                            text = rarity.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = hero.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = WarmBone
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Badge,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${hero.role} · Lv.${hero.level} · Skill: ${hero.skill}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBadge(icon = Icons.Filled.Bolt, label = "ATK ${hero.attack}", tint = SupplyGold)
                    StatBadge(icon = Icons.Filled.Shield, label = "DEF ${hero.defense}", tint = MossSage)
                    StatBadge(icon = Icons.Filled.Favorite, label = "HP ${hero.hp}", tint = TriageCrimson)
                }

                OutlinedButton(
                    onClick = onTrain,
                    enabled = !isBusy && coins >= trainCost && hero.level < 100L,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("train_hero_${hero.heroKey}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (coins >= trainCost) MossSage else BunkerBorder)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Upgrade,
                        contentDescription = null,
                        tint = if (coins >= trainCost) MossSage else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$trainCost C",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (coins >= trainCost) MossSage else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = BunkerSurfaceElevated
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = WarmBone
            )
        }
    }
}

private fun rarityColor(rarity: HeroRarity): Color = when (rarity) {
    HeroRarity.N -> RarityN
    HeroRarity.R -> RarityR
    HeroRarity.SR -> RaritySR
    HeroRarity.SSR -> RaritySSR
    HeroRarity.UR -> RarityUR
}
