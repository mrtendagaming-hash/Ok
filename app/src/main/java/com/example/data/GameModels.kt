package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CommanderState(
    val userId: String = "",
    val commanderName: String = "Dr. Emily",
    val wood: Long = 120L,
    val metal: Long = 90L,
    val food: Long = 75L,
    val water: Long = 60L,
    val medicine: Long = 12L,
    val coins: Long = 40L,
    val cards: Long = 2L,
    val spinCount: Long = 0L,
    val garageRestored: Boolean = false,
    val medicalCenterRestored: Boolean = false,
    val trainingGroundRestored: Boolean = false,
    val researchLabRestored: Boolean = false,
    val garageLevel: Long = 1L,
    val medicalCenterLevel: Long = 1L,
    val trainingGroundLevel: Long = 1L,
    val researchLabLevel: Long = 1L,
    val survivorsRescuedDaily: Long = 0L,
    val woodCollectedDaily: Long = 0L,
    val patientsTreatedDaily: Long = 0L,
    val bossesDefeatedWeekly: Long = 0L,
    val buildingsUpgradedWeekly: Long = 0L,
    val survivorsRescuedWeekly: Long = 0L,
    val dailyRescueClaimed: Boolean = false,
    val dailyWoodClaimed: Boolean = false,
    val dailyTreatClaimed: Boolean = false,
    val weeklyBossClaimed: Boolean = false,
    val weeklyUpgradeClaimed: Boolean = false,
    val weeklyRescueClaimed: Boolean = false,
    val dailyPackClaimedDate: String = "",
    val patientsWaiting: Long = 2L,
    val playerX: Double = 0.0,
    val playerZ: Double = 2.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HeroRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val heroKey: String = "",
    val name: String = "",
    val rarity: String = "N",
    val role: String = "",
    val attack: Long = 0L,
    val defense: Long = 0L,
    val hp: Long = 100L,
    val level: Long = 1L,
    val copies: Long = 1L,
    val skill: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FieldLogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "SUPPLY",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class HeroRarity(val label: String, val sortRank: Int) {
    UR("UR", 5),
    SSR("SSR", 4),
    SR("SR", 3),
    R("R", 2),
    N("N", 1);

    companion object {
        fun safeFrom(raw: String): HeroRarity =
            entries.firstOrNull { it.name == raw } ?: N
    }
}

data class HeroTemplate(
    val heroKey: String,
    val name: String,
    val rarity: HeroRarity,
    val role: String,
    val attack: Long,
    val defense: Long,
    val hp: Long,
    val skill: String,
    val bio: String
)

object HeroCatalog {
    val starterHero = HeroTemplate(
        heroKey = "dr_emily",
        name = "Dr. Emily",
        rarity = HeroRarity.SR,
        role = "Medic",
        attack = 120L,
        defense = 260L,
        hp = 1800L,
        skill = "Field Treatment",
        bio = "Lead trauma physician holding the Garage compound together with tireless triage."
    )

    val recruitPool: List<HeroTemplate> = listOf(
        HeroTemplate(
            heroKey = "captain_alex",
            name = "Captain Alex",
            rarity = HeroRarity.SSR,
            role = "Commander",
            attack = 850L,
            defense = 720L,
            hp = 5200L,
            skill = "Rallying Orders",
            bio = "Former garrison officer who coordinates perimeter defense and supply convoys."
        ),
        HeroTemplate(
            heroKey = "sophia",
            name = "Sophia",
            rarity = HeroRarity.SR,
            role = "Sniper",
            attack = 620L,
            defense = 330L,
            hp = 3100L,
            skill = "Deadeye Shot",
            bio = "Long-range overwatch specialist clearing rooftop ambushers around Old Clinic."
        ),
        HeroTemplate(
            heroKey = "ryan",
            name = "Ryan",
            rarity = HeroRarity.SR,
            role = "Engineer",
            attack = 390L,
            defense = 610L,
            hp = 4200L,
            skill = "Rapid Repairs",
            bio = "Keeps armored rigs running and reinforces bunker bulkheads under fire."
        ),
        HeroTemplate(
            heroKey = "brutus",
            name = "Brutus",
            rarity = HeroRarity.UR,
            role = "Assault",
            attack = 1250L,
            defense = 980L,
            hp = 8500L,
            skill = "Wasteland Smash",
            bio = "Unstoppable heavy vanguard wielding salvaged steel plating into the infected zone."
        ),
        HeroTemplate(
            heroKey = "maya",
            name = "Maya",
            rarity = HeroRarity.R,
            role = "Scout",
            attack = 310L,
            defense = 270L,
            hp = 2300L,
            skill = "Quick Search",
            bio = "Swift urban runner who maps safe scavenging corridors through the Ruins."
        ),
        HeroTemplate(
            heroKey = "doc_miles",
            name = "Doc Miles",
            rarity = HeroRarity.N,
            role = "Medic",
            attack = 90L,
            defense = 160L,
            hp = 1300L,
            skill = "First Aid",
            bio = "Reliable triage aide trained in emergency field dressings and quarantine care."
        ),
        HeroTemplate(
            heroKey = "viktor",
            name = "Viktor",
            rarity = HeroRarity.SSR,
            role = "Defender",
            attack = 580L,
            defense = 1100L,
            hp = 7600L,
            skill = "Iron Wall",
            bio = "Riot-shield bulwark guarding the Garage gates against horde surges."
        ),
        HeroTemplate(
            heroKey = "rex",
            name = "Rex",
            rarity = HeroRarity.UR,
            role = "Tactical",
            attack = 1380L,
            defense = 800L,
            hp = 6900L,
            skill = "Shadow Strike",
            bio = "Silent recon operative eliminating mutated threats before alarms ever sound."
        )
    )
}

enum class StructureType(
    val title: String,
    val mapLabel: String,
    val description: String,
    val woodCost: Long,
    val metalCost: Long
) {
    GARAGE(
        title = "Garage HQ",
        mapLabel = "GARAGE HQ",
        description = "Armored command bays, supply depot, and patient intake console.",
        woodCost = 40L,
        metalCost = 30L
    ),
    MEDICAL_CENTER(
        title = "Medical Center",
        mapLabel = "MEDICAL",
        description = "Activates nurse triage and field treatment for admitted survivors.",
        woodCost = 35L,
        metalCost = 25L
    ),
    TRAINING_GROUND(
        title = "Training Ground",
        mapLabel = "TRAINING",
        description = "Drills squad members to raise collective attack and defense power.",
        woodCost = 45L,
        metalCost = 35L
    ),
    RESEARCH_LAB(
        title = "Research Lab",
        mapLabel = "RESEARCH",
        description = "Synthesizes emergency medicine and upgrades compound defense tech.",
        woodCost = 50L,
        metalCost = 40L
    )
}

enum class MapZoneKind {
    SCAVENGE,
    COMPOUND
}

data class MapZone(
    val id: String,
    val label: String,
    val x: Double,
    val z: Double,
    val width: Double,
    val depth: Double,
    val kind: MapZoneKind,
    val structureType: StructureType? = null,
    val subtitle: String
)

object CompoundMapCatalog {
    val zones: List<MapZone> = listOf(
        MapZone(
            id = "ruins",
            label = "RUINS",
            x = -10.0,
            z = -8.0,
            width = 5.0,
            depth = 5.0,
            kind = MapZoneKind.SCAVENGE,
            subtitle = "Salvage timber & scrap metal"
        ),
        MapZone(
            id = "old_clinic",
            label = "OLD CLINIC",
            x = 10.0,
            z = -9.0,
            width = 6.0,
            depth = 5.0,
            kind = MapZoneKind.SCAVENGE,
            subtitle = "Recover medicine & rescue survivors"
        ),
        MapZone(
            id = "warehouse",
            label = "WAREHOUSE",
            x = -10.0,
            z = 9.0,
            width = 6.0,
            depth = 5.0,
            kind = MapZoneKind.SCAVENGE,
            subtitle = "Gather rations & clean water"
        ),
        MapZone(
            id = "garage_hq",
            label = "GARAGE HQ",
            x = 0.0,
            z = 8.0,
            width = 10.0,
            depth = 7.0,
            kind = MapZoneKind.COMPOUND,
            structureType = StructureType.GARAGE,
            subtitle = "Main bunker compound & upgrade bay"
        ),
        MapZone(
            id = "medical",
            label = "MEDICAL",
            x = -8.0,
            z = 1.0,
            width = 4.5,
            depth = 4.0,
            kind = MapZoneKind.COMPOUND,
            structureType = StructureType.MEDICAL_CENTER,
            subtitle = "Triage ward & patient beds"
        ),
        MapZone(
            id = "training",
            label = "TRAINING",
            x = 8.0,
            z = 1.0,
            width = 4.5,
            depth = 4.0,
            kind = MapZoneKind.COMPOUND,
            structureType = StructureType.TRAINING_GROUND,
            subtitle = "Squad drills & combat readiness"
        ),
        MapZone(
            id = "research",
            label = "RESEARCH",
            x = 0.0,
            z = -9.0,
            width = 5.0,
            depth = 4.0,
            kind = MapZoneKind.COMPOUND,
            structureType = StructureType.RESEARCH_LAB,
            subtitle = "Medicine synthesis & field tech"
        )
    )

    val rubbleProps: List<Pair<Double, Double>> = listOf(
        -3.0 to -5.0,
        4.0 to -5.0,
        -13.0 to 3.0,
        13.0 to 7.0
    )
}

data class ZombieThreat(
    val id: String,
    val label: String,
    val baseX: Double,
    val baseZ: Double,
    val powerReq: Long,
    val isBoss: Boolean
)

data class RecruitOutcome(
    val spinNumber: Long,
    val rewardSummary: String,
    val guaranteedHero: HeroTemplate?,
    val isNewHero: Boolean
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
