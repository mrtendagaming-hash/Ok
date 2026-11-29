package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CommanderState
import com.example.data.FieldLogEntry
import com.example.ui.theme.BunkerBorder
import com.example.ui.theme.BunkerDeepSlate
import com.example.ui.theme.BunkerObsidian
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.MossSage
import com.example.ui.theme.SupplyGold
import com.example.ui.theme.TriageCrimson
import com.example.ui.theme.WarmBone

@Composable
fun FieldOpsDrawerContent(
    state: CommanderState,
    logs: List<FieldLogEntry>,
    todayKey: String,
    isBusy: Boolean,
    onClaimMission: (String) -> Unit,
    onClaimDailyPack: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var packDialogInfo by remember { mutableStateOf<Pair<String, String>?>(null) }

    ModalDrawerSheet(
        modifier = modifier.width(328.dp),
        drawerContainerColor = BunkerDeepSlate,
        drawerContentColor = WarmBone
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.drawer_title),
                style = MaterialTheme.typography.headlineSmall,
                color = SupplyGold
            )
            Text(
                text = "Commander: ${state.commanderName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = BunkerBorder)

            // Daily Missions
            DrawerSectionHeader(icon = Icons.Filled.Today, title = "DAILY MISSIONS")
            MissionRowCard(
                title = "Rescue 3 Survivors",
                progress = state.survivorsRescuedDaily,
                target = 3L,
                claimed = state.dailyRescueClaimed,
                rewardLabel = "+2 Cards, +25 Coins",
                isBusy = isBusy,
                testTag = "claim_daily_rescue",
                onClaim = { onClaimMission("daily_rescue") }
            )
            MissionRowCard(
                title = "Collect 50 Wood",
                progress = state.woodCollectedDaily,
                target = 50L,
                claimed = state.dailyWoodClaimed,
                rewardLabel = "+1 Card, +20 Metal",
                isBusy = isBusy,
                testTag = "claim_daily_wood",
                onClaim = { onClaimMission("daily_wood") }
            )
            MissionRowCard(
                title = "Treat 2 Patients",
                progress = state.patientsTreatedDaily,
                target = 2L,
                claimed = state.dailyTreatClaimed,
                rewardLabel = "+2 Cards, +4 Medicine",
                isBusy = isBusy,
                testTag = "claim_daily_treat",
                onClaim = { onClaimMission("daily_treat") }
            )

            HorizontalDivider(color = BunkerBorder)

            // Weekly Missions
            DrawerSectionHeader(icon = Icons.Filled.DateRange, title = "WEEKLY MISSIONS")
            MissionRowCard(
                title = "Defeat 5 Threats / Bosses",
                progress = state.bossesDefeatedWeekly,
                target = 5L,
                claimed = state.weeklyBossClaimed,
                rewardLabel = "+5 Cards, +80 Coins",
                isBusy = isBusy,
                testTag = "claim_weekly_boss",
                onClaim = { onClaimMission("weekly_boss") }
            )
            MissionRowCard(
                title = "Upgrade 3 Buildings",
                progress = state.buildingsUpgradedWeekly,
                target = 3L,
                claimed = state.weeklyUpgradeClaimed,
                rewardLabel = "+4 Cards, +60 Wood",
                isBusy = isBusy,
                testTag = "claim_weekly_upgrade",
                onClaim = { onClaimMission("weekly_upgrade") }
            )
            MissionRowCard(
                title = "Rescue 20 Survivors",
                progress = state.survivorsRescuedWeekly,
                target = 20L,
                claimed = state.weeklyRescueClaimed,
                rewardLabel = "+8 Cards, +120 Coins",
                isBusy = isBusy,
                testTag = "claim_weekly_rescue",
                onClaim = { onClaimMission("weekly_rescue") }
            )

            HorizontalDivider(color = BunkerBorder)

            // Supply Packs (Daily, Weekly, Monthly matching Godot side_items)
            DrawerSectionHeader(icon = Icons.Filled.CardGiftcard, title = "SUPPLY PACKS")

            val dailyAlreadyClaimed = state.dailyPackClaimedDate == todayKey
            Button(
                onClick = onClaimDailyPack,
                enabled = !isBusy && !dailyAlreadyClaimed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("claim_daily_pack_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SupplyGold,
                    contentColor = BunkerObsidian
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.CardGiftcard,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (dailyAlreadyClaimed) "DAILY PACK CLAIMED" else "DAILY FREE PACK",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
                onClick = {
                    packDialogInfo = "Weekly Pack" to
                        "Weekly pack: optional paid offer with bonus Wood, Metal, and Recruitment Cards. In-app purchases are disabled in this prototype."
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("weekly_pack_info_button"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BunkerBorder)
            ) {
                Icon(
                    imageVector = Icons.Filled.Inventory2,
                    contentDescription = null,
                    tint = MossSage,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("WEEKLY PACK", style = MaterialTheme.typography.labelLarge, color = WarmBone)
            }

            OutlinedButton(
                onClick = {
                    packDialogInfo = "Monthly Pack" to
                        "Monthly subscription concept: recurring daily supply benefits and priority recruitment access. Purchases are disabled in this prototype."
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("monthly_pack_info_button"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BunkerBorder)
            ) {
                Icon(
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = null,
                    tint = SupplyGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("MONTHLY PACK", style = MaterialTheme.typography.labelLarge, color = SupplyGold)
            }

            if (logs.isNotEmpty()) {
                HorizontalDivider(color = BunkerBorder)
                DrawerSectionHeader(icon = Icons.Filled.CalendarMonth, title = "RECENT FIELD LOGS")
                logs.take(5).forEach { log ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BunkerSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "[${log.category}] ${log.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, TriageCrimson.copy(alpha = 0.7f))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = TriageCrimson,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.sign_out),
                    style = MaterialTheme.typography.labelLarge,
                    color = TriageCrimson
                )
            }
        }
    }

    val info = packDialogInfo
    if (info != null) {
        AlertDialog(
            onDismissRequest = { packDialogInfo = null },
            containerColor = BunkerSurface,
            title = {
                Text(text = info.first, style = MaterialTheme.typography.headlineSmall, color = SupplyGold)
            },
            text = {
                Text(text = info.second, style = MaterialTheme.typography.bodyMedium, color = WarmBone)
            },
            confirmButton = {
                TextButton(onClick = { packDialogInfo = null }) {
                    Text("CLOSE", color = SupplyGold)
                }
            }
        )
    }
}

@Composable
private fun DrawerSectionHeader(
    icon: ImageVector,
    title: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SupplyGold,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = SupplyGold
        )
    }
}

@Composable
private fun MissionRowCard(
    title: String,
    progress: Long,
    target: Long,
    claimed: Boolean,
    rewardLabel: String,
    isBusy: Boolean,
    testTag: String,
    onClaim: () -> Unit
) {
    val ratio = (progress.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    val canClaim = !claimed && progress >= target

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BunkerSurface),
        border = BorderStroke(1.dp, if (canClaim) SupplyGold else BunkerBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = WarmBone,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${progress.coerceAtMost(target)}/$target",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (progress >= target) MossSage else SupplyGold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (claimed) MossSage else SupplyGold,
                trackColor = BunkerObsidian
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = rewardLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onClaim,
                    enabled = !isBusy && canClaim,
                    modifier = Modifier
                        .height(36.dp)
                        .testTag(testTag),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SupplyGold,
                        contentColor = BunkerObsidian
                    )
                ) {
                    Text(
                        text = if (claimed) "CLAIMED" else "CLAIM",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}
