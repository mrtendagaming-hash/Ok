package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireAuthorizedUser(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user write." }
        return uid
    }

    fun observeCommanderState(userId: String): Flow<CommanderState?> = flow {
        val uid = requireAuthorizedUser(userId)
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CommanderState::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeHeroes(userId: String): Flow<List<HeroRecord>> = flow {
        val uid = requireAuthorizedUser(userId)
        val colRef = db.collection("users").document(uid).collection("heroes")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        HeroRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<HeroRecord> { HeroRarity.safeFrom(it.rarity).sortRank }
                            .thenByDescending { it.attack + it.defense }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeLogs(userId: String): Flow<List<FieldLogEntry>> = flow {
        val uid = requireAuthorizedUser(userId)
        val colRef = db.collection("users").document(uid).collection("logs")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FieldLogEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureInitialized(userId: String, displayName: String?): Result<Unit> {
        val userDocPath = "users/$userId"
        return try {
            val uid = requireAuthorizedUser(userId)
            val userRef = db.collection("users").document(uid)
            val snapshot = userRef.get().await()
            val safeName = displayName?.trim()?.take(60)?.ifBlank { "Dr. Emily" } ?: "Dr. Emily"

            if (!snapshot.exists()) {
                val initialState = mapOf(
                    "userId" to uid,
                    "commanderName" to safeName,
                    "wood" to 120L,
                    "metal" to 90L,
                    "food" to 75L,
                    "water" to 60L,
                    "medicine" to 12L,
                    "coins" to 40L,
                    "cards" to 2L,
                    "spinCount" to 0L,
                    "garageRestored" to false,
                    "medicalCenterRestored" to false,
                    "trainingGroundRestored" to false,
                    "researchLabRestored" to false,
                    "garageLevel" to 1L,
                    "medicalCenterLevel" to 1L,
                    "trainingGroundLevel" to 1L,
                    "researchLabLevel" to 1L,
                    "survivorsRescuedDaily" to 0L,
                    "woodCollectedDaily" to 0L,
                    "patientsTreatedDaily" to 0L,
                    "bossesDefeatedWeekly" to 0L,
                    "buildingsUpgradedWeekly" to 0L,
                    "survivorsRescuedWeekly" to 0L,
                    "dailyRescueClaimed" to false,
                    "dailyWoodClaimed" to false,
                    "dailyTreatClaimed" to false,
                    "weeklyBossClaimed" to false,
                    "weeklyUpgradeClaimed" to false,
                    "weeklyRescueClaimed" to false,
                    "dailyPackClaimedDate" to "",
                    "patientsWaiting" to 2L,
                    "playerX" to 0.0,
                    "playerZ" to 2.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(initialState).await()

                val starter = HeroCatalog.starterHero
                val starterRef = userRef.collection("heroes").document(starter.heroKey)
                starterRef.set(
                    mapOf(
                        "userId" to uid,
                        "heroKey" to starter.heroKey,
                        "name" to starter.name,
                        "rarity" to starter.rarity.name,
                        "role" to starter.role,
                        "attack" to starter.attack,
                        "defense" to starter.defense,
                        "hp" to starter.hp,
                        "level" to 1L,
                        "copies" to 1L,
                        "skill" to starter.skill,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                val logRef = userRef.collection("logs").document()
                logRef.set(
                    mapOf(
                        "userId" to uid,
                        "category" to "SUPPLY",
                        "message" to "Dr. Emily arrived at Garage HQ. Restore the Medical Center to treat survivors.",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val starter = HeroCatalog.starterHero
                val starterRef = userRef.collection("heroes").document(starter.heroKey)
                if (!starterRef.get().await().exists()) {
                    starterRef.set(
                        mapOf(
                            "userId" to uid,
                            "heroKey" to starter.heroKey,
                            "name" to starter.name,
                            "rarity" to starter.rarity.name,
                            "role" to starter.role,
                            "attack" to starter.attack,
                            "defense" to starter.defense,
                            "hp" to starter.hp,
                            "level" to 1L,
                            "copies" to 1L,
                            "skill" to starter.skill,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, userDocPath)
            Result.failure(e)
        }
    }

    suspend fun updatePlayerPosition(userId: String, x: Double, z: Double): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireAuthorizedUser(userId)
            val clampedX = x.coerceIn(-16.0, 16.0)
            val clampedZ = z.coerceIn(-16.0, 16.0)
            db.collection("users").document(uid).update(
                mapOf(
                    "playerX" to clampedX,
                    "playerZ" to clampedZ,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun applyStateUpdate(
        userId: String,
        fields: Map<String, Any>,
        logCategory: String? = null,
        logMessage: String? = null
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireAuthorizedUser(userId)
            val userRef = db.collection("users").document(uid)
            val payload = fields.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            userRef.update(payload).await()

            if (!logCategory.isNullOrBlank() && !logMessage.isNullOrBlank()) {
                val safeMsg = logMessage.take(240)
                userRef.collection("logs").document().set(
                    mapOf(
                        "userId" to uid,
                        "category" to logCategory,
                        "message" to safeMsg,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recruitSpin(
        userId: String,
        currentState: CommanderState,
        currentHeroes: List<HeroRecord>
    ): Result<RecruitOutcome> {
        val docPath = "users/$userId"
        return try {
            val uid = requireAuthorizedUser(userId)
            require(currentState.cards > 0L) { "No Recruitment Cards. Earn cards from missions." }

            val nextSpin = currentState.spinCount + 1L
            val nextCards = (currentState.cards - 1L).coerceAtLeast(0L)
            val userRef = db.collection("users").document(uid)

            val isMilestone = nextSpin == 30L || nextSpin == 60L || nextSpin == 150L || nextSpin == 400L
            // Also give a bonus chance on non-milestone pulls if desired? Keep exact Godot rules:
            // Milestone guarantee at 30 / 60 / 150 / 400 cumulative spins; otherwise weighted resource drop.
            if (isMilestone) {
                val targetRarity = if (nextSpin >= 150L) HeroRarity.UR else HeroRarity.SSR
                val options = HeroCatalog.recruitPool.filter { it.rarity == targetRarity }
                val template = options[Random.nextInt(options.size)]

                val existingHero = currentHeroes.firstOrNull { it.heroKey == template.heroKey }
                val heroRef = userRef.collection("heroes").document(template.heroKey)
                val isNew: Boolean
                if (existingHero == null) {
                    isNew = true
                    heroRef.set(
                        mapOf(
                            "userId" to uid,
                            "heroKey" to template.heroKey,
                            "name" to template.name,
                            "rarity" to template.rarity.name,
                            "role" to template.role,
                            "attack" to template.attack,
                            "defense" to template.defense,
                            "hp" to template.hp,
                            "level" to 1L,
                            "copies" to 1L,
                            "skill" to template.skill,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    isNew = false
                    heroRef.update(
                        mapOf(
                            "attack" to (existingHero.attack + 45L).coerceAtMost(100000L),
                            "defense" to (existingHero.defense + 35L).coerceAtMost(100000L),
                            "hp" to (existingHero.hp + 250L).coerceAtMost(1000000L),
                            "level" to (existingHero.level + 1L).coerceAtMost(100L),
                            "copies" to (existingHero.copies + 1L).coerceAtMost(999L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

                userRef.update(
                    mapOf(
                        "cards" to nextCards,
                        "spinCount" to nextSpin,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                val summary = if (isNew) {
                    "GUARANTEED ${targetRarity.label} HERO: ${template.name}!"
                } else {
                    "${template.name} [${targetRarity.label}] upgraded to Lv.${(existingHero?.level ?: 1L) + 1L}!"
                }

                userRef.collection("logs").document().set(
                    mapOf(
                        "userId" to uid,
                        "category" to "RECRUIT",
                        "message" to "Spin #$nextSpin: $summary",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                Result.success(
                    RecruitOutcome(
                        spinNumber = nextSpin,
                        rewardSummary = summary,
                        guaranteedHero = template,
                        isNewHero = isNew
                    )
                )
            } else {
                val roll = Random.nextDouble() * 100.0
                val updateFields = mutableMapOf<String, Any>(
                    "cards" to nextCards,
                    "spinCount" to nextSpin,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val rewardText: String
                when {
                    roll < 2.0 -> {
                        updateFields["coins"] = (currentState.coins + 20L).coerceAtMost(1000000L)
                        rewardText = "20 Coins"
                    }
                    roll < 22.0 -> {
                        updateFields["wood"] = (currentState.wood + 25L).coerceAtMost(1000000L)
                        updateFields["woodCollectedDaily"] = (currentState.woodCollectedDaily + 25L).coerceAtMost(100000L)
                        rewardText = "25 Wood"
                    }
                    roll < 42.0 -> {
                        updateFields["water"] = (currentState.water + 20L).coerceAtMost(1000000L)
                        rewardText = "20 Water"
                    }
                    roll < 62.0 -> {
                        updateFields["food"] = (currentState.food + 20L).coerceAtMost(1000000L)
                        rewardText = "20 Food"
                    }
                    roll < 82.0 -> {
                        updateFields["metal"] = (currentState.metal + 15L).coerceAtMost(1000000L)
                        rewardText = "15 Metal"
                    }
                    else -> {
                        updateFields["medicine"] = (currentState.medicine + 5L).coerceAtMost(1000000L)
                        rewardText = "5 Medicine"
                    }
                }

                userRef.update(updateFields).await()
                userRef.collection("logs").document().set(
                    mapOf(
                        "userId" to uid,
                        "category" to "RECRUIT",
                        "message" to "Spin #$nextSpin supply drop: $rewardText.",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                Result.success(
                    RecruitOutcome(
                        spinNumber = nextSpin,
                        rewardSummary = rewardText,
                        guaranteedHero = null,
                        isNewHero = false
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun levelUpHero(
        userId: String,
        hero: HeroRecord,
        coinCost: Long
    ): Result<Unit> {
        val heroPath = "users/$userId/heroes/${hero.heroKey}"
        return try {
            val uid = requireAuthorizedUser(userId)
            val userRef = db.collection("users").document(uid)
            val heroRef = userRef.collection("heroes").document(hero.heroKey)

            val snap = userRef.get().await()
            val currentCoins = snap.getLong("coins") ?: 0L
            require(currentCoins >= coinCost) { "Need $coinCost Coins to train ${hero.name}." }
            require(hero.level < 100L) { "${hero.name} is already at max level." }

            userRef.update(
                mapOf(
                    "coins" to (currentCoins - coinCost).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            heroRef.update(
                mapOf(
                    "level" to (hero.level + 1L).coerceAtMost(100L),
                    "attack" to (hero.attack + 25L).coerceAtMost(100000L),
                    "defense" to (hero.defense + 20L).coerceAtMost(100000L),
                    "hp" to (hero.hp + 150L).coerceAtMost(1000000L),
                    "copies" to hero.copies,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            userRef.collection("logs").document().set(
                mapOf(
                    "userId" to uid,
                    "category" to "COMBAT",
                    "message" to "Trained ${hero.name} to Lv.${hero.level + 1L}.",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, heroPath)
            Result.failure(e)
        }
    }
}
