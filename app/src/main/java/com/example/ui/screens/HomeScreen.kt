package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ALL_ACHIEVEMENTS
import com.example.data.BoardSkin
import com.example.data.DirectChatThread
import com.example.data.DirectMessageRecord
import com.example.data.FriendRecord
import com.example.data.MATCH_STAKES
import com.example.data.MillsRoom
import com.example.data.MillsSettings
import com.example.data.UserProfile
import com.example.game.AiDifficulty
import com.example.game.GameMode
import com.example.game.Player
import com.example.ui.components.IsometricMillsBoard
import com.example.ui.theme.AccentAmberGold
import com.example.ui.theme.AccentBlueStar
import com.example.ui.theme.AccentGreenCoin
import com.example.ui.theme.AccentOrangeFlame
import com.example.ui.theme.IvoryPieceBase
import com.example.ui.theme.IvoryPieceEdge
import com.example.ui.theme.MillGoldGlow
import com.example.ui.theme.NavPillBackground
import com.example.ui.theme.ObsidianPieceBase
import com.example.ui.theme.ObsidianPieceHighlight
import com.example.ui.theme.SlateButton
import com.example.ui.theme.SlateSurface
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  isSignedIn: Boolean,
  currentUserId: String?,
  userProfile: UserProfile?,
  displayName: String,
  myRooms: List<MillsRoom>,
  friends: List<FriendRecord> = emptyList(),
  directChats: List<DirectChatThread> = emptyList(),
  activeDirectMessages: List<DirectMessageRecord> = emptyList(),
  settings: MillsSettings,
  isBusy: Boolean,
  errorMessage: String?,
  onDismissError: () -> Unit,
  onRequireSignIn: () -> Unit,
  onAuthSuccess: () -> Unit,
  onUpdateNickname: (String) -> Unit,
  onSelectFlag: (String) -> Unit,
  onSelectAvatar: (Int) -> Unit,
  onSelectStake: (Int) -> Unit,
  onClaimBonusCoins: () -> Unit,
  onClaimDailyStreak: () -> Unit,
  onClaimFreeCoins: () -> Unit,
  onUnlockPro: () -> Unit,
  onSelectOrBuySkin: (BoardSkin) -> Unit,
  onAddFriend: (uid: String, name: String, flag: String, avatarIndex: Int, elo: Int) -> Unit = { _, _, _, _, _ -> },
  onRemoveFriend: (String) -> Unit = {},
  onOpenDirectChatPeer: (String?) -> Unit = {},
  onSendDirectMessage: (FriendRecord, String) -> Unit = { _, _ -> },
  onChallengeFriend: (FriendRecord) -> Unit = {},
  onCreateFriendRoom: () -> Unit,
  onJoinFriendRoom: (String) -> Unit,
  onQuickMatch: () -> Unit,
  onResumeRoom: (String) -> Unit,
  onStartOfflineGame: (GameMode, AiDifficulty, Player) -> Unit,
  onOpenRules: () -> Unit,
  onToggleAllowFlying: (Boolean) -> Unit,
  onToggleHaptics: () -> Unit,
  onCycleTheme: () -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var showOnlineSheet by remember { mutableStateOf(false) }
  var showOfflineSheet by remember { mutableStateOf(false) }
  var showProfileSheet by remember { mutableStateOf(false) }
  var showEditProfileDialog by remember { mutableStateOf(false) }
  var showShopSheet by remember { mutableStateOf(false) }
  var showStreakDialog by remember { mutableStateOf(false) }
  var chattingFriend by remember { mutableStateOf<FriendRecord?>(null) }

  val openChatWithFriend: (FriendRecord) -> Unit = { friend ->
    onOpenDirectChatPeer(friend.uid)
    chattingFriend = friend
  }

  val starsCount =
    if (userProfile != null) {
      (((userProfile.rating - 1000L).coerceAtLeast(0L) + userProfile.wins * 15L).toInt())
        .coerceAtLeast(settings.localPoints)
    } else {
      settings.localPoints
    }
  val eloRating =
    if (userProfile != null) {
      userProfile.rating.toInt().coerceAtLeast(settings.localElo.roundToInt())
    } else {
      settings.localElo.roundToInt()
    }
  val coinsCount = settings.coins
  val streakCount = settings.dailyStreakDays

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (errorMessage != null) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.error.copy(alpha = 0.18f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
          modifier =
            Modifier.widthIn(max = 520.dp)
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 6.dp)
              .clickable { onDismissError() },
        ) {
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      Box(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        when (selectedTab) {
          0 ->
            HomeMainTab(
              displayName = displayName,
              flag = settings.countryFlag,
              avatarIndex = settings.avatarIndex,
              proUnlocked = settings.proUnlocked,
              canClaimStreak = settings.canClaimDailyStreakToday,
              starsCount = starsCount,
              coinsCount = coinsCount,
              streakCount = streakCount,
              isSignedIn = isSignedIn,
              onPlayOnlineClick = {
                if (isSignedIn) showOnlineSheet = true else onRequireSignIn()
              },
              onPlayOfflineClick = { showOfflineSheet = true },
              onShopClick = { showShopSheet = true },
              onShareInviteClick = {
                if (isSignedIn) onCreateFriendRoom() else onRequireSignIn()
              },
              onRulesClick = onOpenRules,
              onStreakClick = { showStreakDialog = true },
              onProfileClick = { showProfileSheet = true },
            )

          1 ->
            MessagesInboxTab(
              isSignedIn = isSignedIn,
              currentUserId = currentUserId,
              friends = friends,
              recentGames = settings.recentGames,
              directChats = directChats,
              localMessages = settings.directMessages,
              onOpenChat = openChatWithFriend,
              onAddAndChatRecent = { rec ->
                val f = buildRecentOpponentFriend(rec)
                onAddFriend(f.uid, f.name, f.flag, f.avatarIndex, f.elo)
                f
              },
              onQuickMatch = onQuickMatch,
            )

          2 ->
            FriendsAndRoomsTab(
              isSignedIn = isSignedIn,
              currentUserId = currentUserId,
              displayName = displayName,
              friends = friends,
              recentGames = settings.recentGames,
              myRooms = myRooms,
              isBusy = isBusy,
              onAuthSuccess = onAuthSuccess,
              onAddFriend = onAddFriend,
              onRemoveFriend = onRemoveFriend,
              onOpenChat = openChatWithFriend,
              onChallengeFriend = onChallengeFriend,
              onCreateFriendRoom = onCreateFriendRoom,
              onJoinFriendRoom = onJoinFriendRoom,
              onQuickMatch = onQuickMatch,
              onResumeRoom = onResumeRoom,
            )

          3 ->
            StatsLeaderboardTab(
              isSignedIn = isSignedIn,
              displayName = displayName,
              flag = settings.countryFlag,
              userProfile = userProfile,
              settings = settings,
              starsCount = starsCount,
              eloRating = eloRating,
              onOpenFullProfile = { showProfileSheet = true },
              onOpenDailyStreak = { showStreakDialog = true },
              onRequireSignIn = onRequireSignIn,
            )

          4 ->
            SettingsTab(
              isSignedIn = isSignedIn,
              displayName = displayName,
              flag = settings.countryFlag,
              settings = settings,
              onEditProfile = { showEditProfileDialog = true },
              onOpenShop = { showShopSheet = true },
              onToggleAllowFlying = onToggleAllowFlying,
              onToggleHaptics = onToggleHaptics,
              onCycleTheme = onCycleTheme,
              onOpenRules = onOpenRules,
              onRequireSignIn = onRequireSignIn,
              onSignOut = onSignOut,
            )
        }
      }

      // Floating Rounded 5-Tab Bottom Navigation Bar
      FloatingBottomNavBar(
        selectedTab = selectedTab,
        onTabSelected = { selectedTab = it },
        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      )
    }
  }

  if (showOnlineSheet) {
    PlayOnlineSheet(
      isBusy = isBusy,
      settings = settings,
      onSelectStake = onSelectStake,
      onDismiss = { showOnlineSheet = false },
      onQuickMatch = {
        showOnlineSheet = false
        onQuickMatch()
      },
      onCreateFriendRoom = {
        showOnlineSheet = false
        onCreateFriendRoom()
      },
      onJoinFriendRoom = { input ->
        showOnlineSheet = false
        onJoinFriendRoom(input)
      },
    )
  }

  if (showOfflineSheet) {
    PlayOfflineSheet(
      settings = settings,
      onSelectStake = onSelectStake,
      onDismiss = { showOfflineSheet = false },
      onStartOffline = { mode, diff, side ->
        showOfflineSheet = false
        onStartOfflineGame(mode, diff, side)
      },
    )
  }

  if (showProfileSheet) {
    val friendUids = remember(friends) { friends.map { it.uid }.toSet() }
    ProfileSheet(
      displayName = displayName,
      settings = settings,
      userProfile = userProfile,
      isSignedIn = isSignedIn,
      pointsCount = starsCount,
      eloRating = eloRating,
      friendUids = friendUids,
      onAddFriendFromRecent = { rec ->
        val f = buildRecentOpponentFriend(rec)
        onAddFriend(f.uid, f.name, f.flag, f.avatarIndex, f.elo)
      },
      onMessageFriendFromRecent = { rec ->
        val f = buildRecentOpponentFriend(rec)
        onAddFriend(f.uid, f.name, f.flag, f.avatarIndex, f.elo)
        openChatWithFriend(f)
      },
      onDismiss = { showProfileSheet = false },
      onOpenSettings = { selectedTab = 4 },
      onOpenPlay = { showOfflineSheet = true },
      onOpenShop = { showShopSheet = true },
      onOpenDailyStreak = { showStreakDialog = true },
      onShareInvite = {
        if (isSignedIn) onCreateFriendRoom() else onRequireSignIn()
      },
      onSaveProfile = { newName, newFlag, newAvatarIdx ->
        onUpdateNickname(newName)
        onSelectFlag(newFlag)
        onSelectAvatar(newAvatarIdx)
      },
      onRequireSignIn = {
        showProfileSheet = false
        onRequireSignIn()
      },
    )
  }

  chattingFriend?.let { friend ->
    val peerMessages =
      if (isSignedIn) activeDirectMessages
      else settings.directMessages.filter { it.friendUid == friend.uid }
    DirectChatSheet(
      friend = friend,
      currentUserId = currentUserId ?: "local",
      isSignedIn = isSignedIn,
      messages = peerMessages,
      onSendMessage = { text -> onSendDirectMessage(friend, text) },
      onChallengeFriend = {
        chattingFriend = null
        onOpenDirectChatPeer(null)
        onChallengeFriend(friend)
      },
      onDismiss = {
        chattingFriend = null
        onOpenDirectChatPeer(null)
      },
    )
  }

  if (showShopSheet) {
    ShopSheet(
      settings = settings,
      onDismiss = { showShopSheet = false },
      onUnlockPro = onUnlockPro,
      onSelectOrBuySkin = onSelectOrBuySkin,
      onSelectStake = onSelectStake,
      onClaimFreeCoins = onClaimFreeCoins,
      onOpenDailyStreak = { showStreakDialog = true },
    )
  }

  if (showStreakDialog) {
    DailyStreakDialog(
      settings = settings,
      onDismiss = { showStreakDialog = false },
      onCollect = onClaimDailyStreak,
    )
  }

  if (showEditProfileDialog) {
    EditProfileModal(
      initialName = displayName,
      initialFlag = settings.countryFlag,
      initialAvatarIndex = settings.avatarIndex,
      isSignedIn = isSignedIn,
      onDismiss = { showEditProfileDialog = false },
      onSave = { newName, newFlag, newAvatarIdx ->
        showEditProfileDialog = false
        onUpdateNickname(newName)
        onSelectFlag(newFlag)
        onSelectAvatar(newAvatarIdx)
      },
      onSignInClick = {
        showEditProfileDialog = false
        onRequireSignIn()
      },
    )
  }
}

@Composable
private fun HomeMainTab(
  displayName: String,
  flag: String,
  avatarIndex: Int,
  proUnlocked: Boolean,
  canClaimStreak: Boolean,
  starsCount: Int,
  coinsCount: Int,
  streakCount: Int,
  isSignedIn: Boolean,
  onPlayOnlineClick: () -> Unit,
  onPlayOfflineClick: () -> Unit,
  onShopClick: () -> Unit,
  onShareInviteClick: () -> Unit,
  onRulesClick: () -> Unit,
  onStreakClick: () -> Unit,
  onProfileClick: () -> Unit,
) {
  Column(
    modifier = Modifier.widthIn(max = 520.dp).fillMaxSize().verticalScroll(rememberScrollState()),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    // Subtle top accent handle
    Box(
      modifier =
        Modifier.padding(top = 8.dp)
          .width(42.dp)
          .height(4.dp)
          .clip(CircleShape)
          .background(AccentBlueStar.copy(alpha = 0.85f))
    )

    // Center hero block: Isometric 3D Board + MILLS + Play online + Play offline + 3 icons
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
      modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
      IsometricMillsBoard(
        modifier = Modifier.size(width = 240.dp, height = 164.dp),
      )

      Text(
        text = "M I L L S",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = 5.sp,
        color = Color.White,
      )

      Spacer(modifier = Modifier.height(2.dp))

      // Play online pill button
      Surface(
        onClick = onPlayOnlineClick,
        shape = RoundedCornerShape(28.dp),
        color = SlateButton,
        shadowElevation = 8.dp,
        modifier = Modifier.width(248.dp).height(52.dp).testTag("play_online_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = "Play online",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
          )
        }
      }

      // Play offline pill button
      Surface(
        onClick = onPlayOfflineClick,
        shape = RoundedCornerShape(28.dp),
        color = SlateButton,
        shadowElevation = 8.dp,
        modifier = Modifier.width(248.dp).height(52.dp).testTag("play_offline_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = "Play offline",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      // 3 Quick Action Icons row (Shop & Themes, Share Invite, Rules)
      Row(
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onShopClick,
          modifier = Modifier.size(48.dp).testTag("home_theme_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.ShoppingCart,
            contentDescription = "Open Shop and Board Themes",
            tint = Color.White,
            modifier = Modifier.size(28.dp),
          )
        }

        IconButton(
          onClick = onShareInviteClick,
          modifier = Modifier.size(48.dp).testTag("home_share_invite_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Share,
            contentDescription = "Create and share friend invite",
            tint = Color.White,
            modifier = Modifier.size(28.dp),
          )
        }

        IconButton(
          onClick = onRulesClick,
          modifier = Modifier.size(48.dp).testTag("home_rules_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
            contentDescription = "How to play Mills",
            tint = Color.White,
            modifier = Modifier.size(28.dp),
          )
        }
      }
    }

    // Bottom Player Profile Card
    Surface(
      shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 22.dp, bottomEnd = 22.dp),
      color = SlateSurface,
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 10.dp)
          .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 22.dp, bottomEnd = 22.dp))
          .clickable { onProfileClick() }
          .testTag("profile_card"),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Box(modifier = Modifier.size(76.dp)) {
          PlayerAvatarGraphic(
            avatarIndex = avatarIndex,
            displayName = displayName,
            size = 72.dp,
            borderWidth = 3.5.dp,
          )
          Surface(
            shape = RoundedCornerShape(4.dp),
            color = Color.White.copy(alpha = 0.92f),
            shadowElevation = 2.dp,
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 2.dp, y = (-2).dp),
          ) {
            Text(
              text = flag,
              fontSize = 14.sp,
              modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.dp),
            )
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = displayName,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (proUnlocked) {
              Surface(
                shape = RoundedCornerShape(50),
                color = AccentAmberGold,
              ) {
                Text(
                  text = "PRO",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = Color(0xFF281A04),
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            } else if (!isSignedIn) {
              Surface(
                shape = RoundedCornerShape(50),
                color = AccentBlueStar.copy(alpha = 0.25f),
              ) {
                Text(
                  text = "Guest",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFFBFD4FF),
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ProfileMetric(
              value = starsCount.toString(),
              valueColor = AccentBlueStar,
              icon = Icons.Filled.Star,
              iconColor = AccentBlueStar,
            )
            ProfileMetric(
              value = coinsCount.toString(),
              valueColor = AccentGreenCoin,
              icon = Icons.Filled.MonetizationOn,
              iconColor = AccentGreenCoin,
            )
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(10.dp))
                  .clickable { onStreakClick() }
                  .padding(horizontal = 4.dp, vertical = 2.dp)
                  .testTag("home_streak_button"),
            ) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                ProfileMetric(
                  value = streakCount.toString(),
                  valueColor = AccentOrangeFlame,
                  icon = Icons.Filled.LocalFireDepartment,
                  iconColor = AccentOrangeFlame,
                )
                if (canClaimStreak) {
                  Box(
                    modifier =
                      Modifier.size(7.dp).clip(CircleShape).background(AccentAmberGold)
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ProfileMetric(
  value: String,
  valueColor: Color,
  icon: ImageVector,
  iconColor: Color,
) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = valueColor,
    )
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = iconColor,
      modifier = Modifier.size(16.dp),
    )
  }
}

@Composable
private fun FloatingBottomNavBar(
  selectedTab: Int,
  onTabSelected: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tabs =
    listOf(
      Icons.Filled.Home to "Home",
      Icons.Filled.ChatBubble to "Messages",
      Icons.Filled.Group to "Friends",
      Icons.Filled.EmojiEvents to "Stats",
      Icons.Filled.Settings to "Settings",
    )

  Surface(
    shape = RoundedCornerShape(30.dp),
    color = NavPillBackground,
    shadowElevation = 6.dp,
    modifier = modifier.height(58.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      tabs.forEachIndexed { index, (icon, label) ->
        val selected = index == selectedTab
        Box(
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .testTag("nav_tab_$index")
              .clickable { onTabSelected(index) },
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(
              imageVector = icon,
              contentDescription = label,
              tint = if (selected) Color(0xFF111111) else Color(0xFF474747),
              modifier = Modifier.size(25.dp),
            )
            if (selected) {
              Box(
                modifier =
                  Modifier.size(5.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF111111))
              )
            }
          }
        }
      }
    }
  }
}



@Composable
private fun StatsLeaderboardTab(
  isSignedIn: Boolean,
  displayName: String,
  flag: String,
  userProfile: UserProfile?,
  settings: MillsSettings,
  starsCount: Int,
  eloRating: Int,
  onOpenFullProfile: () -> Unit,
  onOpenDailyStreak: () -> Unit,
  onRequireSignIn: () -> Unit,
) {
  Column(
    modifier =
      Modifier.widthIn(max = 520.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Text(
      text = "Stats & Trophies",
      style = MaterialTheme.typography.headlineSmall,
      color = Color.White,
    )

    Surface(
      shape = RoundedCornerShape(20.dp),
      color = SlateSurface,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "$flag $displayName",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
          Surface(
            shape = RoundedCornerShape(50),
            color = SlateButton,
          ) {
            Text(
              text = "$eloRating ELO",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MillGoldGlow,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          StatPill("Points", starsCount.toString(), AccentBlueStar)
          StatPill("Coins", settings.coins.toString(), AccentGreenCoin)
          StatPill("Streak", "${settings.dailyStreakDays}d", AccentOrangeFlame)
          StatPill(
            "Badges",
            "${settings.unlockedAchievements.size}/${ALL_ACHIEVEMENTS.size}",
            MillGoldGlow,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onOpenFullProfile,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.weight(1f).testTag("open_full_profile_button"),
          ) {
            Text("Full Profile & Rankings")
          }
          OutlinedButton(
            onClick = onOpenDailyStreak,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentOrangeFlame),
          ) {
            Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Streak")
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
          text = "Online Career",
          style = MaterialTheme.typography.titleMedium,
          color = Color.White,
        )
        if (isSignedIn && userProfile != null) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            StatPill("Wins", userProfile.wins.toString(), AccentGreenCoin)
            StatPill("Losses", userProfile.losses.toString(), MaterialTheme.colorScheme.error)
            StatPill("Rating", userProfile.rating.toString(), MillGoldGlow)
          }
        } else {
          OutlinedButton(
            onClick = onRequireSignIn,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Sign in with Google to sync online stats")
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
          text = "Offline Practice",
          style = MaterialTheme.typography.titleMedium,
          color = Color.White,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          StatPill("Bot Wins", settings.aiWins.toString(), AccentBlueStar)
          StatPill("Bot Losses", settings.aiLosses.toString(), MaterialTheme.colorScheme.onSurfaceVariant)
          StatPill("2P Games", settings.pvpGames.toString(), MillGoldGlow)
        }
      }
    }
  }
}

@Composable
private fun StatPill(label: String, value: String, color: Color) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      color = color,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun SettingsTab(
  isSignedIn: Boolean,
  displayName: String,
  flag: String,
  settings: MillsSettings,
  onEditProfile: () -> Unit,
  onOpenShop: () -> Unit,
  onToggleAllowFlying: (Boolean) -> Unit,
  onToggleHaptics: () -> Unit,
  onCycleTheme: () -> Unit,
  onOpenRules: () -> Unit,
  onRequireSignIn: () -> Unit,
  onSignOut: () -> Unit,
) {
  Column(
    modifier =
      Modifier.widthIn(max = 520.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(
      text = "Settings",
      style = MaterialTheme.typography.headlineSmall,
      color = Color.White,
    )

    Surface(
      shape = RoundedCornerShape(20.dp),
      color = SlateSurface,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth().clickable { onEditProfile() }.padding(vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text("Player Name, Avatar & Country", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(
              "$flag $displayName",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text("Edit", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
          modifier = Modifier.fillMaxWidth().clickable { onOpenShop() }.padding(vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.ShoppingCart, contentDescription = null, tint = Color.White)
            Column {
              Text("Board Skin & Match Stakes", style = MaterialTheme.typography.titleMedium, color = Color.White)
              Text(
                "${settings.boardSkin.title} • ${if (settings.matchStake == 0) "Free" else "${settings.matchStake} Coins"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Text("Shop", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text("Flying Rule (3 pieces)", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(
              "Jump to any empty point with 3 pieces",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(checked = settings.allowFlying, onCheckedChange = onToggleAllowFlying)
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text("Haptic Feedback", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(
              "Tactile vibration on moves & mills",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(checked = settings.hapticsEnabled, onCheckedChange = { onToggleHaptics() })
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
          modifier = Modifier.fillMaxWidth().clickable { onCycleTheme() }.padding(vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Palette, contentDescription = null, tint = Color.White)
            Text("App Appearance", style = MaterialTheme.typography.titleMedium, color = Color.White)
          }
          Text(
            if (settings.darkThemeOverride == false) "Warm Light" else "Classic Slate",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
          modifier = Modifier.fillMaxWidth().clickable { onOpenRules() }.padding(vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = Color.White)
            Text("How to Play Mills", style = MaterialTheme.typography.titleMedium, color = Color.White)
          }
          Text("View", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
      }
    }

    if (isSignedIn) {
      OutlinedButton(
        onClick = onSignOut,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text("Sign out of Google")
      }
    } else {
      Button(
        onClick = onRequireSignIn,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp),
      ) {
        Text("Sign in with Google")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayOnlineSheet(
  isBusy: Boolean,
  settings: MillsSettings,
  onSelectStake: (Int) -> Unit,
  onDismiss: () -> Unit,
  onQuickMatch: () -> Unit,
  onCreateFriendRoom: () -> Unit,
  onJoinFriendRoom: (String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var codeText by remember { mutableStateOf("") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 26.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Play Online",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      StakeSelectorRow(
        selectedStake = settings.matchStake,
        availableCoins = settings.coins,
        onSelectStake = onSelectStake,
      )

      Button(
        onClick = onQuickMatch,
        enabled = !isBusy,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sheet_quick_match_button"),
      ) {
        Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text("Online Quick Match")
      }

      OutlinedButton(
        onClick = onCreateFriendRoom,
        enabled = !isBusy,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sheet_create_friend_button"),
      ) {
        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text("Play with Friend (Share Link)")
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = codeText,
          onValueChange = { codeText = it },
          placeholder = { Text("Paste friend link or room code") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f),
        )
        Button(
          onClick = { onJoinFriendRoom(codeText) },
          enabled = !isBusy && codeText.isNotBlank(),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.height(54.dp),
        ) {
          Text("Join")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayOfflineSheet(
  settings: MillsSettings,
  onSelectStake: (Int) -> Unit,
  onDismiss: () -> Unit,
  onStartOffline: (GameMode, AiDifficulty, Player) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedDifficulty by remember { mutableStateOf(AiDifficulty.MEDIUM) }
  var selectedSide by remember { mutableStateOf(Player.IVORY) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 26.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Play Offline",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Text(
        text = "Bot Difficulty",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AiDifficulty.entries.forEach { diff ->
          val selected = diff == selectedDifficulty
          Surface(
            shape = RoundedCornerShape(12.dp),
            color =
              if (selected) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceVariant,
            border =
              BorderStroke(
                if (selected) 1.5.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
              ),
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable { selectedDifficulty = diff },
          ) {
            Column(
              modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(diff.label, style = MaterialTheme.typography.labelLarge, color = Color.White)
              Text(
                diff.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      }

      StakeSelectorRow(
        selectedStake = settings.matchStake,
        availableCoins = settings.coins,
        onSelectStake = onSelectStake,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Your Pieces", style = MaterialTheme.typography.labelLarge, color = Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          SideChip("White (1st)", Player.IVORY, selectedSide == Player.IVORY, { selectedSide = Player.IVORY }, "side_ivory")
          SideChip("Black (2nd)", Player.OBSIDIAN, selectedSide == Player.OBSIDIAN, { selectedSide = Player.OBSIDIAN }, "side_obsidian")
        }
      }

      Button(
        onClick = { onStartOffline(GameMode.VS_AI, selectedDifficulty, selectedSide) },
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("play_vs_ai_button"),
      ) {
        Icon(Icons.Filled.SmartToy, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text("Play vs Computer")
      }

      OutlinedButton(
        onClick = { onStartOffline(GameMode.PASS_AND_PLAY, selectedDifficulty, Player.IVORY) },
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("play_pass_and_play_button"),
      ) {
        Icon(Icons.Filled.Group, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text("Pass & Play (2 Players)")
      }
    }
  }
}

@Composable
private fun StakeSelectorRow(
  selectedStake: Int,
  availableCoins: Int,
  onSelectStake: (Int) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = "Match Stake",
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      MATCH_STAKES.forEach { stake ->
        val selected = selectedStake == stake
        val enabled = stake == 0 || stake <= availableCoins
        Surface(
          onClick = { onSelectStake(stake) },
          enabled = enabled,
          shape = RoundedCornerShape(50),
          color =
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = if (stake == 0) "Free" else "$stake 🪙",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color =
              when {
                selected -> MaterialTheme.colorScheme.onPrimary
                enabled -> Color.White
                else -> Color.Gray
              },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun SideChip(
  label: String,
  player: Player,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
    border =
      BorderStroke(
        width = if (selected) 1.5.dp else 1.dp,
        color =
          if (selected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier = Modifier.testTag(testTag).clip(RoundedCornerShape(50)).clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(14.dp)
            .clip(CircleShape)
            .background(if (player == Player.IVORY) IvoryPieceBase else ObsidianPieceBase)
            .border(
              1.dp,
              if (player == Player.IVORY) IvoryPieceEdge else ObsidianPieceHighlight,
              CircleShape,
            )
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
      )
    }
  }
}
