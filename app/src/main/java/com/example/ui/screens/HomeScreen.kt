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
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MillsRoom
import com.example.data.MillsSettings
import com.example.data.UserProfile
import com.example.game.AiDifficulty
import com.example.game.GameMode
import com.example.game.Player
import com.example.ui.GoogleSignInButton
import com.example.ui.components.IsometricMillsBoard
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

private val FLAG_CHOICES = listOf("🇮🇳", "🇺🇸", "🇬🇧", "🇩🇪", "🇧🇷", "🇯🇵", "🇨🇦", "🇦🇺")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  isSignedIn: Boolean,
  currentUserId: String?,
  userProfile: UserProfile?,
  displayName: String,
  myRooms: List<MillsRoom>,
  settings: MillsSettings,
  isBusy: Boolean,
  errorMessage: String?,
  onDismissError: () -> Unit,
  onRequireSignIn: () -> Unit,
  onAuthSuccess: () -> Unit,
  onUpdateNickname: (String) -> Unit,
  onSelectFlag: (String) -> Unit,
  onClaimBonusCoins: () -> Unit,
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
  var showEditProfileDialog by remember { mutableStateOf(false) }

  val starsCount =
    if (userProfile != null) {
      ((userProfile.rating - 950L).coerceAtLeast(0L) + userProfile.wins * 12L).toInt()
    } else {
      settings.aiWins * 10
    }
  val coinsCount = settings.coins
  val streakCount = settings.winStreak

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
              starsCount = starsCount,
              coinsCount = coinsCount,
              streakCount = streakCount,
              isSignedIn = isSignedIn,
              onPlayOnlineClick = {
                if (isSignedIn) showOnlineSheet = true else onRequireSignIn()
              },
              onPlayOfflineClick = { showOfflineSheet = true },
              onThemeClick = onCycleTheme,
              onShareInviteClick = {
                if (isSignedIn) onCreateFriendRoom() else onRequireSignIn()
              },
              onBonusOrRulesClick = {
                onClaimBonusCoins()
                onOpenRules()
              },
              onProfileClick = { showEditProfileDialog = true },
            )

          1,
          2 ->
            SocialMultiplayerTab(
              isFriendsTab = selectedTab == 2,
              isSignedIn = isSignedIn,
              currentUserId = currentUserId,
              displayName = displayName,
              myRooms = myRooms,
              isBusy = isBusy,
              onAuthSuccess = onAuthSuccess,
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
              onRequireSignIn = onRequireSignIn,
            )

          4 ->
            SettingsTab(
              isSignedIn = isSignedIn,
              displayName = displayName,
              flag = settings.countryFlag,
              settings = settings,
              onEditProfile = { showEditProfileDialog = true },
              onToggleAllowFlying = onToggleAllowFlying,
              onToggleHaptics = onToggleHaptics,
              onCycleTheme = onCycleTheme,
              onOpenRules = onOpenRules,
              onRequireSignIn = onRequireSignIn,
              onSignOut = onSignOut,
            )
        }
      }

      // Floating Rounded 5-Tab Bottom Navigation Bar (matches screenshot)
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
      onDismiss = { showOfflineSheet = false },
      onStartOffline = { mode, diff, side ->
        showOfflineSheet = false
        onStartOfflineGame(mode, diff, side)
      },
    )
  }

  if (showEditProfileDialog) {
    EditProfileDialog(
      initialName = displayName,
      initialFlag = settings.countryFlag,
      isSignedIn = isSignedIn,
      onDismiss = { showEditProfileDialog = false },
      onSave = { newName, newFlag ->
        showEditProfileDialog = false
        onUpdateNickname(newName)
        onSelectFlag(newFlag)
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
  starsCount: Int,
  coinsCount: Int,
  streakCount: Int,
  isSignedIn: Boolean,
  onPlayOnlineClick: () -> Unit,
  onPlayOfflineClick: () -> Unit,
  onThemeClick: () -> Unit,
  onShareInviteClick: () -> Unit,
  onBonusOrRulesClick: () -> Unit,
  onProfileClick: () -> Unit,
) {
  Column(
    modifier = Modifier.widthIn(max = 520.dp).fillMaxSize().verticalScroll(rememberScrollState()),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    // Subtle top accent handle like screenshot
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

      // 3 Quick Action Icons row (Theme/Shop, Share Invite, Rules/Bonus)
      Row(
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onThemeClick,
          modifier = Modifier.size(48.dp).testTag("home_theme_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.ShoppingCart,
            contentDescription = "Switch board style",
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
          onClick = onBonusOrRulesClick,
          modifier = Modifier.size(48.dp).testTag("home_rules_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
            contentDescription = "How to play and bonus",
            tint = Color.White,
            modifier = Modifier.size(28.dp),
          )
        }
      }
    }

    // Bottom Player Profile Card (exact CoolPlay layout: circular white-ring avatar + flag + name + ⭐ 🪙 🔥)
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
          Box(
            modifier =
              Modifier.size(72.dp)
                .clip(CircleShape)
                .background(
                  Brush.linearGradient(
                    listOf(Color(0xFF8FB878), Color(0xFF4F7B47), Color(0xFF2F4E30))
                  )
                )
                .border(3.5.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "G",
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
          }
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
            if (!isSignedIn) {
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
            ProfileMetric(
              value = streakCount.toString(),
              valueColor = AccentOrangeFlame,
              icon = Icons.Filled.LocalFireDepartment,
              iconColor = AccentOrangeFlame,
            )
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
      Icons.Filled.ChatBubble to "Matches",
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
private fun SocialMultiplayerTab(
  isFriendsTab: Boolean,
  isSignedIn: Boolean,
  currentUserId: String?,
  displayName: String,
  myRooms: List<MillsRoom>,
  isBusy: Boolean,
  onAuthSuccess: () -> Unit,
  onCreateFriendRoom: () -> Unit,
  onJoinFriendRoom: (String) -> Unit,
  onQuickMatch: () -> Unit,
  onResumeRoom: (String) -> Unit,
) {
  var joinInput by remember { mutableStateOf("") }

  Column(
    modifier =
      Modifier.widthIn(max = 520.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Text(
      text = if (isFriendsTab) "Play with Friends" else "Online Rooms & Invites",
      style = MaterialTheme.typography.headlineSmall,
      color = Color.White,
    )

    if (!isSignedIn) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Text(
            text = "Sign in to Play Live",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
          Text(
            text =
              "Sign in with Google to invite friends with a shareable link (\"Hi 👋 Let's play Mills together! In the game I'm $displayName.\") or join online rooms.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          GoogleSignInButton(onAuthSuccess = onAuthSuccess)
        }
      }
    } else {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = SlateSurface,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Invite a Friend",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
          Text(
            text = "In the game I'm $displayName — create a room and share the invite link.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Button(
            onClick = onCreateFriendRoom,
            enabled = !isBusy,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_friend_room_button"),
          ) {
            if (isBusy) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
              )
            } else {
              Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.size(8.dp))
              Text("Create Room & Share Invite")
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = joinInput,
              onValueChange = { joinInput = it },
              placeholder = { Text("Paste link or room code") },
              singleLine = true,
              leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.weight(1f).testTag("join_room_input"),
            )
            Button(
              onClick = { onJoinFriendRoom(joinInput) },
              enabled = !isBusy && joinInput.isNotBlank(),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.height(54.dp).testTag("join_room_button"),
            ) {
              Text("Join")
            }
          }

          OutlinedButton(
            onClick = onQuickMatch,
            enabled = !isBusy,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("quick_match_button"),
          ) {
            Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text("Online Quick Match")
          }
        }
      }

      if (myRooms.isNotEmpty() && currentUserId != null) {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = SlateSurface,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Your Rooms",
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
            )
            myRooms.forEach { room ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = SlateButton,
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onResumeRoom(room.id) },
              ) {
                Row(
                  modifier = Modifier.padding(14.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column {
                    Text(
                      text = "Room ${room.id} • vs ${room.opponentName(currentUserId)}",
                      style = MaterialTheme.typography.titleSmall,
                      color = Color.White,
                    )
                    Text(
                      text = room.status.replaceFirstChar { it.uppercase() },
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Text(
                    text = if (room.status in listOf("waiting", "playing")) "Open" else "View",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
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
private fun StatsLeaderboardTab(
  isSignedIn: Boolean,
  displayName: String,
  flag: String,
  userProfile: UserProfile?,
  settings: MillsSettings,
  starsCount: Int,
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
        Text(
          text = "$flag $displayName",
          style = MaterialTheme.typography.titleLarge,
          color = Color.White,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          StatPill("Stars", starsCount.toString(), AccentBlueStar)
          StatPill("Coins", settings.coins.toString(), AccentGreenCoin)
          StatPill("Streak", settings.winStreak.toString(), AccentOrangeFlame)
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
            Text("Player Name & Flag", style = MaterialTheme.typography.titleMedium, color = Color.White)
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
            Text("Board & UI Theme", style = MaterialTheme.typography.titleMedium, color = Color.White)
          }
          Text(
            if (settings.darkThemeOverride == false) "Walnut Light" else "Classic Slate",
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
private fun EditProfileDialog(
  initialName: String,
  initialFlag: String,
  isSignedIn: Boolean,
  onDismiss: () -> Unit,
  onSave: (String, String) -> Unit,
  onSignInClick: () -> Unit,
) {
  var nameText by remember { mutableStateOf(initialName) }
  var selectedFlag by remember { mutableStateOf(initialFlag) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Player Profile") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = nameText,
          onValueChange = { if (it.length <= 24) nameText = it },
          label = { Text("Game Name (e.g. govind)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("nickname_input"),
        )
        Text("Country Flag", style = MaterialTheme.typography.labelMedium)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          FLAG_CHOICES.forEach { flag ->
            val selected = flag == selectedFlag
            Surface(
              shape = RoundedCornerShape(8.dp),
              color =
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                else Color.Transparent,
              border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
              modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { selectedFlag = flag },
            ) {
              Text(flag, fontSize = 18.sp, modifier = Modifier.padding(4.dp))
            }
          }
        }
        if (!isSignedIn) {
          OutlinedButton(
            onClick = onSignInClick,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Sign in with Google to sync online")
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(nameText, selectedFlag) },
        enabled = nameText.trim().isNotEmpty(),
        modifier = Modifier.testTag("save_nickname_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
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
