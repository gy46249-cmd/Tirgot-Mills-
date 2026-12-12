package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.InviteLinks
import com.example.data.OnlineMillsRepository
import com.example.data.PreferencesRepository
import com.example.data.UiState
import com.example.ui.GoogleSignInSheet
import com.example.ui.OfflineMillsViewModel
import com.example.ui.OnlineMillsViewModel
import com.example.ui.attemptAutoSignIn
import com.example.ui.components.HowToPlaySheet
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.signOut
import com.example.ui.theme.MillsTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ROUTE_HOME = "home"
private const val ROUTE_ONLINE_GAME = "online_game"
private const val ROUTE_OFFLINE_GAME = "offline_game"

class MainActivity : ComponentActivity() {

  private var pendingInviteCode by mutableStateOf<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    pendingInviteCode = extractRoomFromIntent(intent)

    setContent {
      val prefsRepo = remember { PreferencesRepository(applicationContext) }
      val settings by
        prefsRepo.settingsFlow.collectAsStateWithLifecycle(
          initialValue = com.example.data.MillsSettings()
        )

      MillsTheme(
        themeMode = settings.themeMode,
        boardSkin = settings.boardSkin,
      ) {
        AppContent(
          pendingInviteCode = pendingInviteCode,
          onInviteConsumed = { pendingInviteCode = null },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    val room = extractRoomFromIntent(intent)
    if (room != null) {
      pendingInviteCode = room
    }
  }

  private fun extractRoomFromIntent(intent: Intent?): String? {
    val data = intent?.data ?: return null
    val queryRoom = data.getQueryParameter("room")
    if (!queryRoom.isNullOrBlank()) return InviteLinks.extractRoomCode(queryRoom)
    return InviteLinks.extractRoomCode(data.toString())
  }
}

@Composable
private fun AppContent(
  pendingInviteCode: String?,
  onInviteConsumed: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val firebaseReady = remember(context) { FirebaseApp.getApps(context).isNotEmpty() }

  var currentUser by remember {
    mutableStateOf(if (firebaseReady) Firebase.auth.currentUser else null)
  }
  DisposableEffect(firebaseReady) {
    if (!firebaseReady) {
      onDispose {}
    } else {
      val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
      Firebase.auth.addAuthStateListener(listener)
      onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }
  }

  // Silent background check only; never blocks Home or Offline play!
  LaunchedEffect(firebaseReady) {
    if (firebaseReady && currentUser == null) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        onUnauthenticated = {},
        scope = scope,
      )
    }
  }

  val user = currentUser
  if (user == null) {
    OfflineOnlyShell(
      pendingInviteCode = pendingInviteCode,
      onAuthSuccess = {
        if (firebaseReady) {
          currentUser = Firebase.auth.currentUser
        }
      },
    )
  } else {
    val uid = user.uid
    key(uid) {
      AuthenticatedMillsApp(
        currentUserId = uid,
        pendingInviteCode = pendingInviteCode,
        onInviteConsumed = onInviteConsumed,
      )
    }
  }
}

@Composable
private fun OfflineOnlyShell(
  pendingInviteCode: String?,
  onAuthSuccess: () -> Unit,
) {
  val offlineVm: OfflineMillsViewModel = viewModel()
  val settings by offlineVm.settings.collectAsStateWithLifecycle()
  val gameState by offlineVm.gameState.collectAsStateWithLifecycle()
  val canUndo by offlineVm.canUndo.collectAsStateWithLifecycle()

  var showRulesSheet by remember { mutableStateOf(false) }
  var showSignInSheet by remember { mutableStateOf(!pendingInviteCode.isNullOrBlank()) }
  val navController = rememberNavController()

  LaunchedEffect(pendingInviteCode) {
    if (!pendingInviteCode.isNullOrBlank()) {
      showSignInSheet = true
    }
  }

  NavHost(
    navController = navController,
    startDestination = ROUTE_HOME,
  ) {
    composable(ROUTE_HOME) {
      HomeScreen(
        isSignedIn = false,
        currentUserId = null,
        userEmail = null,
        userProfile = null,
        displayName = settings.localPlayerName,
        myRooms = emptyList(),
        friends = settings.friends,
        directChats = emptyList(),
        activeDirectMessages = settings.directMessages,
        settings = settings,
        isBusy = false,
        errorMessage = null,
        onDismissError = {},
        onRequireSignIn = { showSignInSheet = true },
        onAuthSuccess = onAuthSuccess,
        onUpdateNickname = { offlineVm.setLocalPlayerName(it) },
        onSelectFlag = { offlineVm.setCountryFlag(it) },
        onSelectAvatar = { offlineVm.setAvatarIndex(it) },
        onSelectStake = { offlineVm.setMatchStake(it) },
        onClaimBonusCoins = { offlineVm.claimBonusCoins() },
        onClaimDailyStreak = { offlineVm.claimDailyStreak() },
        onClaimFreeCoins = { offlineVm.claimFreeCoins() },
        onUnlockPro = { offlineVm.unlockProWithCoins() },
        onSelectOrBuySkin = { offlineVm.selectOrBuyBoardSkin(it) },
        onAddFriend = { uid, name, flag, avatarIdx, elo ->
          offlineVm.addFriend(uid, name, flag, avatarIdx, elo)
        },
        onRemoveFriend = { offlineVm.removeFriend(it) },
        onOpenDirectChatPeer = {},
        onSendDirectMessage = { friend, text -> offlineVm.sendDirectMessage(friend, text) },
        onChallengeFriend = { showSignInSheet = true },
        onCreateFriendRoom = { showSignInSheet = true },
        onJoinFriendRoom = { showSignInSheet = true },
        onQuickMatch = { showSignInSheet = true },
        onResumeRoom = { showSignInSheet = true },
        onStartOfflineGame = { mode, diff, side ->
          offlineVm.startNewGame(mode, diff, side)
          navController.navigate(ROUTE_OFFLINE_GAME) { launchSingleTop = true }
        },
        onOpenRules = { showRulesSheet = true },
        onToggleAllowFlying = { offlineVm.setAllowFlying(it) },
        onToggleHaptics = { offlineVm.toggleHaptics() },
        onToggleSoundEffects = { offlineVm.setSoundEffectsEnabled(it) },
        onSelectThemeMode = { offlineVm.setThemeMode(it) },
        onCycleTheme = { offlineVm.cycleThemeMode() },
        onSignOut = {},
      )
    }

    composable(ROUTE_OFFLINE_GAME) {
      GameScreen(
        gameState = gameState,
        onlineRoom = null,
        currentUserId = "",
        localDisplayName = settings.localPlayerName,
        settings = settings,
        canUndo = canUndo,
        soundCues = offlineVm.soundCues,
        onVertexTapped = { offlineVm.onVertexTapped(it) },
        onUndo = { offlineVm.undo() },
        onRestart = { offlineVm.restartGame() },
        onResign = {},
        onSendEmote = {},
        onRematch = {},
        onBackToHome = { navController.popBackStack() },
        onOpenRules = { showRulesSheet = true },
        onToggleHaptics = { offlineVm.toggleHaptics() },
        onCycleTheme = { offlineVm.cycleThemeMode() },
      )
    }
  }

  if (showSignInSheet) {
    GoogleSignInSheet(
      pendingInviteCode = pendingInviteCode,
      onDismiss = { showSignInSheet = false },
      onAuthSuccess = {
        showSignInSheet = false
        onAuthSuccess()
      },
      onPlayOfflineFallback = {
        showSignInSheet = false
        offlineVm.startNewGame(
          mode = com.example.game.GameMode.VS_AI,
          difficulty = com.example.game.AiDifficulty.MEDIUM,
          humanPlayer = com.example.game.Player.IVORY,
        )
        navController.navigate(ROUTE_OFFLINE_GAME) { launchSingleTop = true }
      },
    )
  }

  if (showRulesSheet) {
    HowToPlaySheet(onDismiss = { showRulesSheet = false })
  }
}

@Composable
private fun AuthenticatedMillsApp(
  currentUserId: String,
  pendingInviteCode: String?,
  onInviteConsumed: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val viewModel: OnlineMillsViewModel =
    viewModel(
      key = currentUserId,
      factory =
        viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY])
            val dbId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            OnlineMillsViewModel(
              onlineRepo = OnlineMillsRepository(db),
              prefsRepo = PreferencesRepository(app),
              currentUserId = currentUserId,
            )
          }
        },
    )

  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
  val myRooms by viewModel.myRooms.collectAsStateWithLifecycle()
  val friends by viewModel.friends.collectAsStateWithLifecycle()
  val directChats by viewModel.directChats.collectAsStateWithLifecycle()
  val activeDirectMessages by viewModel.activeDirectMessages.collectAsStateWithLifecycle()
  val activeRoom by viewModel.activeRoom.collectAsStateWithLifecycle()
  val roomMessages by viewModel.roomMessages.collectAsStateWithLifecycle()
  val onlineGameState by viewModel.onlineGameState.collectAsStateWithLifecycle()
  val offlineGameState by viewModel.offlineGameState.collectAsStateWithLifecycle()
  val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

  var showRulesSheet by remember { mutableStateOf(false) }
  val navController = rememberNavController()

  LaunchedEffect(pendingInviteCode) {
    val inviteCode = pendingInviteCode
    if (!inviteCode.isNullOrBlank()) {
      onInviteConsumed()
      viewModel.joinFriendRoom(inviteCode) {
        navController.navigate(ROUTE_ONLINE_GAME) { launchSingleTop = true }
      }
    }
  }

  val userProfile = (profileState as? UiState.Success)?.data
  val displayName = viewModel.currentDisplayName()

  NavHost(
    navController = navController,
    startDestination = ROUTE_HOME,
  ) {
    composable(ROUTE_HOME) {
      HomeScreen(
        isSignedIn = true,
        currentUserId = currentUserId,
        userEmail = Firebase.auth.currentUser?.email,
        userProfile = userProfile,
        displayName = displayName,
        myRooms = myRooms,
        friends = friends,
        directChats = directChats,
        activeDirectMessages = activeDirectMessages,
        settings = settings,
        isBusy = isBusy,
        errorMessage = errorMessage,
        onDismissError = { viewModel.clearError() },
        onRequireSignIn = {},
        onAuthSuccess = {},
        onUpdateNickname = { viewModel.updateNickname(it) },
        onSelectFlag = { viewModel.setCountryFlag(it) },
        onSelectAvatar = { viewModel.setAvatarIndex(it) },
        onSelectStake = { viewModel.setMatchStake(it) },
        onClaimBonusCoins = { viewModel.claimBonusCoins() },
        onClaimDailyStreak = { viewModel.claimDailyStreak() },
        onClaimFreeCoins = { viewModel.claimFreeCoins() },
        onUnlockPro = { viewModel.unlockProWithCoins() },
        onSelectOrBuySkin = { viewModel.selectOrBuyBoardSkin(it) },
        onAddFriend = { uid, name, flag, avatarIdx, elo ->
          viewModel.addFriend(uid, name, flag, avatarIdx, elo)
        },
        onRemoveFriend = { viewModel.removeFriend(it) },
        onOpenDirectChatPeer = { viewModel.selectDirectChatPeer(it) },
        onSendDirectMessage = { friend, text -> viewModel.sendDirectMessage(friend, text) },
        onChallengeFriend = { friend ->
          viewModel.challengeFriendToMatch(friend) {
            navController.navigate(ROUTE_ONLINE_GAME) { launchSingleTop = true }
          }
        },
        onCreateFriendRoom = {
          viewModel.createFriendRoom {
            navController.navigate(ROUTE_ONLINE_GAME) { launchSingleTop = true }
          }
        },
        onJoinFriendRoom = { input ->
          viewModel.joinFriendRoom(input) {
            navController.navigate(ROUTE_ONLINE_GAME) { launchSingleTop = true }
          }
        },
        onQuickMatch = {
          viewModel.startQuickMatch {
            navController.navigate(ROUTE_ONLINE_GAME) { launchSingleTop = true }
          }
        },
        onResumeRoom = { code ->
          viewModel.openExistingRoom(code)
          navController.navigate(ROUTE_ONLINE_GAME) { launchSingleTop = true }
        },
        onStartOfflineGame = { mode, difficulty, side ->
          viewModel.startOfflineGame(mode, difficulty, side)
          navController.navigate(ROUTE_OFFLINE_GAME) { launchSingleTop = true }
        },
        onOpenRules = { showRulesSheet = true },
        onToggleAllowFlying = { viewModel.setAllowFlying(it) },
        onToggleHaptics = { viewModel.toggleHaptics() },
        onToggleSoundEffects = { viewModel.setSoundEffectsEnabled(it) },
        onSelectThemeMode = { viewModel.setThemeMode(it) },
        onCycleTheme = { viewModel.cycleThemeMode() },
        onSignOut = {
          viewModel.leaveOnlineRoom()
          signOut(credentialManager = credentialManager, scope = scope)
        },
      )
    }

    composable(ROUTE_ONLINE_GAME) {
      val stateToRender = onlineGameState ?: offlineGameState
      val opponentUid = activeRoom?.opponentUid(currentUserId).orEmpty()
      val isOppFriend = opponentUid.isNotBlank() && friends.any { it.uid == opponentUid }
      GameScreen(
        gameState = stateToRender,
        onlineRoom = activeRoom,
        currentUserId = currentUserId,
        localDisplayName = displayName,
        settings = settings,
        canUndo = false,
        soundCues = viewModel.soundCues,
        isOpponentFriend = isOppFriend,
        roomMessages = roomMessages,
        onVertexTapped = { viewModel.onOnlineVertexTapped(it) },
        onUndo = {},
        onRestart = {},
        onResign = { viewModel.resignOnlineMatch() },
        onSendEmote = { viewModel.sendEmote(it) },
        onAddOpponentFriend = { viewModel.addCurrentOpponentAsFriend() },
        onSendChatMessage = { viewModel.sendRoomChatMessage(it) },
        onRematch = { viewModel.requestRematch() },
        onBackToHome = {
          viewModel.leaveOnlineRoom()
          navController.popBackStack()
        },
        onOpenRules = { showRulesSheet = true },
        onToggleHaptics = { viewModel.toggleHaptics() },
        onCycleTheme = { viewModel.cycleThemeMode() },
      )
    }

    composable(ROUTE_OFFLINE_GAME) {
      GameScreen(
        gameState = offlineGameState,
        onlineRoom = null,
        currentUserId = currentUserId,
        localDisplayName = displayName,
        settings = settings,
        canUndo = canUndo,
        soundCues = viewModel.soundCues,
        onVertexTapped = { viewModel.onOfflineVertexTapped(it) },
        onUndo = { viewModel.undoOffline() },
        onRestart = { viewModel.restartOfflineGame() },
        onResign = {},
        onSendEmote = {},
        onRematch = {},
        onBackToHome = { navController.popBackStack() },
        onOpenRules = { showRulesSheet = true },
        onToggleHaptics = { viewModel.toggleHaptics() },
        onCycleTheme = { viewModel.cycleThemeMode() },
      )
    }
  }

  if (showRulesSheet) {
    HowToPlaySheet(onDismiss = { showRulesSheet = false })
  }
}
