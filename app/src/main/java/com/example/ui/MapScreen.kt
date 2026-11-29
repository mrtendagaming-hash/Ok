package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CommanderState
import com.example.data.CompoundMapCatalog
import com.example.data.MapZone
import com.example.data.MapZoneKind
import com.example.data.StructureType
import com.example.data.ZombieThreat
import com.example.ui.theme.BunkerBorder
import com.example.ui.theme.BunkerObsidian
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.MossSage
import com.example.ui.theme.SupplyGold
import com.example.ui.theme.TriageCrimson
import com.example.ui.theme.WarmBone
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun MapScreen(
    state: CommanderState,
    motion: PlayerMotionState,
    zombies: List<ZombieThreat>,
    squadPower: Long,
    isBusy: Boolean,
    onDpadDirection: (Double, Double) -> Unit,
    onWalkToWorld: (Double, Double) -> Unit,
    onScavengeZone: (MapZone) -> Unit,
    onEngageZombie: (ZombieThreat) -> Unit,
    onGoToGarage: () -> Unit,
    nearestZone: MapZone?,
    nearestZombie: ZombieThreat?,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BunkerObsidian)
    ) {
        // Full-bleed interactive tactical compound canvas (34x34 world matching Godot prototype)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("compound_map_canvas")
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val worldSpan = 34f
                        val scale = min(size.width.toFloat(), size.height.toFloat()) / worldSpan
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val worldX = ((offset.x - cx) / scale).toDouble()
                        val worldZ = ((offset.y - cy) / scale).toDouble()
                        onWalkToWorld(worldX, worldZ)
                    }
                }
        ) {
            drawCompoundWorld(
                state = state,
                motion = motion,
                zombies = zombies,
                textMeasurer = textMeasurer
            )
        }

        // Top tactical coordinates & squad power pill
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BunkerSurface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, BunkerBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Explore,
                        contentDescription = null,
                        tint = SupplyGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "POS %.1f, %.1f".format(motion.x, motion.z),
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmBone
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BunkerSurface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, MossSage.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = MossSage,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "SQUAD PWR $squadPower",
                        style = MaterialTheme.typography.labelSmall,
                        color = MossSage
                    )
                }
            }
        }

        // Bottom HUD: D-Pad on left + Contextual Proximity Action Card on right
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            TacticalDpad(
                onDirectionChanged = onDpadDirection,
                modifier = Modifier.testTag("map_dpad")
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End
            ) {
                AnimatedVisibility(
                    visible = nearestZombie != null || nearestZone != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    when {
                        nearestZombie != null -> {
                            ZombieEncounterCard(
                                threat = nearestZombie,
                                squadPower = squadPower,
                                isBusy = isBusy,
                                onEngage = { onEngageZombie(nearestZombie) }
                            )
                        }
                        nearestZone != null -> {
                            ZoneActionCard(
                                zone = nearestZone,
                                state = state,
                                isBusy = isBusy,
                                onScavenge = { onScavengeZone(nearestZone) },
                                onManageGarage = onGoToGarage
                            )
                        }
                    }
                }

                if (nearestZombie == null && nearestZone == null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BunkerSurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, BunkerBorder)
                    ) {
                        Text(
                            text = "Tap map or hold D-Pad to move Dr. Emily to Ruins, Old Clinic, Warehouse, or Compound Bays.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TacticalDpad(
    onDirectionChanged: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(BunkerSurface.copy(alpha = 0.86f))
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        DpadHoldButton(
            icon = Icons.Filled.KeyboardArrowUp,
            description = "Move north",
            testTag = "dpad_up",
            onPressChange = { pressed ->
                onDirectionChanged(0.0, if (pressed) -1.0 else 0.0)
            }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            DpadHoldButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                description = "Move west",
                testTag = "dpad_left",
                onPressChange = { pressed ->
                    onDirectionChanged(if (pressed) -1.0 else 0.0, 0.0)
                }
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(BunkerObsidian.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "MOVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = SupplyGold
                )
            }
            DpadHoldButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                description = "Move east",
                testTag = "dpad_right",
                onPressChange = { pressed ->
                    onDirectionChanged(if (pressed) 1.0 else 0.0, 0.0)
                }
            )
        }
        DpadHoldButton(
            icon = Icons.Filled.KeyboardArrowDown,
            description = "Move south",
            testTag = "dpad_down",
            onPressChange = { pressed ->
                onDirectionChanged(0.0, if (pressed) 1.0 else 0.0)
            }
        )
    }
}

@Composable
private fun DpadHoldButton(
    icon: ImageVector,
    description: String,
    testTag: String,
    onPressChange: (Boolean) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isPressed) {
        onPressChange(isPressed)
    }

    Surface(
        onClick = {},
        interactionSource = interactionSource,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = if (isPressed) SupplyGold else BunkerObsidian.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, if (isPressed) SupplyGold else BunkerBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = if (isPressed) BunkerObsidian else WarmBone,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun ZoneActionCard(
    zone: MapZone,
    state: CommanderState,
    isBusy: Boolean,
    onScavenge: () -> Unit,
    onManageGarage: () -> Unit
) {
    val restored = when (zone.structureType) {
        StructureType.GARAGE -> state.garageRestored
        StructureType.MEDICAL_CENTER -> state.medicalCenterRestored
        StructureType.TRAINING_GROUND -> state.trainingGroundRestored
        StructureType.RESEARCH_LAB -> state.researchLabRestored
        null -> false
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BunkerSurface.copy(alpha = 0.95f)),
        border = BorderStroke(1.dp, if (zone.kind == MapZoneKind.SCAVENGE) SupplyGold else MossSage)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (zone.kind == MapZoneKind.SCAVENGE) Icons.Filled.Search else Icons.Filled.Build,
                    contentDescription = null,
                    tint = if (zone.kind == MapZoneKind.SCAVENGE) SupplyGold else MossSage,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = zone.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = SupplyGold
                )
            }
            Text(
                text = zone.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (zone.kind == MapZoneKind.SCAVENGE) {
                Button(
                    onClick = onScavenge,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("scavenge_zone_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SupplyGold,
                        contentColor = BunkerObsidian
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "SCAVENGE SUPPLIES",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                Button(
                    onClick = onManageGarage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("enter_compound_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MossSage,
                        contentColor = BunkerObsidian
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (restored) "OPEN IN GARAGE" else "RESTORE IN GARAGE",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ZombieEncounterCard(
    threat: ZombieThreat,
    squadPower: Long,
    isBusy: Boolean,
    onEngage: () -> Unit
) {
    val canWin = squadPower >= threat.powerReq
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BunkerSurface.copy(alpha = 0.96f)),
        border = BorderStroke(1.dp, TriageCrimson)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.LocalHospital,
                    contentDescription = null,
                    tint = TriageCrimson,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = threat.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = TriageCrimson
                )
            }
            Text(
                text = "Required Squad Power: ${threat.powerReq} (Yours: $squadPower)",
                style = MaterialTheme.typography.bodySmall,
                color = if (canWin) MossSage else Color(0xFFFFB4B0)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onEngage,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("engage_zombie_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TriageCrimson,
                    contentColor = WarmBone
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = if (canWin) "DISPATCH THREAT" else "RECRUIT / TRAIN MORE",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

private fun DrawScope.drawCompoundWorld(
    state: CommanderState,
    motion: PlayerMotionState,
    zombies: List<ZombieThreat>,
    textMeasurer: TextMeasurer
) {
    val worldSpan = 34f
    val scale = min(size.width, size.height) / worldSpan
    val cx = size.width / 2f
    val cy = size.height / 2f

    fun toScreen(wx: Double, wz: Double): Offset =
        Offset(cx + (wx.toFloat() * scale), cy + (wz.toFloat() * scale))

    // Terrain base matching Godot #536c4e
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF4F674A), Color(0xFF334736), Color(0xFF1D2921)),
            center = Offset(cx, cy),
            radius = size.maxDimension * 0.72f
        )
    )

    // Subtle tactical grid
    val gridColor = Color(0xFF8DB580).copy(alpha = 0.08f)
    for (g in -16..16 step 4) {
        val p1 = toScreen(g.toDouble(), -17.0)
        val p2 = toScreen(g.toDouble(), 17.0)
        drawLine(gridColor, p1, p2, strokeWidth = 1f)
        val h1 = toScreen(-17.0, g.toDouble())
        val h2 = toScreen(17.0, g.toDouble())
        drawLine(gridColor, h1, h2, strokeWidth = 1f)
    }

    // Cross-roads matching Godot #82775f
    val roadColor = Color(0xFF7C715B)
    val roadBorder = Color(0xFF5D5443)
    val nsRoadTopLeft = toScreen(-2.5, -17.0)
    drawRect(
        color = roadColor,
        topLeft = nsRoadTopLeft,
        size = Size(5f * scale, 34f * scale)
    )
    drawRect(
        color = roadBorder,
        topLeft = nsRoadTopLeft,
        size = Size(5f * scale, 34f * scale),
        style = Stroke(width = 2f)
    )
    val ewRoadTopLeft = toScreen(-17.0, -2.0)
    drawRect(
        color = roadColor,
        topLeft = ewRoadTopLeft,
        size = Size(34f * scale, 4f * scale)
    )

    // Rubble props matching Godot
    CompoundMapCatalog.rubbleProps.forEach { (rx, rz) ->
        val pos = toScreen(rx, rz)
        drawRoundRect(
            color = Color(0xFF77776A),
            topLeft = Offset(pos.x - 0.6f * scale, pos.y - 0.4f * scale),
            size = Size(1.2f * scale, 0.8f * scale),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }

    // Zones & buildings with stylized 3D shadow extrusion
    CompoundMapCatalog.zones.forEach { zone ->
        val topLeft = toScreen(zone.x - zone.width / 2.0, zone.z - zone.depth / 2.0)
        val boxSize = Size((zone.width * scale).toFloat(), (zone.depth * scale).toFloat())
        val isRestored = when (zone.structureType) {
            StructureType.GARAGE -> state.garageRestored
            StructureType.MEDICAL_CENTER -> state.medicalCenterRestored
            StructureType.TRAINING_GROUND -> state.trainingGroundRestored
            StructureType.RESEARCH_LAB -> state.researchLabRestored
            null -> false
        }

        val fillColor = when (zone.id) {
            "ruins" -> Color(0xFF6B6D60)
            "old_clinic" -> Color(0xFF7B7668)
            "warehouse" -> Color(0xFF626857)
            "garage_hq" -> if (isRestored) Color(0xFF5D7660) else Color(0xFF525A4D)
            "medical" -> if (isRestored) Color(0xFFC4C7AC) else Color(0xFF919381)
            "training" -> if (isRestored) Color(0xFF5D8362) else Color(0xFF5E6B5B)
            else -> if (isRestored) Color(0xFF5A8076) else Color(0xFF576A63)
        }

        // Drop shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.42f),
            topLeft = Offset(topLeft.x + 6f, topLeft.y + 8f),
            size = boxSize,
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Building roof
        drawRoundRect(
            color = fillColor,
            topLeft = topLeft,
            size = boxSize,
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Highlight roof edge
        drawRoundRect(
            color = if (isRestored || zone.kind == MapZoneKind.SCAVENGE) SupplyGold.copy(alpha = 0.75f)
            else Color(0xFF9AA89B).copy(alpha = 0.55f),
            topLeft = topLeft,
            size = boxSize,
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(width = 2.5f)
        )

        // Label badge above building
        val labelResult = textMeasurer.measure(
            text = zone.label,
            style = TextStyle(
                color = Color(0xFFFFF2C6),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        )
        val centerPt = toScreen(zone.x, zone.z)
        drawRoundRect(
            color = BunkerObsidian.copy(alpha = 0.82f),
            topLeft = Offset(
                centerPt.x - labelResult.size.width / 2f - 6f,
                centerPt.y - labelResult.size.height / 2f - 3f
            ),
            size = Size(labelResult.size.width + 12f, labelResult.size.height + 6f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawText(
            textLayoutResult = labelResult,
            topLeft = Offset(
                centerPt.x - labelResult.size.width / 2f,
                centerPt.y - labelResult.size.height / 2f
            )
        )
    }

    // Zombie threats
    zombies.forEach { threat ->
        val zPos = toScreen(threat.baseX, threat.baseZ)
        val radius = if (threat.isBoss) 0.72f * scale else 0.55f * scale
        drawCircle(
            color = TriageCrimson.copy(alpha = 0.25f),
            radius = radius * 1.9f,
            center = zPos
        )
        drawCircle(
            color = Color(0xFF6B9A63),
            radius = radius,
            center = zPos
        )
        drawCircle(
            color = TriageCrimson,
            radius = radius,
            center = zPos,
            style = Stroke(width = 2.5f)
        )
        val zLabel = textMeasurer.measure(
            text = if (threat.isBoss) "BOSS" else "ZOMBIE",
            style = TextStyle(color = Color(0xFFFFD0CC), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        )
        drawText(
            textLayoutResult = zLabel,
            topLeft = Offset(zPos.x - zLabel.size.width / 2f, zPos.y - radius - zLabel.size.height - 4f)
        )
    }

    // Player Dr. Emily token + facing indicator + red medical cross
    val pPos = toScreen(motion.x, motion.z)
    val playerRadius = 0.62f * scale
    // Vision/proximity ring
    drawCircle(
        color = SupplyGold.copy(alpha = 0.16f),
        radius = 2.4f * scale,
        center = pPos
    )
    drawCircle(
        color = SupplyGold.copy(alpha = 0.45f),
        radius = 2.4f * scale,
        center = pPos,
        style = Stroke(width = 1.5f)
    )
    // Facing chevron
    val dirX = sin(motion.facingRadians.toDouble()).toFloat()
    val dirZ = cos(motion.facingRadians.toDouble()).toFloat()
    drawCircle(
        color = SupplyGold,
        radius = 4.5f,
        center = Offset(pPos.x + dirX * (playerRadius + 7f), pPos.y + dirZ * (playerRadius + 7f))
    )
    // Coat & head
    drawCircle(
        color = Color(0xFFE8E6D8),
        radius = playerRadius,
        center = pPos
    )
    drawCircle(
        color = BunkerObsidian,
        radius = playerRadius,
        center = pPos,
        style = Stroke(width = 2.5f)
    )
    // Medical cross (+)
    val crossHalf = playerRadius * 0.48f
    drawLine(
        color = TriageCrimson,
        start = Offset(pPos.x - crossHalf, pPos.y),
        end = Offset(pPos.x + crossHalf, pPos.y),
        strokeWidth = 5f
    )
    drawLine(
        color = TriageCrimson,
        start = Offset(pPos.x, pPos.y - crossHalf),
        end = Offset(pPos.x, pPos.y + crossHalf),
        strokeWidth = 5f
    )
    val pLabel = textMeasurer.measure(
        text = "DR. EMILY",
        style = TextStyle(color = SupplyGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    )
    drawText(
        textLayoutResult = pLabel,
        topLeft = Offset(pPos.x - pLabel.size.width / 2f, pPos.y + playerRadius + 4f)
    )
}
