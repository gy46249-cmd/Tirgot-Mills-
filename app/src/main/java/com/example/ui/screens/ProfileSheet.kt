package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ALL_ACHIEVEMENTS
import com.example.data.AVATAR_PRESETS
import com.example.data.AchievementDef
import com.example.data.MillsProgression
import com.example.data.MillsSettings
import com.example.data.RecentGameRecord
import com.example.data.UserProfile
import com.example.data.countryNameForFlag
import com.example.ui.theme.AccentAmberGold
import com.example.ui.theme.AccentBlueStar
import com.example.ui.theme.AccentGreenCoin
import com.example.ui.theme.AccentOrangeFlame
import com.example.ui.theme.CaptureCrimson
import kotlin.math.roundToInt

@Composable
fun PlayerAvatarGraphic(
  avatarIndex: Int,
  displayName: String,
  size: Dp,
  borderWidth: Dp = 3.5.dp,
  modifier: Modifier = Modifier,
) {
  val preset = AVATAR_PRESETS.getOrElse(avatarIndex) { AVATAR_PRESETS[0] }
  val icon =
    when (preset.index % 8) {
      0 -> Icons.Filled.Landscape
      1 -> Icons.Filled.Flight
      2 -> Icons.Filled.Waves
      3 -> Icons.Filled.WbSunny
      4 -> Icons.Filled.Diamond
      5 -> Icons.Filled.Forest
      6 -> Icons.Filled.SportsEsports
      else -> Icons.Filled.AutoAwesome
    }

  Box(
    modifier =
      modifier
        .size(size)
        .clip(CircleShape)
        .background(Brush.linearGradient(preset.gradient))
        .border(borderWidth, Color.White, CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = preset.accentTint.copy(alpha = 0.34f),
      modifier = Modifier.size(size * 0.68f),
    )
    Text(
      text = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "G",
      fontSize = (size.value * 0.36f).sp,
      fontWeight = FontWeight.Bold,
      color = Color.White,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSheet(
  displayName: String,
  settings: MillsSettings,
  userProfile: UserProfile?,
  isSignedIn: Boolean,
  pointsCount: Int,
  eloRating: Int,
  friendUids: Set<String> = emptySet(),
  onAddFriendFromRecent: (RecentGameRecord) -> Unit = {},
  onMessageFriendFromRecent: (RecentGameRecord) -> Unit = {},
  onDismiss: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenPlay: () -> Unit,
  onOpenShop: () -> Unit,
  onOpenDailyStreak: () -> Unit,
  onShareInvite: () -> Unit,
  onSaveProfile: (name: String, flag: String, avatarIndex: Int) -> Unit,
  onRequireSignIn: () -> Unit,
) {
  var showEditDialog by remember { mutableStateOf(false) }
  var showAllAchievements by remember { mutableStateOf(false) }
  var selectedAchievement by remember { mutableStateOf<AchievementDef?>(null) }
  var rankByPoints by remember { mutableStateOf(true) }

  val onlineWins = userProfile?.wins?.toInt() ?: settings.onlineWins
  val onlineLosses = userProfile?.losses?.toInt() ?: settings.onlineLosses
  val onlineDraws = userProfile?.draws?.toInt() ?: settings.onlineDraws

  val totalWins = settings.aiWins + onlineWins
  val totalLosses = settings.aiLosses + onlineLosses
  val totalDraws = settings.aiDraws + onlineDraws + settings.pvpGames
  val totalPlayed = (totalWins + totalLosses + totalDraws).coerceAtLeast(settings.totalPlayedGames)

  val wonFraction = if (totalPlayed > 0) totalWins.toFloat() / totalPlayed else 0f
  val drawFraction = if (totalPlayed > 0) totalDraws.toFloat() / totalPlayed else 0f
  val lostFraction = if (totalPlayed > 0) totalLosses.toFloat() / totalPlayed else 0f
  val wonPct = (wonFraction * 100f).roundToInt()
  val lostPct = (lostFraction * 100f).roundToInt()

  val rankings =
    remember(pointsCount, settings.coins, rankByPoints) {
      MillsProgression.computeRankings(
        points = pointsCount,
        coins = settings.coins,
        byCoins = !rankByPoints,
      )
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    BackHandler { onDismiss() }
    Surface(
      color = Color(0xFF363636),
      modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    ) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
          modifier =
            Modifier.widthIn(max = 560.dp)
              .fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 20.dp, vertical = 12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          // Top Close Row
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.size(48.dp).testTag("close_profile_sheet"),
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Close profile",
                tint = Color.White,
                modifier = Modifier.size(28.dp),
              )
            }
          }

          // Large Avatar + Edit Pencil Badge
          Box(
            modifier = Modifier.size(132.dp).clickable { showEditDialog = true },
            contentAlignment = Alignment.Center,
          ) {
            PlayerAvatarGraphic(
              avatarIndex = settings.avatarIndex,
              displayName = displayName,
              size = 126.dp,
              borderWidth = 4.dp,
            )
            Surface(
              shape = CircleShape,
              color = Color.White,
              shadowElevation = 4.dp,
              modifier =
                Modifier.align(Alignment.BottomEnd)
                  .offset(x = (-2).dp, y = (-2).dp)
                  .size(34.dp)
                  .testTag("edit_profile_pencil"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.Edit,
                  contentDescription = "Edit profile",
                  tint = Color(0xFF1F1F1F),
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }

          // Name + Pro Badge + Country + Player Since
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = displayName,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (settings.proUnlocked) {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = AccentAmberGold,
                ) {
                  Text(
                    text = "PRO",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF281A04),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = countryNameForFlag(settings.countryFlag),
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFFD5D5D5),
              )
              Text(
                text = settings.countryFlag,
                fontSize = 22.sp,
              )
            }

            Text(
              text = "Player since ${settings.playerSinceText.ifBlank { MillsProgression.formatMonthYear() }}",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
              color = Color(0xFFE0E0E0),
            )
          }

          // Quick Action Circle Buttons
          Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ProfileCircleAction(Icons.Filled.Settings, "Settings") {
              onDismiss()
              onOpenSettings()
            }
            ProfileCircleAction(Icons.Filled.PlayArrow, "Play") {
              onDismiss()
              onOpenPlay()
            }
            ProfileCircleAction(Icons.Filled.ShoppingCart, "Shop") {
              onDismiss()
              onOpenShop()
            }
            ProfileCircleAction(Icons.Filled.LocalFireDepartment, "Daily streak") {
              onOpenDailyStreak()
            }
            ProfileCircleAction(Icons.Filled.PersonAdd, "Invite friend") {
              onDismiss()
              onShareInvite()
            }
          }

          // Played games + Stacked Won / Draw / Lost Bar
          Column(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Played games: $totalPlayed",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )

            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .height(14.dp)
                  .clip(RoundedCornerShape(7.dp))
                  .background(Color(0xFF525252)),
            ) {
              if (totalPlayed > 0) {
                Row(modifier = Modifier.fillMaxSize()) {
                  if (wonFraction > 0f) {
                    Box(
                      modifier =
                        Modifier.weight(wonFraction.coerceAtLeast(0.01f))
                          .fillMaxHeight()
                          .background(Color(0xFF57B847))
                    )
                  }
                  if (drawFraction > 0f) {
                    Box(
                      modifier =
                        Modifier.weight(drawFraction.coerceAtLeast(0.01f))
                          .fillMaxHeight()
                          .background(Color(0xFFE5E5E5))
                    )
                  }
                  if (lostFraction > 0f) {
                    Box(
                      modifier =
                        Modifier.weight(lostFraction.coerceAtLeast(0.01f))
                          .fillMaxHeight()
                          .background(Color(0xFFD64134))
                    )
                  }
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Won ($wonPct%)",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFE0E0E0),
              )
              if (totalDraws > 0) {
                Text(
                  text = "Draw ($totalDraws)",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color(0xFFB5B5B5),
                )
              }
              Text(
                text = "Lost ($lostPct%)",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFE0E0E0),
              )
            }
          }

          // Total numbers card
          Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF262626),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text = "Total numbers",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
              TotalNumberRow("Points", "$pointsCount", Icons.Filled.Star, AccentBlueStar)
              HorizontalDivider(color = Color(0xFF3E3E3E))
              TotalNumberRow("Coins", "${settings.coins}", Icons.Filled.MonetizationOn, AccentGreenCoin)
              HorizontalDivider(color = Color(0xFF3E3E3E))
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpenDailyStreak() }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Streak", style = MaterialTheme.typography.bodyLarge, color = Color(0xFFEAEAEA))
                Row(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "${settings.dailyStreakDays}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AccentOrangeFlame,
                  )
                  Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = "Daily streak",
                    tint = AccentOrangeFlame,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
              HorizontalDivider(color = Color(0xFF3E3E3E))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("ELO", style = MaterialTheme.typography.bodyLarge, color = Color(0xFFEAEAEA))
                Text(
                  text = "$eloRating ELO",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
              }
            }
          }

          // Rankings Section with Coins / Points toggle
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
              Text(
                text = "Rankings",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )

              Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF6B6B6B),
                modifier = Modifier.testTag("rankings_toggle_pill"),
              ) {
                Row(
                  modifier = Modifier.padding(3.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier =
                      Modifier.clip(CircleShape)
                        .background(if (!rankByPoints) Color.White else Color.Transparent)
                        .clickable { rankByPoints = false }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.MonetizationOn,
                      contentDescription = "Rank by Coins",
                      tint = if (!rankByPoints) AccentGreenCoin else Color(0xFFBDBDBD),
                      modifier = Modifier.size(18.dp),
                    )
                  }
                  Box(
                    modifier =
                      Modifier.clip(CircleShape)
                        .background(if (rankByPoints) Color.White else Color.Transparent)
                        .clickable { rankByPoints = true }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Star,
                      contentDescription = "Rank by Points",
                      tint = if (rankByPoints) AccentBlueStar else Color(0xFFBDBDBD),
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Spacer(Modifier.weight(0.75f))
              Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Surface(
                  shape = CircleShape,
                  color = Color(0xFF8ED6C4),
                  modifier = Modifier.size(34.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Filled.Public,
                      contentDescription = "World Rank",
                      tint = Color(0xFF1F6A4A),
                      modifier = Modifier.size(22.dp),
                    )
                  }
                }
              }
              Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Surface(
                  shape = CircleShape,
                  color = Color.White,
                  modifier = Modifier.size(34.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(settings.countryFlag, fontSize = 20.sp)
                  }
                }
              }
            }

            RankingRow("Week", "${rankings.worldWeek}.", "${rankings.countryWeek}.")
            RankingRow("Year", "${rankings.worldYear}.", "${rankings.countryYear}.")
          }

          // Achievements Section
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Text(
              text = "Achievements (${settings.unlockedAchievements.size}/${ALL_ACHIEVEMENTS.size})",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )

            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              ALL_ACHIEVEMENTS.take(8).forEach { ach ->
                val unlocked = ach.id in settings.unlockedAchievements
                AchievementMedallion(
                  achievement = ach,
                  unlocked = unlocked,
                  onClick = { selectedAchievement = ach },
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
            ) {
              Text(
                text = "all achievements >>",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFE0E0E0),
                modifier =
                  Modifier.clip(RoundedCornerShape(8.dp))
                    .clickable { showAllAchievements = true }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("all_achievements_link"),
              )
            }
          }

          // Recent games played card
          Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF262626),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Text(
                text = "Recent games played",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )

              if (settings.recentGames.isEmpty()) {
                Text(
                  text = "No finished matches yet. Complete a Bot or Online match to track Coins, Points, and ELO changes here!",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color(0xFFADADAD),
                )
              } else {
                settings.recentGames.take(12).forEachIndexed { idx, rec ->
                  val resolvedUid =
                    rec.opponentUid.ifBlank {
                      "recent_${rec.opponentName.lowercase().replace(Regex("[^a-z0-9]"), "_")}"
                    }
                  val canAdd =
                    resolvedUid.isNotBlank() &&
                      !resolvedUid.startsWith("bot_") &&
                      resolvedUid != "local_p2"
                  RecentGameRow(
                    record = rec,
                    showSocialAction = canAdd,
                    isFriend = resolvedUid in friendUids,
                    onAddFriend = { onAddFriendFromRecent(rec) },
                    onMessage = {
                      onDismiss()
                      onMessageFriendFromRecent(rec)
                    },
                  )
                  if (idx < settings.recentGames.take(12).lastIndex) {
                    HorizontalDivider(color = Color(0xFF393939))
                  }
                }
              }
            }
          }

          Spacer(Modifier.height(14.dp))
        }
      }
    }
  }

  if (showEditDialog) {
    EditProfileModal(
      initialName = displayName,
      initialFlag = settings.countryFlag,
      initialAvatarIndex = settings.avatarIndex,
      isSignedIn = isSignedIn,
      onDismiss = { showEditDialog = false },
      onSave = { name, flag, avatarIdx ->
        showEditDialog = false
        onSaveProfile(name, flag, avatarIdx)
      },
      onSignInClick = {
        showEditDialog = false
        onRequireSignIn()
      },
    )
  }

  if (showAllAchievements) {
    AllAchievementsDialog(
      unlockedIds = settings.unlockedAchievements,
      onDismiss = { showAllAchievements = false },
    )
  }

  selectedAchievement?.let { ach ->
    val unlocked = ach.id in settings.unlockedAchievements
    AlertDialog(
      onDismissRequest = { selectedAchievement = null },
      title = { Text(ach.title) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(ach.description)
          Text(
            text = if (unlocked) "Unlocked! (+${ach.coinReward} Coins earned)" else "Reward: +${ach.coinReward} Coins on unlock",
            fontWeight = FontWeight.SemiBold,
            color = if (unlocked) AccentGreenCoin else MaterialTheme.colorScheme.primary,
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { selectedAchievement = null }) { Text("OK") }
      },
    )
  }
}

@Composable
private fun ProfileCircleAction(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = Color.White,
    shadowElevation = 4.dp,
    modifier = Modifier.size(48.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = Color(0xFF1F1F1F),
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

@Composable
private fun TotalNumberRow(
  label: String,
  value: String,
  icon: ImageVector,
  color: Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.bodyLarge, color = Color(0xFFEAEAEA))
    Row(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = color,
      )
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = color,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun RankingRow(label: String, worldRank: String, countryRank: String) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      color = Color(0xFFEAEAEA),
      modifier = Modifier.weight(0.75f),
    )
    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
      RankPill(worldRank)
    }
    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
      RankPill(countryRank)
    }
  }
}

@Composable
private fun RankPill(text: String) {
  Surface(
    shape = RoundedCornerShape(50),
    color = Color.White,
    modifier = Modifier.width(104.dp),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = Color(0xFF1A1A1A),
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(vertical = 6.dp, horizontal = 10.dp),
    )
  }
}

@Composable
private fun AchievementMedallion(
  achievement: AchievementDef,
  unlocked: Boolean,
  onClick: () -> Unit,
) {
  val icon =
    when (achievement.id) {
      "first_game" -> Icons.Filled.PlayArrow
      "first_win" -> Icons.Filled.EmojiEvents
      "streak_3" -> Icons.Filled.LocalFireDepartment
      "daily_3", "daily_7" -> Icons.Filled.WbSunny
      "bot_easy", "bot_medium", "bot_hard" -> Icons.Filled.SmartToy
      "online_win" -> Icons.Filled.Public
      "coin_collector" -> Icons.Filled.MonetizationOn
      "veteran_10" -> Icons.Filled.MilitaryTech
      else -> Icons.Filled.Diamond
    }

  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = if (unlocked) Color.White else Color(0xFF4A4A4A),
    border = BorderStroke(2.dp, if (unlocked) achievement.badgeColor else Color(0xFF646464)),
    modifier = Modifier.size(64.dp).alpha(if (unlocked) 1f else 0.65f),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = if (unlocked) icon else Icons.Filled.Lock,
        contentDescription = achievement.title,
        tint = if (unlocked) achievement.badgeColor else Color(0xFFA0A0A0),
        modifier = Modifier.size(32.dp),
      )
    }
  }
}

@Composable
private fun RecentGameRow(
  record: RecentGameRecord,
  showSocialAction: Boolean = false,
  isFriend: Boolean = false,
  onAddFriend: () -> Unit = {},
  onMessage: () -> Unit = {},
) {
  val coinsColor =
    when {
      record.coinsDelta > 0 -> AccentGreenCoin
      record.coinsDelta < 0 -> CaptureCrimson
      else -> Color(0xFFE0E0E0)
    }
  val eloColor =
    when {
      record.eloDelta > 0.0 -> AccentGreenCoin
      record.eloDelta < 0.0 -> CaptureCrimson
      else -> Color(0xFFE0E0E0)
    }
  val coinsLabel =
    when {
      record.coinsDelta > 0 -> "+${record.coinsDelta}"
      record.coinsDelta < 0 -> "${record.coinsDelta}"
      else -> "+0"
    }
  val pointsLabel = if (record.pointsDelta > 0) "+${record.pointsDelta}" else "+0"
  val eloLabel =
    when {
      record.eloDelta > 0.0 -> "+${record.eloDelta} ELO"
      record.eloDelta < 0.0 -> "${record.eloDelta} ELO"
      else -> "0.0 ELO"
    }

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(modifier = Modifier.size(56.dp)) {
      PlayerAvatarGraphic(
        avatarIndex = record.opponentAvatarIndex,
        displayName = record.opponentName,
        size = 52.dp,
        borderWidth = 2.5.dp,
      )
      Surface(
        shape = RoundedCornerShape(4.dp),
        color = Color.White,
        modifier = Modifier.align(Alignment.BottomEnd),
      ) {
        Text(
          text = record.opponentFlag,
          fontSize = 11.sp,
          modifier = Modifier.padding(horizontal = 2.dp),
        )
      }
    }

    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = record.opponentName,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text =
          "${record.modeLabel} • ${
            when {
              record.isDraw -> "Draw"
              record.won -> "Won"
              else -> "Lost"
            }
          }",
        style = MaterialTheme.typography.labelSmall,
        color = Color(0xFFAAAAAA),
      )
    }

    if (showSocialAction) {
      IconButton(
        onClick = if (isFriend) onMessage else onAddFriend,
        modifier = Modifier.size(48.dp),
      ) {
        Icon(
          imageVector = if (isFriend) Icons.Filled.ChatBubble else Icons.Filled.PersonAdd,
          contentDescription = if (isFriend) "Message ${record.opponentName}" else "Add ${record.opponentName} as friend",
          tint = if (isFriend) AccentBlueStar else AccentGreenCoin,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(coinsLabel, style = MaterialTheme.typography.labelLarge, color = coinsColor)
        Icon(
          Icons.Filled.MonetizationOn,
          contentDescription = null,
          tint = coinsColor,
          modifier = Modifier.size(14.dp),
        )
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          pointsLabel,
          style = MaterialTheme.typography.labelMedium,
          color = if (record.pointsDelta > 0) AccentGreenCoin else Color(0xFFCCCCCC),
        )
        Icon(
          Icons.Filled.Star,
          contentDescription = null,
          tint = if (record.pointsDelta > 0) AccentGreenCoin else Color(0xFFCCCCCC),
          modifier = Modifier.size(13.dp),
        )
      }
      Text(
        text = eloLabel,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = eloColor,
      )
    }
  }
}

@Composable
private fun AllAchievementsDialog(
  unlockedIds: Set<String>,
  onDismiss: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF333333),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "All Achievements (${unlockedIds.size}/${ALL_ACHIEVEMENTS.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
          }
        }

        LazyColumn(
          modifier = Modifier.height(360.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(ALL_ACHIEVEMENTS) { ach ->
            val unlocked = ach.id in unlockedIds
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = if (unlocked) Color(0xFF282828) else Color(0xFF3E3E3E),
              border = if (unlocked) BorderStroke(1.dp, ach.badgeColor.copy(alpha = 0.6f)) else null,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                AchievementMedallion(achievement = ach, unlocked = unlocked, onClick = {})
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = ach.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                  )
                  Text(
                    text = ach.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFBDBDBD),
                  )
                  Text(
                    text = if (unlocked) "Unlocked ✓" else "+${ach.coinReward} Coins",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unlocked) AccentGreenCoin else AccentAmberGold,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                if (unlocked) {
                  Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = AccentGreenCoin)
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileModal(
  initialName: String,
  initialFlag: String,
  initialAvatarIndex: Int,
  isSignedIn: Boolean,
  onDismiss: () -> Unit,
  onSave: (String, String, Int) -> Unit,
  onSignInClick: () -> Unit,
) {
  var nameText by remember { mutableStateOf(initialName) }
  var selectedFlag by remember { mutableStateOf(initialFlag) }
  var selectedAvatar by remember { mutableIntStateOf(initialAvatarIndex) }
  var showCountryPicker by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Edit Player Profile") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = nameText,
          onValueChange = { if (it.length <= 24) nameText = it },
          label = { Text("Game Name (e.g. govind)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("nickname_input"),
        )

        Text("Avatar Style", style = MaterialTheme.typography.labelMedium)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AVATAR_PRESETS.forEach { preset ->
            val selected = preset.index == selectedAvatar
            Box(
              modifier =
                Modifier.clip(CircleShape)
                  .border(
                    width = if (selected) 2.5.dp else 0.dp,
                    color = if (selected) AccentAmberGold else Color.Transparent,
                    shape = CircleShape,
                  )
                  .padding(2.dp)
                  .clickable { selectedAvatar = preset.index },
            ) {
              PlayerAvatarGraphic(
                avatarIndex = preset.index,
                displayName = nameText.ifBlank { "G" },
                size = 42.dp,
                borderWidth = 2.dp,
              )
            }
          }
        }

        Text("Country", style = MaterialTheme.typography.labelMedium)
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable { showCountryPicker = true }
              .testTag("edit_profile_country_button"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(selectedFlag, fontSize = 20.sp)
              Text(
                text = countryNameForFlag(selectedFlag),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = "All Countries",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Choose country",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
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
        onClick = { onSave(nameText, selectedFlag, selectedAvatar) },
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

  if (showCountryPicker) {
    CountryPickerDialog(
      selectedFlag = selectedFlag,
      onDismiss = { showCountryPicker = false },
      onSelectCountry = { option ->
        selectedFlag = option.flag
        showCountryPicker = false
      },
    )
  }
}
