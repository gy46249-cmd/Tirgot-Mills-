package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DirectChatThread
import com.example.data.DirectMessageRecord
import com.example.data.FriendRecord
import com.example.data.InviteLinks
import com.example.data.MillsRoom
import com.example.data.RecentGameRecord
import com.example.ui.GoogleSignInButton
import com.example.ui.theme.AccentAmberGold
import com.example.ui.theme.AccentBlueStar
import com.example.ui.theme.AccentGreenCoin
import com.example.ui.theme.LocalMillsBackgroundBrush
import com.example.ui.theme.SlateButton
import com.example.ui.theme.SlateSurface
import kotlin.math.abs

private val DIRECT_QUICK_REPLIES =
  listOf(
    "Hi! Let's play Mills 👋",
    "Rematch?",
    "GG! Well played 👏",
    "Join my room!",
  )

@Composable
fun MessagesInboxTab(
  isSignedIn: Boolean,
  currentUserId: String?,
  friends: List<FriendRecord>,
  recentGames: List<RecentGameRecord>,
  directChats: List<DirectChatThread>,
  localMessages: List<DirectMessageRecord>,
  onOpenChat: (FriendRecord) -> Unit,
  onAddAndChatRecent: (RecentGameRecord) -> FriendRecord,
  onQuickMatch: () -> Unit,
) {
  val uid = currentUserId ?: "local"
  val recentOnlineOpponents =
    remember(recentGames, friends) {
      val friendIds = friends.map { it.uid }.toSet()
      recentGames
        .filter {
          val id = it.opponentUid
          id.isNotBlank() &&
            !id.startsWith("bot_") &&
            id != "local_p2" &&
            id !in friendIds
        }
        .distinctBy { it.opponentUid.ifBlank { it.opponentName } }
        .take(5)
    }

  Column(
    modifier =
      Modifier.widthIn(max = 520.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Text(
      text = "Messages",
      style = MaterialTheme.typography.headlineSmall,
      color = MaterialTheme.colorScheme.onBackground,
    )

    if (friends.isEmpty()) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = SlateSurface,
        modifier = Modifier.fillMaxWidth().testTag("empty_messages_card"),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Chat with Opponents",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
          Text(
            text =
              "Add an opponent as a friend during or after any online match to message them directly and invite them to play again.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (isSignedIn) {
            Button(
              onClick = onQuickMatch,
              shape = RoundedCornerShape(24.dp),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("messages_quick_match_button"),
            ) {
              Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.size(8.dp))
              Text("Find Online Opponent")
            }
          }
        }
      }
    } else {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = SlateSurface,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Conversations (${friends.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )

          friends.forEachIndexed { index, friend ->
            val chatId = InviteLinks.directChatIdFor(uid, friend.uid)
            val cloudPreview = directChats.firstOrNull { it.id == chatId }?.lastMessage
            val localPreview =
              localMessages.lastOrNull { it.friendUid == friend.uid }?.text
            val preview = cloudPreview?.takeIf { it.isNotBlank() } ?: localPreview ?: "Tap to send a message"

            Surface(
              shape = RoundedCornerShape(16.dp),
              color = SlateButton,
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable { onOpenChat(friend) }
                  .testTag("chat_thread_${friend.uid}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                FriendAvatarWithFlag(
                  avatarIndex = friend.avatarIndex,
                  name = friend.name,
                  flag = friend.flag,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = friend.name,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = Color.White,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${friend.elo} ELO",
                      style = MaterialTheme.typography.labelSmall,
                      color = AccentAmberGold,
                    )
                  }
                  Text(
                    text = preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Icon(
                  imageVector = Icons.Filled.ChatBubble,
                  contentDescription = "Open chat with ${friend.name}",
                  tint = AccentBlueStar,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            if (index < friends.lastIndex) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            }
          }
        }
      }
    }

    if (recentOnlineOpponents.isNotEmpty()) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = SlateSurface,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Recent Opponents",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
          )
          recentOnlineOpponents.forEach { rec ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              FriendAvatarWithFlag(
                avatarIndex = rec.opponentAvatarIndex,
                name = rec.opponentName,
                flag = rec.opponentFlag,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = rec.opponentName,
                  style = MaterialTheme.typography.titleSmall,
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = rec.modeLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              FilledTonalButton(
                onClick = {
                  val friend = onAddAndChatRecent(rec)
                  onOpenChat(friend)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(48.dp),
              ) {
                Icon(Icons.Filled.ChatBubble, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add & Chat")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun FriendsAndRoomsTab(
  isSignedIn: Boolean,
  currentUserId: String?,
  displayName: String,
  friends: List<FriendRecord>,
  recentGames: List<RecentGameRecord>,
  myRooms: List<MillsRoom>,
  isBusy: Boolean,
  onAuthSuccess: () -> Unit,
  onAddFriend: (uid: String, name: String, flag: String, avatarIndex: Int, elo: Int) -> Unit,
  onRemoveFriend: (String) -> Unit,
  onOpenChat: (FriendRecord) -> Unit,
  onChallengeFriend: (FriendRecord) -> Unit,
  onCreateFriendRoom: () -> Unit,
  onJoinFriendRoom: (String) -> Unit,
  onQuickMatch: () -> Unit,
  onResumeRoom: (String) -> Unit,
) {
  var joinInput by remember { mutableStateOf("") }
  val suggestedOpponents =
    remember(recentGames, friends) {
      val addedIds = friends.map { it.uid }.toSet()
      recentGames
        .filter {
          val id = it.opponentUid
          id.isNotBlank() &&
            !id.startsWith("bot_") &&
            id != "local_p2" &&
            id !in addedIds
        }
        .distinctBy { it.opponentUid.ifBlank { it.opponentName } }
        .take(5)
    }

  Column(
    modifier =
      Modifier.widthIn(max = 520.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Text(
      text = "Friends & Play",
      style = MaterialTheme.typography.headlineSmall,
      color = MaterialTheme.colorScheme.onBackground,
    )

    // Saved Friends List
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = SlateSurface,
      modifier = Modifier.fillMaxWidth().testTag("friends_list_card"),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "My Friends (${friends.size})",
          style = MaterialTheme.typography.titleLarge,
          color = Color.White,
        )

        if (friends.isEmpty()) {
          Text(
            text = "No friends added yet. Tap \"Add Friend\" on an opponent during a match or in Recent Opponents below.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          friends.forEach { friend ->
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = SlateButton,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                FriendAvatarWithFlag(
                  avatarIndex = friend.avatarIndex,
                  name = friend.name,
                  flag = friend.flag,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = friend.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${friend.elo} ELO",
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentAmberGold,
                  )
                }

                IconButton(
                  onClick = { onOpenChat(friend) },
                  modifier = Modifier.size(48.dp).testTag("friend_chat_${friend.uid}"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.ChatBubble,
                    contentDescription = "Message ${friend.name}",
                    tint = AccentBlueStar,
                  )
                }

                if (isSignedIn) {
                  IconButton(
                    onClick = { onChallengeFriend(friend) },
                    modifier = Modifier.size(48.dp).testTag("friend_play_${friend.uid}"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.PlayArrow,
                      contentDescription = "Challenge ${friend.name}",
                      tint = AccentGreenCoin,
                    )
                  }
                }

                IconButton(
                  onClick = { onRemoveFriend(friend.uid) },
                  modifier = Modifier.size(48.dp).testTag("friend_remove_${friend.uid}"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Remove ${friend.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }

    if (suggestedOpponents.isNotEmpty()) {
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
            text = "Recent Opponents",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
          )
          suggestedOpponents.forEach { rec ->
            val resolvedUid =
              rec.opponentUid.ifBlank {
                "recent_${rec.opponentName.lowercase().replace(Regex("[^a-z0-9]"), "_")}"
              }
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              FriendAvatarWithFlag(
                avatarIndex = rec.opponentAvatarIndex,
                name = rec.opponentName,
                flag = rec.opponentFlag,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = rec.opponentName,
                  style = MaterialTheme.typography.titleSmall,
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${rec.modeLabel} • ${if (rec.won) "You won" else if (rec.isDraw) "Draw" else "You lost"}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              OutlinedButton(
                onClick = {
                  onAddFriend(
                    resolvedUid,
                    rec.opponentName,
                    rec.opponentFlag,
                    rec.opponentAvatarIndex,
                    1040,
                  )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(48.dp).testTag("add_recent_friend_$resolvedUid"),
              ) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add")
              }
            }
          }
        }
      }
    }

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
fun DirectChatSheet(
  friend: FriendRecord,
  currentUserId: String,
  isSignedIn: Boolean,
  messages: List<DirectMessageRecord>,
  onSendMessage: (String) -> Unit,
  onChallengeFriend: () -> Unit,
  onDismiss: () -> Unit,
) {
  var messageText by remember { mutableStateOf("") }
  val listState = rememberLazyListState()

  LaunchedEffect(messages.size) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.lastIndex)
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    BackHandler { onDismiss() }
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(LocalMillsBackgroundBrush.current)
          .statusBarsPadding()
          .navigationBarsPadding()
          .imePadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 560.dp).fillMaxSize(),
      ) {
        // Header
        Surface(
          color = SlateSurface,
          tonalElevation = 4.dp,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.size(48.dp).testTag("close_direct_chat_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to messages",
                tint = Color.White,
              )
            }

            FriendAvatarWithFlag(
              avatarIndex = friend.avatarIndex,
              name = friend.name,
              flag = friend.flag,
            )

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = friend.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${friend.elo} ELO • Friend",
                style = MaterialTheme.typography.labelSmall,
                color = AccentAmberGold,
              )
            }

            if (isSignedIn) {
              FilledTonalButton(
                onClick = onChallengeFriend,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(48.dp).testTag("direct_chat_challenge_button"),
              ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Play")
              }
            }
          }
        }

        // Messages list
        LazyColumn(
          state = listState,
          modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (messages.isEmpty()) {
            item {
              Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Say hello to ${friend.name} or tap a quick message below!",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          } else {
            items(messages, key = { it.id }) { msg ->
              val isMe = msg.senderId == currentUserId || msg.senderId == "local"
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
              ) {
                Surface(
                  shape =
                    RoundedCornerShape(
                      topStart = 18.dp,
                      topEnd = 18.dp,
                      bottomStart = if (isMe) 18.dp else 4.dp,
                      bottomEnd = if (isMe) 4.dp else 18.dp,
                    ),
                  color = if (isMe) MaterialTheme.colorScheme.primary else SlateSurface,
                  modifier = Modifier.widthIn(max = 300.dp),
                ) {
                  Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    if (!isMe) {
                      Text(
                        text = msg.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentAmberGold,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                    Text(
                      text = msg.text,
                      style = MaterialTheme.typography.bodyMedium,
                      color = if (isMe) MaterialTheme.colorScheme.onPrimary else Color.White,
                    )
                  }
                }
              }
            }
          }
        }

        // Quick phrase chips
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 14.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DIRECT_QUICK_REPLIES.forEach { phrase ->
            Surface(
              onClick = { onSendMessage(phrase) },
              shape = RoundedCornerShape(50),
              color = SlateSurface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Text(
                text = phrase,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              )
            }
          }
        }

        // Composer
        Surface(
          color = SlateSurface,
          tonalElevation = 4.dp,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = messageText,
              onValueChange = { if (it.length <= 240) messageText = it },
              placeholder = { Text("Message ${friend.name}...") },
              singleLine = true,
              shape = RoundedCornerShape(24.dp),
              modifier = Modifier.weight(1f).testTag("direct_chat_input"),
            )
            Surface(
              onClick = {
                val trimmed = messageText.trim()
                if (trimmed.isNotEmpty()) {
                  onSendMessage(trimmed)
                  messageText = ""
                }
              },
              enabled = messageText.trim().isNotEmpty(),
              shape = CircleShape,
              color =
                if (messageText.trim().isNotEmpty()) MaterialTheme.colorScheme.primary
                else SlateButton,
              modifier = Modifier.size(48.dp).testTag("direct_chat_send_button"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Send,
                  contentDescription = "Send message",
                  tint =
                    if (messageText.trim().isNotEmpty()) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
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
private fun FriendAvatarWithFlag(
  avatarIndex: Int,
  name: String,
  flag: String,
) {
  Box(modifier = Modifier.size(48.dp)) {
    PlayerAvatarGraphic(
      avatarIndex = avatarIndex,
      displayName = name,
      size = 44.dp,
      borderWidth = 2.dp,
    )
    Surface(
      shape = RoundedCornerShape(4.dp),
      color = Color.White,
      modifier = Modifier.align(Alignment.BottomEnd).offset(x = 2.dp, y = (-1).dp),
    ) {
      Text(
        text = flag,
        fontSize = 10.sp,
        modifier = Modifier.padding(horizontal = 2.dp),
      )
    }
  }
}

fun buildRecentOpponentFriend(rec: RecentGameRecord): FriendRecord {
  val uid =
    rec.opponentUid.ifBlank {
      "recent_${rec.opponentName.lowercase().replace(Regex("[^a-z0-9]"), "_")}"
    }
  return FriendRecord(
    uid = uid,
    name = rec.opponentName,
    flag = rec.opponentFlag,
    avatarIndex = rec.opponentAvatarIndex,
    elo = 1040,
  )
}
