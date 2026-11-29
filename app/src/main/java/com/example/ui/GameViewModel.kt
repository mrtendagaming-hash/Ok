package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CommanderState
import com.example.data.CompoundMapCatalog
import com.example.data.FieldLogEntry
import com.example.data.GameRepository
import com.example.data.HeroRecord
import com.example.data.MapZone
import com.example.data.RecruitOutcome
import com.example.data.StructureType
import com.example.data.UiState
import com.example.data.ZombieThreat
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.random.Random

enum class MainTab(val title: String) {
    MAP("MAP"),
    GARAGE("GARAGE"),
    HEROES("HEROES")
}

data class PlayerMotionState(
    val x: Double = 0.0,
    val z: Double = 2.0,
    val facingRadians: Float = 0f,
    val isMoving: Boolean = false
)

class GameViewModel(
    private val repository: GameRepository,
    private val currentUserId: String,
    private val displayName: String?
) : ViewModel() {

    val commanderState: StateFlow<UiState<CommanderState>> =
        repository.observeCommanderState(currentUserId)
            .map<CommanderState?, UiState<CommanderState>> { state ->
                if (state == null) {
                    UiState.Loading
                } else {
                    UiState.Success(state)
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing commander state", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to sync compound state"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val heroesState: StateFlow<List<HeroRecord>> =
        repository.observeHeroes(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing heroes", firestoreError ?: error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val logsState: StateFlow<List<FieldLogEntry>> =
        repository.observeLogs(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing logs", firestoreError ?: error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    private val _selectedTab = MutableStateFlow(MainTab.MAP)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _playerMotion = MutableStateFlow(PlayerMotionState())
    val playerMotion: StateFlow<PlayerMotionState> = _playerMotion.asStateFlow()

    private val _zombies = MutableStateFlow(initialZombies())
    val zombies: StateFlow<List<ZombieThreat>> = _zombies.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _latestRecruitOutcome = MutableStateFlow<RecruitOutcome?>(null)
    val latestRecruitOutcome: StateFlow<RecruitOutcome?> = _latestRecruitOutcome.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var dpadX = 0.0
    private var dpadZ = 0.0
    private var tapTarget: Pair<Double, Double>? = null
    private var hasSeededPositionFromCloud = false

    init {
        viewModelScope.launch {
            val initResult = repository.ensureInitialized(currentUserId, displayName)
            if (initResult.isFailure) {
                emitToast(initResult.exceptionOrNull()?.localizedMessage ?: "Failed to initialize compound.")
            }
        }

        // Seed local position from Firestore once loaded
        viewModelScope.launch {
            commanderState.collect { ui ->
                if (ui is UiState.Success && !hasSeededPositionFromCloud) {
                    hasSeededPositionFromCloud = true
                    _playerMotion.value = _playerMotion.value.copy(
                        x = ui.data.playerX,
                        z = ui.data.playerZ
                    )
                }
            }
        }

        // 50Hz smooth movement loop matching Godot's move_speed = 4.2
        viewModelScope.launch {
            var wasMoving = false
            var syncAccumulatorMs = 0L
            val tickMs = 20L
            val dt = tickMs / 1000.0
            val moveSpeed = 4.2

            while (isActive) {
                delay(tickMs)
                if (_selectedTab.value != MainTab.MAP) {
                    if (wasMoving) {
                        wasMoving = false
                        persistPosition(_playerMotion.value.x, _playerMotion.value.z)
                    }
                    continue
                }

                var vx = dpadX
                var vz = dpadZ

                val target = tapTarget
                if (vx == 0.0 && vz == 0.0 && target != null) {
                    val dx = target.first - _playerMotion.value.x
                    val dz = target.second - _playerMotion.value.z
                    val dist = hypot(dx, dz)
                    if (dist < 0.28) {
                        tapTarget = null
                    } else {
                        vx = dx / dist
                        vz = dz / dist
                    }
                } else if (vx != 0.0 || vz != 0.0) {
                    tapTarget = null
                }

                val len = hypot(vx, vz)
                if (len > 0.01) {
                    val nx = vx / len
                    val nz = vz / len
                    val nextX = (_playerMotion.value.x + nx * moveSpeed * dt).coerceIn(-15.5, 15.5)
                    val nextZ = (_playerMotion.value.z + nz * moveSpeed * dt).coerceIn(-15.5, 15.5)
                    val angle = atan2(nx.toFloat(), nz.toFloat())
                    _playerMotion.value = PlayerMotionState(
                        x = nextX,
                        z = nextZ,
                        facingRadians = angle,
                        isMoving = true
                    )
                    wasMoving = true
                    syncAccumulatorMs += tickMs
                    if (syncAccumulatorMs >= 1500L) {
                        syncAccumulatorMs = 0L
                        persistPosition(nextX, nextZ)
                    }
                } else if (wasMoving) {
                    wasMoving = false
                    syncAccumulatorMs = 0L
                    _playerMotion.value = _playerMotion.value.copy(isMoving = false)
                    persistPosition(_playerMotion.value.x, _playerMotion.value.z)
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
        if (tab != MainTab.MAP) {
            dpadX = 0.0
            dpadZ = 0.0
            tapTarget = null
        }
    }

    fun setDpadDirection(dx: Double, dz: Double) {
        dpadX = dx
        dpadZ = dz
    }

    fun walkToward(worldX: Double, worldZ: Double) {
        tapTarget = worldX.coerceIn(-15.5, 15.5) to worldZ.coerceIn(-15.5, 15.5)
    }

    private fun persistPosition(x: Double, z: Double) {
        viewModelScope.launch {
            repository.updatePlayerPosition(currentUserId, x, z)
        }
    }

    fun nearestZone(x: Double, z: Double): MapZone? {
        return CompoundMapCatalog.zones
            .map { it to hypot(it.x - x, it.z - z) }
            .filter { (zone, dist) -> dist <= (maxOf(zone.width, zone.depth) * 0.55 + 1.8) }
            .minByOrNull { it.second }
            ?.first
    }

    fun nearestZombie(x: Double, z: Double): ZombieThreat? {
        return _zombies.value
            .map { it to hypot(it.baseX - x, it.baseZ - z) }
            .filter { (_, dist) -> dist <= 3.6 }
            .minByOrNull { it.second }
            ?.first
    }

    fun scavengeZone(zone: MapZone) {
        val state = currentStateOrNull() ?: return
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val garageBonus = if (state.garageRestored) (state.garageLevel - 1L) * 4L + 8L else 0L
            val updates = mutableMapOf<String, Any>()
            val rewardDesc: String
            var rescued = false

            when (zone.id) {
                "ruins" -> {
                    val woodGain = 18L + garageBonus
                    val metalGain = 10L + garageBonus / 2L
                    updates["wood"] = (state.wood + woodGain).coerceAtMost(1000000L)
                    updates["metal"] = (state.metal + metalGain).coerceAtMost(1000000L)
                    updates["woodCollectedDaily"] = (state.woodCollectedDaily + woodGain).coerceAtMost(100000L)
                    rewardDesc = "+$woodGain Wood, +$metalGain Metal"
                }
                "old_clinic" -> {
                    val medGain = 3L + (if (state.researchLabRestored) 2L else 0L)
                    val waterGain = 10L
                    updates["medicine"] = (state.medicine + medGain).coerceAtMost(1000000L)
                    updates["water"] = (state.water + waterGain).coerceAtMost(1000000L)
                    if (state.patientsWaiting < 10L) {
                        rescued = true
                        updates["patientsWaiting"] = (state.patientsWaiting + 1L).coerceAtMost(10L)
                        updates["survivorsRescuedDaily"] = (state.survivorsRescuedDaily + 1L).coerceAtMost(1000L)
                        updates["survivorsRescuedWeekly"] = (state.survivorsRescuedWeekly + 1L).coerceAtMost(10000L)
                    }
                    rewardDesc = if (rescued) "+$medGain Medicine, +$waterGain Water & Rescued 1 Survivor"
                    else "+$medGain Medicine, +$waterGain Water"
                }
                else -> {
                    val foodGain = 16L + garageBonus / 2L
                    val waterGain = 14L + garageBonus / 2L
                    val woodGain = 8L
                    updates["food"] = (state.food + foodGain).coerceAtMost(1000000L)
                    updates["water"] = (state.water + waterGain).coerceAtMost(1000000L)
                    updates["wood"] = (state.wood + woodGain).coerceAtMost(1000000L)
                    updates["woodCollectedDaily"] = (state.woodCollectedDaily + woodGain).coerceAtMost(100000L)
                    rewardDesc = "+$foodGain Food, +$waterGain Water, +$woodGain Wood"
                }
            }

            val res = repository.applyStateUpdate(
                userId = currentUserId,
                fields = updates,
                logCategory = "SCAVENGE",
                logMessage = "${zone.label}: Scavenged $rewardDesc."
            )
            _isBusy.value = false
            if (res.isSuccess) {
                emitToast("${zone.label}: $rewardDesc")
            } else {
                emitToast(res.exceptionOrNull()?.localizedMessage ?: "Scavenge failed.")
            }
        }
    }

    fun engageZombie(threat: ZombieThreat) {
        val state = currentStateOrNull() ?: return
        if (_isBusy.value) return
        val squadPower = calculateSquadPower(state, heroesState.value)

        if (squadPower < threat.powerReq) {
            emitToast("Squad Power ($squadPower) too low! Need ${threat.powerReq} — recruit or upgrade Training Ground.")
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            val coinGain = if (threat.isBoss) 30L else 15L
            val cardGain = if (threat.isBoss || Random.nextInt(100) < 35) 1L else 0L
            val updates = mutableMapOf<String, Any>(
                "coins" to (state.coins + coinGain).coerceAtMost(1000000L),
                "cards" to (state.cards + cardGain).coerceAtMost(100000L)
            )
            if (threat.isBoss) {
                updates["bossesDefeatedWeekly"] = (state.bossesDefeatedWeekly + 1L).coerceAtMost(1000L)
            } else {
                // Also count cleared threats toward weekly combat if bossesDefeatedWeekly < 5
                updates["bossesDefeatedWeekly"] = (state.bossesDefeatedWeekly + 1L).coerceAtMost(1000L)
            }

            val rewardSummary = if (cardGain > 0L) "+$coinGain Coins & +1 Recruitment Card" else "+$coinGain Coins"
            val res = repository.applyStateUpdate(
                userId = currentUserId,
                fields = updates,
                logCategory = "COMBAT",
                logMessage = "Defeated ${threat.label}: $rewardSummary."
            )
            _isBusy.value = false
            if (res.isSuccess) {
                emitToast("Defeated ${threat.label}: $rewardSummary!")
                respawnZombieLater(threat)
            } else {
                emitToast(res.exceptionOrNull()?.localizedMessage ?: "Combat update failed.")
            }
        }
    }

    private fun respawnZombieLater(cleared: ZombieThreat) {
        _zombies.value = _zombies.value.filterNot { it.id == cleared.id }
        viewModelScope.launch {
            delay(8000L)
            val jitterX = Random.nextDouble(-2.5, 2.5)
            val jitterZ = Random.nextDouble(-2.5, 2.5)
            val respawned = cleared.copy(
                id = "${cleared.id}_${System.currentTimeMillis() % 10000}",
                baseX = (cleared.baseX + jitterX).coerceIn(-14.0, 14.0),
                baseZ = (cleared.baseZ + jitterZ).coerceIn(-14.0, 14.0)
            )
            _zombies.value = _zombies.value + respawned
        }
    }

    fun restoreOrUpgradeStructure(structure: StructureType) {
        val state = currentStateOrNull() ?: return
        if (_isBusy.value) return

        val (isRestored, level) = when (structure) {
            StructureType.GARAGE -> state.garageRestored to state.garageLevel
            StructureType.MEDICAL_CENTER -> state.medicalCenterRestored to state.medicalCenterLevel
            StructureType.TRAINING_GROUND -> state.trainingGroundRestored to state.trainingGroundLevel
            StructureType.RESEARCH_LAB -> state.researchLabRestored to state.researchLabLevel
        }

        if (isRestored && level >= 20L) {
            emitToast("${structure.title} is already at max level (Lv.20).")
            return
        }

        val multiplier = if (!isRestored) 1L else level
        val woodCost = structure.woodCost * multiplier
        val metalCost = structure.metalCost * multiplier

        if (state.wood < woodCost || state.metal < metalCost) {
            emitToast("Need $woodCost Wood and $metalCost Metal to ${if (isRestored) "upgrade" else "restore"} ${structure.title}.")
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            val updates = mutableMapOf<String, Any>(
                "wood" to (state.wood - woodCost).coerceAtLeast(0L),
                "metal" to (state.metal - metalCost).coerceAtLeast(0L),
                "buildingsUpgradedWeekly" to (state.buildingsUpgradedWeekly + 1L).coerceAtMost(1000L)
            )
            val actionLabel: String
            when (structure) {
                StructureType.GARAGE -> {
                    if (!isRestored) {
                        updates["garageRestored"] = true
                        actionLabel = "Restored Garage HQ"
                    } else {
                        updates["garageLevel"] = level + 1L
                        actionLabel = "Upgraded Garage HQ to Lv.${level + 1L}"
                    }
                }
                StructureType.MEDICAL_CENTER -> {
                    if (!isRestored) {
                        updates["medicalCenterRestored"] = true
                        actionLabel = "Restored Medical Center — patient treatment active"
                    } else {
                        updates["medicalCenterLevel"] = level + 1L
                        actionLabel = "Upgraded Medical Center to Lv.${level + 1L}"
                    }
                }
                StructureType.TRAINING_GROUND -> {
                    if (!isRestored) {
                        updates["trainingGroundRestored"] = true
                        actionLabel = "Restored Training Ground"
                    } else {
                        updates["trainingGroundLevel"] = level + 1L
                        actionLabel = "Upgraded Training Ground to Lv.${level + 1L}"
                    }
                }
                StructureType.RESEARCH_LAB -> {
                    if (!isRestored) {
                        updates["researchLabRestored"] = true
                        actionLabel = "Restored Research Lab"
                    } else {
                        updates["researchLabLevel"] = level + 1L
                        actionLabel = "Upgraded Research Lab to Lv.${level + 1L}"
                    }
                }
            }

            val res = repository.applyStateUpdate(
                userId = currentUserId,
                fields = updates,
                logCategory = "BUILD",
                logMessage = "$actionLabel (-$woodCost Wood, -$metalCost Metal)."
            )
            _isBusy.value = false
            if (res.isSuccess) {
                emitToast(actionLabel)
            } else {
                emitToast(res.exceptionOrNull()?.localizedMessage ?: "Structure update failed.")
            }
        }
    }

    fun treatPatient() {
        val state = currentStateOrNull() ?: return
        if (_isBusy.value) return
        if (!state.medicalCenterRestored) {
            emitToast("Restore Medical Center first to begin patient treatment.")
            return
        }
        if (state.patientsWaiting <= 0L) {
            emitToast("No patients waiting. Rescue survivors from the Old Clinic or admit patrols.")
            return
        }
        if (state.medicine < 1L || state.water < 2L) {
            emitToast("Need 1 Medicine and 2 Water to treat a patient.")
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            val coinBonus = 15L + (state.medicalCenterLevel - 1L) * 5L
            val updates = mapOf<String, Any>(
                "medicine" to (state.medicine - 1L).coerceAtLeast(0L),
                "water" to (state.water - 2L).coerceAtLeast(0L),
                "coins" to (state.coins + coinBonus).coerceAtMost(1000000L),
                "patientsWaiting" to (state.patientsWaiting - 1L).coerceAtLeast(0L),
                "patientsTreatedDaily" to (state.patientsTreatedDaily + 1L).coerceAtMost(1000L)
            )
            val res = repository.applyStateUpdate(
                userId = currentUserId,
                fields = updates,
                logCategory = "MEDICAL",
                logMessage = "Dr. Emily treated a survivor in the Garage Clinic (+$coinBonus Coins)."
            )
            _isBusy.value = false
            if (res.isSuccess) {
                emitToast("Patient treated! +$coinBonus Coins")
            } else {
                emitToast(res.exceptionOrNull()?.localizedMessage ?: "Treatment failed.")
            }
        }
    }

    fun admitSurvivorAtGate() {
        val state = currentStateOrNull() ?: return
        if (_isBusy.value) return
        if (state.patientsWaiting >= 6L) {
            emitToast("Triage beds are full! Treat waiting patients first.")
            return
        }
        if (state.food < 4L) {
            emitToast("Need 4 Food rations to admit a rescued survivor.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val updates = mapOf<String, Any>(
                "food" to (state.food - 4L).coerceAtLeast(0L),
                "patientsWaiting" to (state.patientsWaiting + 1L).coerceAtMost(10L),
                "survivorsRescuedDaily" to (state.survivorsRescuedDaily + 1L).coerceAtMost(1000L),
                "survivorsRescuedWeekly" to (state.survivorsRescuedWeekly + 1L).coerceAtMost(10000L)
            )
            val res = repository.applyStateUpdate(
                userId = currentUserId,
                fields = updates,
                logCategory = "MEDICAL",
                logMessage = "Admitted 1 rescued survivor to Garage triage bay (-4 Food)."
            )
            _isBusy.value = false
            if (res.isSuccess) {
                emitToast("Survivor admitted to Garage triage bay!")
            } else {
                emitToast(res.exceptionOrNull()?.localizedMessage ?: "Failed to admit survivor.")
            }
        }
    }

    fun synthesizeMedicine() {
        val state = currentStateOrNull() ?: return
        if (_isBusy.value) return
        if (!state.researchLabRestored) {
            emitToast("Restore the Research Lab to synthesize field medicine.")
            return
        }
        if (state.wood < 15L || state.water < 10L) {
            emitToast("Need 15 Wood and 10 Water to synthesize Medicine.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val gain = 3L + state.researchLabLevel
            val updates = mapOf<String, Any>(
                "wood" to (state.wood - 15L).coerceAtLeast(0L),
                "water" to (state.water - 10L).coerceAtLeast(0L),
                "medicine" to (state.medicine + gain).coerceAtMost(1000000L)
            )
            val res = repository.applyStateUpdate(
                userId = currentUserId,
                fields = updates,
                logCategory = "SUPPLY",
                logMessage = "Research Lab synthesized +$gain Medicine."
            )
            _isBusy.value = false
            if (res.isSuccess) {
                emitToast("Synthesized +$gain Medicine!")
            } else {
                emitToast(res.exceptionOrNull()?.localizedMessage ?: "Synthesis failed.")
            }
        }
    }

    fun recruitSpin() {
        val state = currentStateOrNull() ?: return
        if (_isBusy.value) return
        if (state.cards <= 0L) {
            emitToast("No Recruitment Cards. Earn cards from missions or clearing threats.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.recruitSpin(currentUserId, state, heroesState.value)
            _isBusy.value = false
            res.onSuccess { outcome ->
                _latestRecruitOutcome.value = outcome
                emitToast("Spin #${outcome.spinNumber} reward: ${outcome.rewardSummary}")
            }.onFailure { err ->
                emitToast(err.localizedMessage ?: "Recruitment spin failed.")
            }
        }
    }

    fun dismissRecruitOutcome() {
        _latestRecruitOutcome.value = null
    }

    fun trainHero(hero: HeroRecord) {
        val state = currentStateOrNull() ?: return
        if (_isBusy.value) return
        val coinCost = (20L * hero.level).coerceAtMost(500L)
        if (state.coins < coinCost) {
            emitToast("Need $coinCost Coins to train ${hero.name}.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.levelUpHero(currentUserId, hero, coinCost)
            _isBusy.value = false
            if (res.isSuccess) {
                emitToast("${hero.name} reached Lv.${hero.level + 1L}!")
            } else {
                emitToast(res.exceptionOrNull()?.localizedMessage ?: "Training failed.")
            }
        }
    }

    fun claimMission(missionKey: String) {
        val state = currentStateOrNull() ?: return
        if (_isBusy.value) return

        val updates = mutableMapOf<String, Any>()
        val rewardText: String

        when (missionKey) {
            "daily_rescue" -> {
                if (state.dailyRescueClaimed || state.survivorsRescuedDaily < 3L) return
                updates["dailyRescueClaimed"] = true
                updates["cards"] = (state.cards + 2L).coerceAtMost(100000L)
                updates["coins"] = (state.coins + 25L).coerceAtMost(1000000L)
                rewardText = "Daily Rescue Mission: +2 Recruitment Cards, +25 Coins"
            }
            "daily_wood" -> {
                if (state.dailyWoodClaimed || state.woodCollectedDaily < 50L) return
                updates["dailyWoodClaimed"] = true
                updates["cards"] = (state.cards + 1L).coerceAtMost(100000L)
                updates["metal"] = (state.metal + 20L).coerceAtMost(1000000L)
                rewardText = "Daily Timber Mission: +1 Recruitment Card, +20 Metal"
            }
            "daily_treat" -> {
                if (state.dailyTreatClaimed || state.patientsTreatedDaily < 2L) return
                updates["dailyTreatClaimed"] = true
                updates["cards"] = (state.cards + 2L).coerceAtMost(100000L)
                updates["medicine"] = (state.medicine + 4L).coerceAtMost(1000000L)
                rewardText = "Daily Triage Mission: +2 Recruitment Cards, +4 Medicine"
            }
            "weekly_boss" -> {
                if (state.weeklyBossClaimed || state.bossesDefeatedWeekly < 5L) return
                updates["weeklyBossClaimed"] = true
                updates["cards"] = (state.cards + 5L).coerceAtMost(100000L)
                updates["coins"] = (state.coins + 80L).coerceAtMost(1000000L)
                rewardText = "Weekly Threat Purge: +5 Recruitment Cards, +80 Coins"
            }
            "weekly_upgrade" -> {
                if (state.weeklyUpgradeClaimed || state.buildingsUpgradedWeekly < 3L) return
                updates["weeklyUpgradeClaimed"] = true
                updates["cards"] = (state.cards + 4L).coerceAtMost(100000L)
                updates["wood"] = (state.wood + 60L).coerceAtMost(1000000L)
                rewardText = "Weekly Compound Builder: +4 Recruitment Cards, +60 Wood"
            }
            "weekly_rescue" -> {
                if (state.weeklyRescueClaimed || state.survivorsRescuedWeekly < 20L) return
                updates["weeklyRescueClaimed"] = true
                updates["cards"] = (state.cards + 8L).coerceAtMost(100000L)
                updates["coins"] = (state.coins + 120L).coerceAtMost(1000000L)
                rewardText = "Weekly Sanctuary Effort: +8 Recruitment Cards, +120 Coins"
            }
            else -> return
        }

        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.applyStateUpdate(
                userId = currentUserId,
                fields = updates,
                logCategory = "SUPPLY",
                logMessage = "Claimed $rewardText."
            )
            _isBusy.value = false
            if (res.isSuccess) {
                emitToast(rewardText)
            } else {
                emitToast(res.exceptionOrNull()?.localizedMessage ?: "Could not claim mission.")
            }
        }
    }

    fun claimDailyPack() {
        val state = currentStateOrNull() ?: return
        if (_isBusy.value) return
        val today = todayDateKey()
        if (state.dailyPackClaimedDate == today) {
            emitToast("Daily Supply Pack already claimed today ($today).")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val updates = mapOf<String, Any>(
                "dailyPackClaimedDate" to today,
                "wood" to (state.wood + 20L).coerceAtMost(1000000L),
                "food" to (state.food + 15L).coerceAtMost(1000000L),
                "water" to (state.water + 15L).coerceAtMost(1000000L),
                "medicine" to (state.medicine + 3L).coerceAtMost(1000000L),
                "cards" to (state.cards + 1L).coerceAtMost(100000L)
            )
            val res = repository.applyStateUpdate(
                userId = currentUserId,
                fields = updates,
                logCategory = "SUPPLY",
                logMessage = "Claimed Daily Free Pack (+20 Wood, +15 Food, +15 Water, +3 Medicine, +1 Card)."
            )
            _isBusy.value = false
            if (res.isSuccess) {
                emitToast("Daily Pack claimed: +1 Card & emergency supplies!")
            } else {
                emitToast(res.exceptionOrNull()?.localizedMessage ?: "Could not claim Daily Pack.")
            }
        }
    }

    fun calculateSquadPower(state: CommanderState, heroes: List<HeroRecord>): Long {
        val heroPower = heroes.sumOf { it.attack + it.defense }
        val trainingBonus = if (state.trainingGroundRestored) state.trainingGroundLevel * 120L else 0L
        return heroPower + trainingBonus
    }

    fun todayDateKey(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    private fun currentStateOrNull(): CommanderState? =
        (commanderState.value as? UiState.Success)?.data

    private fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    private fun initialZombies(): List<ZombieThreat> = listOf(
        ZombieThreat(
            id = "zombie_east_road",
            label = "ZOMBIE STALKER",
            baseX = 3.0,
            baseZ = -3.0,
            powerReq = 250L,
            isBoss = false
        ),
        ZombieThreat(
            id = "zombie_ruins_edge",
            label = "INFECTED BRUTE",
            baseX = -4.0,
            baseZ = -8.0,
            powerReq = 340L,
            isBoss = false
        ),
        ZombieThreat(
            id = "zombie_boss_north",
            label = "MUTANT ALPHA",
            baseX = 11.0,
            baseZ = -2.0,
            powerReq = 620L,
            isBoss = true
        )
    )

    private companion object {
        const val TAG = "GameViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
