package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BoardSkin
import com.example.data.MATCH_STAKES
import com.example.data.MillsProgression
import com.example.data.MillsSettings
import com.example.ui.theme.AccentAmberGold
import com.example.ui.theme.AccentGreenCoin
import com.example.ui.theme.AccentOrangeFlame

@Composable
fun DailyStreakDialog(
  settings: MillsSettings,
  onDismiss: () -> Unit,
  onCollect: () -> Unit,
) {
  val canClaim = settings.canClaimDailyStreakToday
  val days = settings.dailyStreakDays.coerceAtLeast(1)
  val rewardCoins = MillsProgression.dailyStreakRewardCoins(days)
  val nextMilestone = if (days < 7) 7 else 14

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = Color(0xFF474747),
      shadowElevation = 16.dp,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(40.dp).testTag("close_streak_dialog"),
          ) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
          }
        }

        Text(
          text = "$days-day streak",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )

        Text(
          text =
            if (canClaim) "You played a game $days ${if (days == 1) "day" else "days"} in a row."
            else "Today's streak reward collected! Come back tomorrow to keep it going.",
          style = MaterialTheme.typography.bodyMedium,
          color = Color(0xFFE0E0E0),
          textAlign = TextAlign.Center,
        )

        // Radiant orange flame graphic
        Box(
          modifier = Modifier.size(124.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height * 0.56f)
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors = listOf(Color(0xFFFF8F2B).copy(alpha = 0.42f), Color.Transparent),
                  center = c,
                  radius = size.minDimension * 0.50f,
                ),
              radius = size.minDimension * 0.50f,
              center = c,
            )
            // Tiny glowing sparks
            drawCircle(Color(0xFFFFB74D), radius = 3.5f, center = Offset(size.width * 0.43f, size.height * 0.17f))
            drawCircle(Color(0xFFFF8F00), radius = 4f, center = Offset(size.width * 0.58f, size.height * 0.14f))
            drawCircle(Color(0xFFFFD54F), radius = 3f, center = Offset(size.width * 0.35f, size.height * 0.25f))

            // Outer flame silhouette
            val outer =
              Path().apply {
                moveTo(c.x, size.height * 0.22f)
                cubicTo(
                  c.x + size.width * 0.26f,
                  size.height * 0.46f,
                  c.x + size.width * 0.30f,
                  size.height * 0.85f,
                  c.x,
                  size.height * 0.88f,
                )
                cubicTo(
                  c.x - size.width * 0.30f,
                  size.height * 0.85f,
                  c.x - size.width * 0.26f,
                  size.height * 0.46f,
                  c.x,
                  size.height * 0.22f,
                )
                close()
              }
            drawPath(
              outer,
              brush = Brush.verticalGradient(listOf(Color(0xFFFF6D1F), Color(0xFFFFA726))),
            )

            // Inner bright core
            val inner =
              Path().apply {
                moveTo(c.x, size.height * 0.44f)
                cubicTo(
                  c.x + size.width * 0.14f,
                  size.height * 0.58f,
                  c.x + size.width * 0.16f,
                  size.height * 0.82f,
                  c.x,
                  size.height * 0.84f,
                )
                cubicTo(
                  c.x - size.width * 0.16f,
                  size.height * 0.82f,
                  c.x - size.width * 0.14f,
                  size.height * 0.58f,
                  c.x,
                  size.height * 0.44f,
                )
                close()
              }
            drawPath(
              inner,
              brush = Brush.verticalGradient(listOf(Color(0xFFFFF176), Color(0xFFFFCA28))),
            )
          }
        }

        // Streak progression dots: 3 green checks + active flame circle + next 2 days + milestone
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val completedShown = (days - 1).coerceIn(0, 3)
          repeat(completedShown) {
            StreakCircleCheck()
          }
          Surface(
            shape = CircleShape,
            color = Color(0xFF47C48E),
            modifier = Modifier.size(32.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = "Day $days",
                tint = Color(0xFF10281E),
                modifier = Modifier.size(18.dp),
              )
            }
          }
          if (days + 1 < nextMilestone) {
            StreakNumberBubble((days + 1).toString(), isGold = false)
          }
          if (days + 2 < nextMilestone) {
            StreakNumberBubble((days + 2).toString(), isGold = false)
          }
          Text("...", color = Color(0xFFD0D0D0), fontWeight = FontWeight.Bold)
          StreakNumberBubble(nextMilestone.toString(), isGold = true)
        }

        Spacer(Modifier.height(4.dp))

        Button(
          onClick = {
            if (canClaim) onCollect() else onDismiss()
          },
          shape = RoundedCornerShape(50),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = if (canClaim) Color.White else Color(0xFF666666),
              contentColor = if (canClaim) Color(0xFF171717) else Color.White,
            ),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("collect_streak_coins_button"),
        ) {
          Text(
            text = if (canClaim) "Collect $rewardCoins Coins" else "Collected Today ✓",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
private fun StreakCircleCheck() {
  Surface(
    shape = CircleShape,
    color = Color(0xFF47C48E),
    modifier = Modifier.size(30.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = Icons.Filled.Check,
        contentDescription = null,
        tint = Color(0xFF10281E),
        modifier = Modifier.size(17.dp),
      )
    }
  }
}

@Composable
private fun StreakNumberBubble(text: String, isGold: Boolean) {
  Surface(
    shape = CircleShape,
    color = if (isGold) Color(0xFFE7B34B) else Color(0xFF2B2B2B),
    modifier = Modifier.size(30.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = if (isGold) Color(0xFF281904) else Color.White,
      )
    }
  }
}

@Composable
fun ShopSheet(
  settings: MillsSettings,
  onDismiss: () -> Unit,
  onUnlockPro: () -> Unit,
  onSelectOrBuySkin: (BoardSkin) -> Unit,
  onSelectStake: (Int) -> Unit,
  onClaimFreeCoins: () -> Unit,
  onOpenDailyStreak: () -> Unit,
) {
  val nowMs = System.currentTimeMillis()
  val remainingMs = (settings.lastFreeCoinsMs + MillsProgression.FREE_COINS_COOLDOWN_MS - nowMs).coerceAtLeast(0L)
  val canClaimFree = remainingMs == 0L
  val freeReward = if (settings.proUnlocked) 40 else 25

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    BackHandler { onDismiss() }
    Surface(
      color = Color(0xFF3E3E3E),
      modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    ) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
          modifier =
            Modifier.widthIn(max = 560.dp)
              .fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 20.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          // Header
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = Color(0xFF2A2A2A),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.MonetizationOn,
                  contentDescription = null,
                  tint = AccentGreenCoin,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "${settings.coins}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = AccentGreenCoin,
                )
              }
            }

            Text(
              text = "Shop",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )

            IconButton(
              onClick = onDismiss,
              modifier = Modifier.size(48.dp).testTag("close_shop_sheet"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Close shop", tint = Color.White)
            }
          }

          // Upgrade Section — Golden Royal Pro Card
          Text(
            text = "Upgrade",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFE0E0E0),
          )

          Box(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                  Brush.linearGradient(
                    listOf(Color(0xFFD6B54C), Color(0xFFC59F36))
                  )
                ),
          ) {
            // Diagonal red corner ribbon
            Box(
              modifier =
                Modifier.align(Alignment.BottomEnd)
                  .offset(x = 34.dp, y = (-18).dp)
                  .rotate(-34f)
                  .background(Color(0xFFE5534B))
                  .padding(horizontal = 40.dp, vertical = 4.dp),
            ) {
              Text(
                text = "PRO & THEMES!",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
              )
            }

            Column(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.WorkspacePremium,
                  contentDescription = null,
                  tint = Color(0xFF1E1909),
                  modifier = Modifier.size(28.dp),
                )
                Text(
                  text = if (settings.proUnlocked) "Royal Pro Active" else "Get Pro!",
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = Color(0xFF19150A),
                )
              }

              Text(
                text = "Unlock Emerald Felt & Obsidian Gold boards, Royal PRO profile badge, and 40 bonus free coins per drop.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF28210E),
              )

              Button(
                onClick = onUnlockPro,
                enabled = !settings.proUnlocked && settings.coins >= MillsProgression.PRO_UNLOCK_COIN_COST,
                shape = RoundedCornerShape(50),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1F1D18),
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFF3E3828),
                    disabledContentColor = Color(0xFFD9C79B),
                  ),
                modifier = Modifier.testTag("unlock_pro_button"),
              ) {
                if (settings.proUnlocked) {
                  Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Unlocked ✓")
                } else {
                  Text("Unlock with ${MillsProgression.PRO_UNLOCK_COIN_COST} Coins")
                }
              }
            }
          }

          // Mint-Teal Card — Board Themes & Match Stakes Arena
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                  Brush.linearGradient(
                    listOf(Color(0xFF5DC6AE), Color(0xFF4CB19A))
                  )
                ),
          ) {
            // Decorative Coin Stack Canvas on right
            Canvas(
              modifier = Modifier.align(Alignment.BottomEnd).size(width = 96.dp, height = 90.dp).padding(10.dp)
            ) {
              drawCoinStack(centerX = size.width * 0.72f, baseY = size.height * 0.90f, count = 6, rx = 18f)
              drawCoinStack(centerX = size.width * 0.40f, baseY = size.height * 0.95f, count = 3, rx = 16f)
            }

            Column(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Palette,
                  contentDescription = null,
                  tint = Color(0xFF0E2922),
                  modifier = Modifier.size(24.dp),
                )
                Text(
                  text = "Board Skins & Stakes",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFF0E2922),
                )
              }

              Text(
                text = "Choose your board material or raise the coin stake per match.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF153B31),
              )

              // Horizontal Board Skin selector
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                BoardSkin.entries.forEach { skin ->
                  val isEquipped = settings.boardSkin == skin
                  val isUnlocked = skin.id in settings.unlockedSkins || (skin.requiresPro && settings.proUnlocked)
                  val canAfford = settings.coins >= skin.coinCost && (!skin.requiresPro || settings.proUnlocked)

                  Surface(
                    onClick = { onSelectOrBuySkin(skin) },
                    enabled = isUnlocked || canAfford,
                    shape = RoundedCornerShape(16.dp),
                    color = if (isEquipped) Color.White else Color(0xFF337C6B).copy(alpha = 0.85f),
                    border = if (isEquipped) BorderStroke(2.dp, Color(0xFF102922)) else null,
                    modifier = Modifier.width(136.dp),
                  ) {
                    Column(
                      modifier = Modifier.padding(10.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Box(
                        modifier =
                          Modifier.fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.verticalGradient(listOf(skin.previewTop, skin.previewBottom)))
                            .border(1.dp, skin.previewLine, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                      ) {
                        if (!isUnlocked) {
                          Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                          )
                        }
                      }

                      Text(
                        text = skin.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isEquipped) Color(0xFF12231E) else Color.White,
                        maxLines = 1,
                      )

                      Text(
                        text =
                          when {
                            isEquipped -> "Equipped ✓"
                            isUnlocked -> "Tap to equip"
                            skin.requiresPro && !settings.proUnlocked -> "Requires Pro"
                            else -> "${skin.coinCost} Coins"
                          },
                        style = MaterialTheme.typography.labelSmall,
                        color =
                          if (isEquipped) Color(0xFF1F7A52)
                          else if (isUnlocked) Color(0xFFD9FFF5)
                          else Color(0xFFFFE599),
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }
                }
              }

              // Match Stake Tier selector
              Text(
                text = "Match Coin Stake",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0E2922),
              )

              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                MATCH_STAKES.forEach { stake ->
                  val selected = settings.matchStake == stake
                  val affordable = stake <= settings.coins || stake == 0
                  Surface(
                    onClick = { onSelectStake(stake) },
                    enabled = affordable,
                    shape = RoundedCornerShape(50),
                    color = if (selected) Color(0xFF132923) else Color.White.copy(alpha = 0.85f),
                  ) {
                    Text(
                      text = if (stake == 0) "Free" else "$stake 🪙",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color =
                        when {
                          selected -> Color.White
                          affordable -> Color(0xFF132923)
                          else -> Color(0xFF8A9A95)
                        },
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                  }
                }
              }
            }
          }

          // Free Coins Section
          Text(
            text = "Free Coins",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFE0E0E0),
          )

          // Free Coin Drop card with diagonal FREE ribbon
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF727272))
                .clickable(enabled = canClaimFree) { onClaimFreeCoins() }
                .testTag("free_coins_card"),
          ) {
            Box(
              modifier =
                Modifier.align(Alignment.TopStart)
                  .offset(x = (-22).dp, y = 12.dp)
                  .rotate(-42f)
                  .background(Color(0xFFE5534B))
                  .padding(horizontal = 28.dp, vertical = 3.dp),
            ) {
              Text(
                text = "FREE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 22.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.CardGiftcard,
                  contentDescription = null,
                  tint = Color(0xFF171717),
                  modifier = Modifier.size(30.dp),
                )
                Column {
                  Text(
                    text = "Bonus Coin Chest",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF151515),
                  )
                  val minsLeft = (remainingMs / 60_000L).coerceAtLeast(1L)
                  val hrs = minsLeft / 60L
                  val mins = minsLeft % 60L
                  Text(
                    text =
                      if (canClaimFree) "Tap to collect +$freeReward free Coins!"
                      else "Next drop in ${hrs}h ${mins}m",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF2A2A2A),
                  )
                }
              }

              Surface(
                shape = RoundedCornerShape(50),
                color = if (canClaimFree) Color(0xFF1D1D1D) else Color(0xFF545454),
              ) {
                Text(
                  text = if (canClaimFree) "+$freeReward" else "Wait",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
              }
            }
          }

          // Daily Streak Shortcut Card
          Surface(
            onClick = {
              onDismiss()
              onOpenDailyStreak()
            },
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF4F4F4F),
            modifier = Modifier.fillMaxWidth().testTag("shop_daily_streak_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.LocalFireDepartment,
                  contentDescription = null,
                  tint = AccentOrangeFlame,
                  modifier = Modifier.size(30.dp),
                )
                Column {
                  Text(
                    text = "${settings.dailyStreakDays}-Day Streak Reward",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                  )
                  Text(
                    text =
                      if (settings.canClaimDailyStreakToday) "Collect today's streak coins!"
                      else "Already claimed for today ✓",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD0D0D0),
                  )
                }
              }

              Text(
                text = if (settings.canClaimDailyStreakToday) "Claim" else "View",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = AccentAmberGold,
              )
            }
          }

          Spacer(Modifier.height(12.dp))
        }
      }
    }
  }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCoinStack(
  centerX: Float,
  baseY: Float,
  count: Int,
  rx: Float,
) {
  val ry = rx * 0.42f
  for (i in 0 until count) {
    val y = baseY - i * (ry * 1.15f)
    drawOval(
      color = Color(0xFFB57F1E),
      topLeft = Offset(centerX - rx, y - ry + 3.5f),
      size = Size(rx * 2f, ry * 2f),
    )
    drawOval(
      brush =
        Brush.linearGradient(
          listOf(Color(0xFFFFE57F), Color(0xFFE6AD32)),
          start = Offset(centerX - rx, y - ry),
          end = Offset(centerX + rx, y + ry),
        ),
      topLeft = Offset(centerX - rx, y - ry),
      size = Size(rx * 2f, ry * 2f),
    )
    drawOval(
      color = Color(0xFFFFF5C0),
      topLeft = Offset(centerX - rx, y - ry),
      size = Size(rx * 2f, ry * 2f),
      style = Stroke(width = 1.5f),
    )
  }
}
