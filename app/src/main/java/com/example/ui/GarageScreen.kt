package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CommanderState
import com.example.data.StructureType
import com.example.ui.theme.BunkerBorder
import com.example.ui.theme.BunkerObsidian
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.BunkerSurfaceElevated
import com.example.ui.theme.MossSage
import com.example.ui.theme.SupplyGold
import com.example.ui.theme.TriageCrimson
import com.example.ui.theme.WarmBone

@Composable
fun GarageScreen(
    state: CommanderState,
    isBusy: Boolean,
    onRestoreOrUpgrade: (StructureType) -> Unit,
    onTreatPatient: () -> Unit,
    onAdmitSurvivor: () -> Unit,
    onSynthesizeMedicine: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BunkerObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            GarageHeroBanner(
                state = state,
                modifier = Modifier.widthIn(max = 680.dp)
            )
        }

        item {
            MedicalTriageBayCard(
                state = state,
                isBusy = isBusy,
                onTreatPatient = onTreatPatient,
                onAdmitSurvivor = onAdmitSurvivor,
                modifier = Modifier.widthIn(max = 680.dp)
            )
        }

        if (state.researchLabRestored) {
            item {
                ResearchLabSynthesisCard(
                    state = state,
                    isBusy = isBusy,
                    onSynthesizeMedicine = onSynthesizeMedicine,
                    modifier = Modifier.widthIn(max = 680.dp)
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "COMPOUND STRUCTURES",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SupplyGold
                )
            }
        }

        items(StructureType.entries) { structure ->
            StructureUpgradeCard(
                structure = structure,
                state = state,
                isBusy = isBusy,
                onRestoreOrUpgrade = { onRestoreOrUpgrade(structure) },
                modifier = Modifier.widthIn(max = 680.dp)
            )
        }
    }
}

@Composable
private fun GarageHeroBanner(
    state: CommanderState,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BunkerBorder),
        colors = CardDefaults.cardColors(containerColor = BunkerSurface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_garage_interior),
                contentDescription = "Garage HQ and triage bay interior",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                BunkerObsidian.copy(alpha = 0.88f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = "GARAGE HQ · INTERIOR BAY",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SupplyGold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (state.medicalCenterRestored) {
                        "Medical Center active — nurses and Dr. Emily are treating admitted survivors."
                    } else {
                        "Patients are admitted here. Restore the Medical Center to begin treatment."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmBone
                )
            }
        }
    }
}

@Composable
private fun MedicalTriageBayCard(
    state: CommanderState,
    isBusy: Boolean,
    onTreatPatient: () -> Unit,
    onAdmitSurvivor: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BunkerSurface),
        border = BorderStroke(
            1.dp,
            if (state.medicalCenterRestored) MossSage else TriageCrimson.copy(alpha = 0.7f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocalHospital,
                        contentDescription = null,
                        tint = TriageCrimson,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "PATIENT TRIAGE BEDS",
                        style = MaterialTheme.typography.titleLarge,
                        color = WarmBone
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BunkerObsidian,
                    border = BorderStroke(1.dp, BunkerBorder)
                ) {
                    Text(
                        text = "${state.patientsWaiting} WAITING",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.patientsWaiting > 0L) SupplyGold else MossSage,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Visual bed occupancy strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (bed in 1..6) {
                    val occupied = bed <= state.patientsWaiting
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (occupied) TriageCrimson else BunkerSurfaceElevated
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (state.medicalCenterRestored) {
                    "Cost per patient: 1 Medicine & 2 Water · Reward: +${15L + (state.medicalCenterLevel - 1L) * 5L} Coins"
                } else {
                    "Medical Center offline. Restore Medical Center below to unlock treatment."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onTreatPatient,
                    enabled = !isBusy && state.medicalCenterRestored && state.patientsWaiting > 0L,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("treat_patient_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MossSage,
                        contentColor = BunkerObsidian
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.MedicalServices,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "TREAT PATIENT",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onAdmitSurvivor,
                    enabled = !isBusy && state.patientsWaiting < 6L,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admit_survivor_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SupplyGold)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PersonAdd,
                        contentDescription = "Admit survivor",
                        tint = SupplyGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ADMIT (-4 FOOD)",
                        style = MaterialTheme.typography.labelLarge,
                        color = SupplyGold
                    )
                }
            }
        }
    }
}

@Composable
private fun ResearchLabSynthesisCard(
    state: CommanderState,
    isBusy: Boolean,
    onSynthesizeMedicine: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BunkerSurfaceElevated),
        border = BorderStroke(1.dp, MossSage.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "LAB SYNTHESIS · LV.${state.researchLabLevel}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MossSage
                )
                Text(
                    text = "Convert 15 Wood + 10 Water -> +${3L + state.researchLabLevel} Medicine",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Button(
                onClick = onSynthesizeMedicine,
                enabled = !isBusy,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("synthesize_medicine_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SupplyGold,
                    contentColor = BunkerObsidian
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("CRAFT MEDS", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun StructureUpgradeCard(
    structure: StructureType,
    state: CommanderState,
    isBusy: Boolean,
    onRestoreOrUpgrade: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (isRestored, level, icon) = when (structure) {
        StructureType.GARAGE -> Triple(state.garageRestored, state.garageLevel, Icons.Filled.Build)
        StructureType.MEDICAL_CENTER -> Triple(state.medicalCenterRestored, state.medicalCenterLevel, Icons.Filled.LocalHospital)
        StructureType.TRAINING_GROUND -> Triple(state.trainingGroundRestored, state.trainingGroundLevel, Icons.Filled.FitnessCenter)
        StructureType.RESEARCH_LAB -> Triple(state.researchLabRestored, state.researchLabLevel, Icons.Filled.Science)
    }

    val multiplier = if (!isRestored) 1L else level
    val woodCost = structure.woodCost * multiplier
    val metalCost = structure.metalCost * multiplier
    val canAfford = state.wood >= woodCost && state.metal >= metalCost

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BunkerSurface),
        border = BorderStroke(1.dp, if (isRestored) MossSage.copy(alpha = 0.55f) else BunkerBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isRestored) MossSage.copy(alpha = 0.16f) else BunkerObsidian,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isRestored) MossSage else SupplyGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = structure.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = WarmBone
                        )
                        Text(
                            text = if (isRestored) "OPERATIONAL · LV.$level" else "RUINED · NEEDS RESTORATION",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isRestored) MossSage else SupplyGold
                        )
                    }
                }

                if (isRestored) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Restored",
                        tint = MossSage,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = structure.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cost: $woodCost Wood · $metalCost Metal",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (canAfford) SupplyGold else TriageCrimson
                )

                Button(
                    onClick = onRestoreOrUpgrade,
                    enabled = !isBusy && canAfford && level < 20L,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("structure_action_${structure.name.lowercase()}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRestored) MossSage else SupplyGold,
                        contentColor = BunkerObsidian
                    )
                ) {
                    Text(
                        text = if (!isRestored) "RESTORE" else "UPGRADE LV.${level + 1L}",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
