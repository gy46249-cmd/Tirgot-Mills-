package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.AiDifficulty
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.millsDataStore by preferencesDataStore(name = "mills_prefs")

data class MillsSettings(
  val hapticsEnabled: Boolean = true,
  val soundEffectsEnabled: Boolean = true,
  val allowFlying: Boolean = true,
  val themeMode: AppThemeMode = AppThemeMode.DARK,
  val darkThemeOverride: Boolean? = true, // true = Dark/Saffron, false = Warm Light Wood
  val aiWins: Int = 0,
  val aiLosses: Int = 0,
  val aiDraws: Int = 0,
  val onlineWins: Int = 0,
  val onlineLosses: Int = 0,
  val onlineDraws: Int = 0,
  val pvpGames: Int = 0,
  val localPlayerName: String = "Player",
  val countryFlag: String = "🇮🇳",
  val avatarIndex: Int = 0,
  val playerSinceText: String = "",
  val coins: Int = 50,
  val localPoints: Int = 0,
  val localElo: Double = 1000.0,
  val winStreak: Int = 0,
  val dailyStreakDays: Int = 1,
  val lastStreakClaimDay: Long = -1L,
  val lastFreeCoinsMs: Long = 0L,
  val matchStake: Int = 0,
  val proUnlocked: Boolean = false,
  val selectedBoardSkin: String = BoardSkin.CLASSIC_OAK.id,
  val unlockedSkins: Set<String> = setOf(BoardSkin.CLASSIC_OAK.id),
  val unlockedAchievements: Set<String> = emptySet(),
  val recentGames: List<RecentGameRecord> = emptyList(),
  val friends: List<FriendRecord> = emptyList(),
  val directMessages: List<DirectMessageRecord> = emptyList(),
) {
  val totalPlayedGames: Int
    get() = aiWins + aiLosses + aiDraws + onlineWins + onlineLosses + onlineDraws + pvpGames

  val totalWins: Int
    get() = aiWins + onlineWins

  val totalLosses: Int
    get() = aiLosses + onlineLosses

  val totalDraws: Int
    get() = aiDraws + onlineDraws + pvpGames

  val canClaimDailyStreakToday: Boolean
    get() = lastStreakClaimDay < MillsProgression.currentEpochDay()

  val boardSkin: BoardSkin
    get() = BoardSkin.fromId(selectedBoardSkin)
}

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val HAPTICS = booleanPreferencesKey("haptics_enabled")
    val SOUND_EFFECTS = booleanPreferencesKey("sound_effects_enabled")
    val ALLOW_FLYING = booleanPreferencesKey("allow_flying")
    val THEME_MODE = intPreferencesKey("theme_mode") // legacy key
    val APP_THEME_MODE = stringPreferencesKey("app_theme_mode_v2") // dark | saffron | light
    val AI_WINS = intPreferencesKey("ai_wins")
    val AI_LOSSES = intPreferencesKey("ai_losses")
    val AI_DRAWS = intPreferencesKey("ai_draws")
    val ONLINE_WINS = intPreferencesKey("online_wins")
    val ONLINE_LOSSES = intPreferencesKey("online_losses")
    val ONLINE_DRAWS = intPreferencesKey("online_draws")
    val PVP_GAMES = intPreferencesKey("pvp_games")
    val LOCAL_NAME = stringPreferencesKey("local_player_name")
    val COUNTRY_FLAG = stringPreferencesKey("country_flag")
    val AVATAR_INDEX = intPreferencesKey("avatar_index")
    val PLAYER_SINCE = stringPreferencesKey("player_since")
    val COINS = intPreferencesKey("coins")
    val LOCAL_POINTS = intPreferencesKey("local_points")
    val LOCAL_ELO = doublePreferencesKey("local_elo")
    val WIN_STREAK = intPreferencesKey("win_streak")
    val DAILY_STREAK_DAYS = intPreferencesKey("daily_streak_days")
    val LAST_STREAK_CLAIM_DAY = longPreferencesKey("last_streak_claim_day")
    val LAST_FREE_COINS_MS = longPreferencesKey("last_free_coins_ms")
    val MATCH_STAKE = intPreferencesKey("match_stake")
    val PRO_UNLOCKED = booleanPreferencesKey("pro_unlocked")
    val SELECTED_SKIN = stringPreferencesKey("selected_board_skin")
    val UNLOCKED_SKINS = stringSetPreferencesKey("unlocked_skins")
    val UNLOCKED_ACHIEVEMENTS = stringSetPreferencesKey("unlocked_achievements")
    val RECENT_GAMES_JSON = stringPreferencesKey("recent_games_json")
    val FRIENDS_JSON = stringPreferencesKey("friends_json")
    val DIRECT_MESSAGES_JSON = stringPreferencesKey("direct_messages_json")
  }

  val settingsFlow: Flow<MillsSettings> =
    context.millsDataStore.data.map { prefs ->
      val rawTheme = prefs[Keys.APP_THEME_MODE]
      val resolvedTheme =
        if (rawTheme == null) AppThemeMode.DARK else AppThemeMode.fromId(rawTheme)
      MillsSettings(
        hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
        soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS] ?: true,
        allowFlying = prefs[Keys.ALLOW_FLYING] ?: true,
        themeMode = resolvedTheme,
        darkThemeOverride = resolvedTheme != AppThemeMode.LIGHT,
        aiWins = prefs[Keys.AI_WINS] ?: 0,
        aiLosses = prefs[Keys.AI_LOSSES] ?: 0,
        aiDraws = prefs[Keys.AI_DRAWS] ?: 0,
        onlineWins = prefs[Keys.ONLINE_WINS] ?: 0,
        onlineLosses = prefs[Keys.ONLINE_LOSSES] ?: 0,
        onlineDraws = prefs[Keys.ONLINE_DRAWS] ?: 0,
        pvpGames = prefs[Keys.PVP_GAMES] ?: 0,
        localPlayerName = prefs[Keys.LOCAL_NAME] ?: "Player",
        countryFlag = prefs[Keys.COUNTRY_FLAG] ?: "🇮🇳",
        avatarIndex = prefs[Keys.AVATAR_INDEX] ?: 0,
        playerSinceText = prefs[Keys.PLAYER_SINCE] ?: MillsProgression.formatMonthYear(),
        coins = prefs[Keys.COINS] ?: 50,
        localPoints = prefs[Keys.LOCAL_POINTS] ?: 0,
        localElo = prefs[Keys.LOCAL_ELO] ?: 1000.0,
        winStreak = prefs[Keys.WIN_STREAK] ?: 0,
        dailyStreakDays = prefs[Keys.DAILY_STREAK_DAYS] ?: 1,
        lastStreakClaimDay = prefs[Keys.LAST_STREAK_CLAIM_DAY] ?: -1L,
        lastFreeCoinsMs = prefs[Keys.LAST_FREE_COINS_MS] ?: 0L,
        matchStake = prefs[Keys.MATCH_STAKE] ?: 0,
        proUnlocked = prefs[Keys.PRO_UNLOCKED] ?: false,
        selectedBoardSkin = prefs[Keys.SELECTED_SKIN] ?: BoardSkin.CLASSIC_OAK.id,
        unlockedSkins = prefs[Keys.UNLOCKED_SKINS] ?: setOf(BoardSkin.CLASSIC_OAK.id),
        unlockedAchievements = prefs[Keys.UNLOCKED_ACHIEVEMENTS] ?: emptySet(),
        recentGames = RecentGamesCodec.decode(prefs[Keys.RECENT_GAMES_JSON].orEmpty()),
        friends = FriendsCodec.decode(prefs[Keys.FRIENDS_JSON].orEmpty()),
        directMessages = DirectMessagesCodec.decode(prefs[Keys.DIRECT_MESSAGES_JSON].orEmpty()),
      )
    }

  suspend fun setHapticsEnabled(enabled: Boolean) {
    context.millsDataStore.edit { it[Keys.HAPTICS] = enabled }
  }

  suspend fun setSoundEffectsEnabled(enabled: Boolean) {
    context.millsDataStore.edit { it[Keys.SOUND_EFFECTS] = enabled }
  }

  suspend fun setAllowFlying(enabled: Boolean) {
    context.millsDataStore.edit { it[Keys.ALLOW_FLYING] = enabled }
  }

  suspend fun setLocalPlayerName(name: String) {
    val clean = name.trim().take(24).ifEmpty { "Player" }
    context.millsDataStore.edit { prefs ->
      ensurePlayerSince(prefs)
      prefs[Keys.LOCAL_NAME] = clean
    }
  }

  suspend fun setCountryFlag(flag: String) {
    context.millsDataStore.edit { prefs ->
      ensurePlayerSince(prefs)
      prefs[Keys.COUNTRY_FLAG] = flag
    }
  }

  suspend fun setAvatarIndex(index: Int) {
    val bounded = index.coerceIn(0, AVATAR_PRESETS.lastIndex)
    context.millsDataStore.edit { prefs ->
      ensurePlayerSince(prefs)
      prefs[Keys.AVATAR_INDEX] = bounded
    }
  }

  suspend fun setMatchStake(stake: Int) {
    val clean = if (stake in MATCH_STAKES) stake else 0
    context.millsDataStore.edit { it[Keys.MATCH_STAKE] = clean }
  }

  suspend fun addCoins(amount: Int) {
    context.millsDataStore.edit { prefs ->
      ensurePlayerSince(prefs)
      val current = prefs[Keys.COINS] ?: 50
      prefs[Keys.COINS] = (current + amount).coerceAtLeast(0)
      evaluateAchievements(prefs)
    }
  }

  suspend fun claimDailyStreak(): Int {
    var granted = 0
    val today = MillsProgression.currentEpochDay()
    context.millsDataStore.edit { prefs ->
      ensurePlayerSince(prefs)
      val lastDay = prefs[Keys.LAST_STREAK_CLAIM_DAY] ?: -1L
      if (lastDay >= today) return@edit

      val prevDays = prefs[Keys.DAILY_STREAK_DAYS] ?: 1
      val newDays =
        when {
          lastDay == -1L -> prevDays.coerceAtLeast(1)
          lastDay == today - 1L -> prevDays + 1
          else -> 1
        }
      granted = MillsProgression.dailyStreakRewardCoins(newDays)
      prefs[Keys.DAILY_STREAK_DAYS] = newDays
      prefs[Keys.LAST_STREAK_CLAIM_DAY] = today
      prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 50) + granted
      evaluateAchievements(prefs)
    }
    return granted
  }

  suspend fun claimFreeCoins(nowMs: Long = System.currentTimeMillis()): Int {
    var granted = 0
    context.millsDataStore.edit { prefs ->
      ensurePlayerSince(prefs)
      val lastClaim = prefs[Keys.LAST_FREE_COINS_MS] ?: 0L
      if (nowMs - lastClaim < MillsProgression.FREE_COINS_COOLDOWN_MS) return@edit
      val isPro = prefs[Keys.PRO_UNLOCKED] ?: false
      granted = if (isPro) 40 else 25
      prefs[Keys.LAST_FREE_COINS_MS] = nowMs
      prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 50) + granted
      evaluateAchievements(prefs)
    }
    return granted
  }

  suspend fun unlockProWithCoins(): Boolean {
    var succeeded = false
    context.millsDataStore.edit { prefs ->
      ensurePlayerSince(prefs)
      if (prefs[Keys.PRO_UNLOCKED] == true) {
        succeeded = true
        return@edit
      }
      val coins = prefs[Keys.COINS] ?: 50
      if (coins < MillsProgression.PRO_UNLOCK_COIN_COST) return@edit

      prefs[Keys.COINS] = coins - MillsProgression.PRO_UNLOCK_COIN_COST
      prefs[Keys.PRO_UNLOCKED] = true
      val skins = (prefs[Keys.UNLOCKED_SKINS] ?: setOf(BoardSkin.CLASSIC_OAK.id)).toMutableSet()
      BoardSkin.entries.forEach { skins.add(it.id) }
      prefs[Keys.UNLOCKED_SKINS] = skins
      evaluateAchievements(prefs)
      succeeded = true
    }
    return succeeded
  }

  suspend fun selectOrBuyBoardSkin(skin: BoardSkin): Boolean {
    var succeeded = false
    context.millsDataStore.edit { prefs ->
      ensurePlayerSince(prefs)
      val unlocked = (prefs[Keys.UNLOCKED_SKINS] ?: setOf(BoardSkin.CLASSIC_OAK.id)).toMutableSet()
      val isPro = prefs[Keys.PRO_UNLOCKED] ?: false

      if (skin.id in unlocked || (skin.requiresPro && isPro)) {
        unlocked.add(skin.id)
        prefs[Keys.UNLOCKED_SKINS] = unlocked
        prefs[Keys.SELECTED_SKIN] = skin.id
        succeeded = true
      } else {
        if (skin.requiresPro && !isPro) return@edit
        val coins = prefs[Keys.COINS] ?: 50
        if (coins < skin.coinCost) return@edit
        prefs[Keys.COINS] = coins - skin.coinCost
        unlocked.add(skin.id)
        prefs[Keys.UNLOCKED_SKINS] = unlocked
        prefs[Keys.SELECTED_SKIN] = skin.id
        succeeded = true
      }
      evaluateAchievements(prefs)
    }
    return succeeded
  }

  suspend fun setThemeMode(mode: AppThemeMode) {
    context.millsDataStore.edit { it[Keys.APP_THEME_MODE] = mode.id }
  }

  suspend fun cycleThemeMode(currentMode: AppThemeMode) {
    val next =
      when (currentMode) {
        AppThemeMode.SAFFRON -> AppThemeMode.DARK
        AppThemeMode.DARK -> AppThemeMode.LIGHT
        AppThemeMode.LIGHT -> AppThemeMode.SAFFRON
      }
    setThemeMode(next)
  }

  suspend fun addOrUpdateFriend(friend: FriendRecord) {
    val cleanUid = friend.uid.trim()
    if (cleanUid.isBlank()) return
    context.millsDataStore.edit { prefs ->
      ensurePlayerSince(prefs)
      val current = FriendsCodec.decode(prefs[Keys.FRIENDS_JSON].orEmpty())
      val existing = current.firstOrNull { it.uid == cleanUid }
      val normalized =
        friend.copy(
          uid = cleanUid,
          name = friend.name.trim().take(24).ifBlank { "Player" },
          flag = friend.flag.ifBlank { "🇮🇳" },
          avatarIndex = friend.avatarIndex.coerceIn(0, AVATAR_PRESETS.lastIndex),
          elo = friend.elo.coerceIn(100, 5000),
          addedAtMs = existing?.addedAtMs ?: friend.addedAtMs,
        )
      val updated = listOf(normalized) + current.filterNot { it.uid == cleanUid }
      prefs[Keys.FRIENDS_JSON] = FriendsCodec.encode(updated)
    }
  }

  suspend fun removeFriend(friendUid: String) {
    context.millsDataStore.edit { prefs ->
      val current = FriendsCodec.decode(prefs[Keys.FRIENDS_JSON].orEmpty())
      prefs[Keys.FRIENDS_JSON] = FriendsCodec.encode(current.filterNot { it.uid == friendUid })
    }
  }

  suspend fun addDirectMessage(message: DirectMessageRecord) {
    if (message.friendUid.isBlank() || message.text.isBlank()) return
    context.millsDataStore.edit { prefs ->
      val current = DirectMessagesCodec.decode(prefs[Keys.DIRECT_MESSAGES_JSON].orEmpty())
      if (current.any { it.id == message.id }) return@edit
      val updated = (current + message).sortedBy { it.timestampMs }
      prefs[Keys.DIRECT_MESSAGES_JSON] = DirectMessagesCodec.encode(updated)
    }
  }

  suspend fun recordDetailedMatch(
    isOnline: Boolean,
    isVsAi: Boolean,
    aiDifficulty: AiDifficulty?,
    humanWon: Boolean,
    isDraw: Boolean,
    opponentUid: String = "",
    opponentName: String,
    opponentFlag: String,
    opponentAvatarIndex: Int,
    opponentElo: Double = 1020.0,
  ) {
    context.millsDataStore.edit { prefs ->
      ensurePlayerSince(prefs)
      val currentCoins = prefs[Keys.COINS] ?: 50
      val chosenStake = prefs[Keys.MATCH_STAKE] ?: 0
      val effectiveStake = chosenStake.coerceAtMost(currentCoins)

      val coinsDelta =
        when {
          isDraw -> 5
          !isOnline && !isVsAi -> 10 // Pass & Play participation reward
          humanWon -> if (effectiveStake > 0) effectiveStake else if (isOnline) 25 else 15
          else -> -effectiveStake
        }

      val pointsDelta =
        when {
          isDraw -> 3
          !isOnline && !isVsAi -> 5
          humanWon -> if (isOnline) 15 else 12
          else -> 0
        }

      val currentElo = prefs[Keys.LOCAL_ELO] ?: 1000.0
      val eloDelta =
        if (!isOnline && !isVsAi) {
          0.0
        } else {
          MillsProgression.computeEloDelta(
            playerElo = currentElo,
            opponentElo = opponentElo,
            won = humanWon,
            isDraw = isDraw,
          )
        }

      if (isOnline) {
        when {
          isDraw -> prefs[Keys.ONLINE_DRAWS] = (prefs[Keys.ONLINE_DRAWS] ?: 0) + 1
          humanWon -> {
            prefs[Keys.ONLINE_WINS] = (prefs[Keys.ONLINE_WINS] ?: 0) + 1
            prefs[Keys.WIN_STREAK] = (prefs[Keys.WIN_STREAK] ?: 0) + 1
          }
          else -> {
            prefs[Keys.ONLINE_LOSSES] = (prefs[Keys.ONLINE_LOSSES] ?: 0) + 1
            prefs[Keys.WIN_STREAK] = 0
          }
        }
      } else if (isVsAi) {
        when {
          isDraw -> prefs[Keys.AI_DRAWS] = (prefs[Keys.AI_DRAWS] ?: 0) + 1
          humanWon -> {
            prefs[Keys.AI_WINS] = (prefs[Keys.AI_WINS] ?: 0) + 1
            prefs[Keys.WIN_STREAK] = (prefs[Keys.WIN_STREAK] ?: 0) + 1
          }
          else -> {
            prefs[Keys.AI_LOSSES] = (prefs[Keys.AI_LOSSES] ?: 0) + 1
            prefs[Keys.WIN_STREAK] = 0
          }
        }
      } else {
        prefs[Keys.PVP_GAMES] = (prefs[Keys.PVP_GAMES] ?: 0) + 1
      }

      prefs[Keys.COINS] = (currentCoins + coinsDelta).coerceAtLeast(0)
      prefs[Keys.LOCAL_POINTS] = (prefs[Keys.LOCAL_POINTS] ?: 0) + pointsDelta
      prefs[Keys.LOCAL_ELO] = (currentElo + eloDelta).coerceAtLeast(600.0)

      val modeLabel =
        when {
          isOnline -> "Online"
          isVsAi -> "Bot (${aiDifficulty?.label ?: "Medium"})"
          else -> "Pass & Play"
        }

      val record =
        RecentGameRecord(
          opponentUid = opponentUid,
          opponentName = opponentName,
          opponentFlag = opponentFlag,
          opponentAvatarIndex = opponentAvatarIndex.coerceIn(0, AVATAR_PRESETS.lastIndex),
          coinsDelta = coinsDelta,
          pointsDelta = pointsDelta,
          eloDelta = eloDelta,
          won = humanWon,
          isDraw = isDraw,
          modeLabel = modeLabel,
          timestampMs = System.currentTimeMillis(),
        )
      val existing = RecentGamesCodec.decode(prefs[Keys.RECENT_GAMES_JSON].orEmpty())
      prefs[Keys.RECENT_GAMES_JSON] = RecentGamesCodec.encode(listOf(record) + existing)

      // Unlock difficulty & mode achievements before checking general rules
      val unlocked = (prefs[Keys.UNLOCKED_ACHIEVEMENTS] ?: emptySet()).toMutableSet()
      var bonusCoins = 0
      fun grant(id: String) {
        if (unlocked.add(id)) {
          bonusCoins += ALL_ACHIEVEMENTS.firstOrNull { it.id == id }?.coinReward ?: 0
        }
      }

      if (isVsAi && humanWon) {
        when (aiDifficulty) {
          AiDifficulty.EASY -> grant("bot_easy")
          AiDifficulty.MEDIUM -> grant("bot_medium")
          AiDifficulty.HARD -> grant("bot_hard")
          null -> Unit
        }
      }
      if (isOnline && humanWon) {
        grant("online_win")
      }
      prefs[Keys.UNLOCKED_ACHIEVEMENTS] = unlocked
      if (bonusCoins > 0) {
        prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 50) + bonusCoins
      }

      evaluateAchievements(prefs)
    }
  }

  private fun ensurePlayerSince(prefs: androidx.datastore.preferences.core.MutablePreferences) {
    if (prefs[Keys.PLAYER_SINCE].isNullOrBlank()) {
      prefs[Keys.PLAYER_SINCE] = MillsProgression.formatMonthYear()
    }
  }

  private fun evaluateAchievements(prefs: androidx.datastore.preferences.core.MutablePreferences) {
    val unlocked = (prefs[Keys.UNLOCKED_ACHIEVEMENTS] ?: emptySet()).toMutableSet()
    var bonusCoins = 0

    fun grant(id: String) {
      if (unlocked.add(id)) {
        bonusCoins += ALL_ACHIEVEMENTS.firstOrNull { it.id == id }?.coinReward ?: 0
      }
    }

    val totalGames =
      (prefs[Keys.AI_WINS] ?: 0) +
        (prefs[Keys.AI_LOSSES] ?: 0) +
        (prefs[Keys.AI_DRAWS] ?: 0) +
        (prefs[Keys.ONLINE_WINS] ?: 0) +
        (prefs[Keys.ONLINE_LOSSES] ?: 0) +
        (prefs[Keys.ONLINE_DRAWS] ?: 0) +
        (prefs[Keys.PVP_GAMES] ?: 0)
    val totalWins = (prefs[Keys.AI_WINS] ?: 0) + (prefs[Keys.ONLINE_WINS] ?: 0)
    val winStreak = prefs[Keys.WIN_STREAK] ?: 0
    val dailyStreak = prefs[Keys.DAILY_STREAK_DAYS] ?: 1
    val coins = prefs[Keys.COINS] ?: 50
    val isPro = prefs[Keys.PRO_UNLOCKED] ?: false
    val skinsCount = (prefs[Keys.UNLOCKED_SKINS] ?: setOf(BoardSkin.CLASSIC_OAK.id)).size

    if (totalGames >= 1) grant("first_game")
    if (totalWins >= 1) grant("first_win")
    if (winStreak >= 3) grant("streak_3")
    if (dailyStreak >= 3) grant("daily_3")
    if (dailyStreak >= 7) grant("daily_7")
    if (coins >= 150) grant("coin_collector")
    if (totalGames >= 10) grant("veteran_10")
    if (isPro || skinsCount > 1) grant("royal_pro")

    prefs[Keys.UNLOCKED_ACHIEVEMENTS] = unlocked
    if (bonusCoins > 0) {
      prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 50) + bonusCoins
    }
  }
}
