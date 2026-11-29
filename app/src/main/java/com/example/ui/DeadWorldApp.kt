package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.CommanderState
import com.example.data.GameRepository
import com.example.data.UiState
import com.example.ui.theme.BunkerBorder
import com.example.ui.theme.BunkerDeepSlate
import com.example.ui.theme.BunkerObsidian
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.MossSage
import com.example.ui.theme.SupplyGold
import com.example.ui.theme.TriageCrimson
import com.example.ui.theme.WarmBone
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@Composable
fun AppNavigation() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            DeadWorldMain(
                currentUserId = uid,
                displayName = user.displayName
            )
        }
    }
}

@Composable
private fun DeadWorldMain(
    currentUserId: String,
    displayName: String?
) {
    val viewModel: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GameViewModel(
                    repository = GameRepository(db),
                    currentUserId = currentUserId,
                    displayName = displayName
                )
            }
        }
    )

    val commanderUi by viewModel.commanderState.collectAsStateWithLifecycle()
    val heroes by viewModel.heroesState.collectAsStateWithLifecycle()
    val logs by viewModel.logsState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val playerMotion by viewModel.playerMotion.collectAsStateWithLifecycle()
    val zombies by viewModel.zombies.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val latestOutcome by viewModel.latestRecruitOutcome.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = drawerState.isOpen || selectedTab != MainTab.MAP) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else if (selectedTab != MainTab.MAP) {
            viewModel.selectTab(MainTab.MAP)
        }
    }

    val loadedState = (commanderUi as? UiState.Success)?.data ?: CommanderState(userId = currentUserId)

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = selectedTab != MainTab.MAP || drawerState.isOpen,
        drawerContent = {
            FieldOpsDrawerContent(
                state = loadedState,
                logs = logs,
                todayKey = viewModel.todayDateKey(),
                isBusy = isBusy,
                onClaimMission = viewModel::claimMission,
                onClaimDailyPack = viewModel::claimDailyPack,
                onSignOut = {
                    scope.launch {
                        drawerState.close()
                        signOutUser(credentialManager, scope)
                    }
                }
            )
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(BunkerObsidian)
        ) {
            val useRail = maxWidth >= 720.dp

            Scaffold(
                containerColor = BunkerObsidian,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopTacticalHud(
                        state = (commanderUi as? UiState.Success)?.data,
                        onOpenDrawer = { scope.launch { drawerState.open() } }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = BunkerDeepSlate,
                            contentColor = WarmBone
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab),
                                            contentDescription = tab.title
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.title,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = BunkerObsidian,
                                        selectedTextColor = SupplyGold,
                                        indicatorColor = SupplyGold,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = BunkerDeepSlate,
                            modifier = Modifier
                                .fillMaxHeight()
                                .navigationBarsPadding()
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab),
                                            contentDescription = tab.title
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.title,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = BunkerObsidian,
                                        selectedTextColor = SupplyGold,
                                        indicatorColor = SupplyGold,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }

                    when (val ui = commanderUi) {
                        UiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = SupplyGold)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Syncing Garage HQ & Squad Roster...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = BunkerSurface,
                                    border = BorderStroke(1.dp, TriageCrimson)
                                ) {
                                    Text(
                                        text = "Compound sync error: ${ui.message}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = WarmBone,
                                        modifier = Modifier.padding(18.dp)
                                    )
                                }
                            }
                        }
                        is UiState.Success -> {
                            val state = ui.data
                            val squadPower = viewModel.calculateSquadPower(state, heroes)
                            when (selectedTab) {
                                MainTab.MAP -> MapScreen(
                                    state = state,
                                    motion = playerMotion,
                                    zombies = zombies,
                                    squadPower = squadPower,
                                    isBusy = isBusy,
                                    onDpadDirection = viewModel::setDpadDirection,
                                    onWalkToWorld = viewModel::walkToward,
                                    onScavengeZone = viewModel::scavengeZone,
                                    onEngageZombie = viewModel::engageZombie,
                                    onGoToGarage = { viewModel.selectTab(MainTab.GARAGE) },
                                    nearestZone = viewModel.nearestZone(playerMotion.x, playerMotion.z),
                                    nearestZombie = viewModel.nearestZombie(playerMotion.x, playerMotion.z)
                                )
                                MainTab.GARAGE -> GarageScreen(
                                    state = state,
                                    isBusy = isBusy,
                                    onRestoreOrUpgrade = viewModel::restoreOrUpgradeStructure,
                                    onTreatPatient = viewModel::treatPatient,
                                    onAdmitSurvivor = viewModel::admitSurvivorAtGate,
                                    onSynthesizeMedicine = viewModel::synthesizeMedicine
                                )
                                MainTab.HEROES -> HeroesScreen(
                                    state = state,
                                    heroes = heroes,
                                    isBusy = isBusy,
                                    latestOutcome = latestOutcome,
                                    onRecruitSpin = viewModel::recruitSpin,
                                    onDismissOutcome = viewModel::dismissRecruitOutcome,
                                    onTrainHero = viewModel::trainHero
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
private fun TopTacticalHud(
    state: CommanderState?,
    onOpenDrawer: () -> Unit
) {
    Surface(
        color = BunkerDeepSlate,
        border = BorderStroke(1.dp, BunkerBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_field_ops_drawer")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = "Open Field Ops and Missions Drawer",
                            tint = SupplyGold
                        )
                    }
                    Text(
                        text = "DEAD WORLD RISING",
                        style = MaterialTheme.typography.headlineSmall,
                        color = SupplyGold
                    )
                }

                if (state != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = BunkerSurface,
                        border = BorderStroke(1.dp, BunkerBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Style,
                                contentDescription = "Recruitment cards",
                                tint = SupplyGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${state.cards}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SupplyGold
                            )
                        }
                    }
                }
            }

            if (state != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 4.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ResourceChip(Icons.Filled.Forest, "Wood", state.wood, Color(0xFFB38B59))
                    ResourceChip(Icons.Filled.Hardware, "Metal", state.metal, Color(0xFF9FB0B8))
                    ResourceChip(Icons.Filled.Restaurant, "Food", state.food, MossSage)
                    ResourceChip(Icons.Filled.WaterDrop, "Water", state.water, Color(0xFF64B5F6))
                    ResourceChip(Icons.Filled.Medication, "Meds", state.medicine, TriageCrimson)
                    ResourceChip(Icons.Filled.MonetizationOn, "Coins", state.coins, SupplyGold)
                }
            }
        }
    }
}

@Composable
private fun ResourceChip(
    icon: ImageVector,
    label: String,
    amount: Long,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = BunkerSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "$amount",
                style = MaterialTheme.typography.labelSmall,
                color = WarmBone
            )
        }
    }
}

private fun tabIcon(tab: MainTab): ImageVector = when (tab) {
    MainTab.MAP -> Icons.Filled.Map
    MainTab.GARAGE -> Icons.Filled.Build
    MainTab.HEROES -> Icons.Filled.Groups
}
