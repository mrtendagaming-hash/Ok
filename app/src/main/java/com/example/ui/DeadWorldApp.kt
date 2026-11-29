
@Composable
fun AppNavigation() {
    var currentUser by remember {
        mutableStateOf(Firebase.auth.currentUser)
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            Firebase.auth.signInAnonymously()
                .addOnSuccessListener {
                    currentUser = Firebase.auth.currentUser
                }
        }
    }

    val user = currentUser

    if (user == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = SupplyGold)
        }
    } else {
        key(user.uid) {
            DeadWorldMain(
                currentUserId = user.uid,
                displayName = "Guest"
            )
        }
    }
}
