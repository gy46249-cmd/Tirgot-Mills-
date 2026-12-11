package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.millsDataStore by preferencesDataStore(name = "mills_prefs")

data class MillsSettings(
  val hapticsEnabled: Boolean = true,
  val allowFlying: Boolean = true,
  val darkThemeOverride: Boolean? = true, // true = CoolPlay Slate & Wood, false = Warm Light Wood
  val aiWins: Int = 0,
  val aiLosses: Int = 0,
  val pvpGames: Int = 0,
  val localPlayerName: String = "Player",
  val countryFlag: String = "🇮🇳",
  val coins: Int = 50,
  val winStreak: Int = 0,
)

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val HAPTICS = booleanPreferencesKey("haptics_enabled")
    val ALLOW_FLYING = booleanPreferencesKey("allow_flying")
    val THEME_MODE = intPreferencesKey("theme_mode") // 1 = slate dark, 2 = warm light
    val AI_WINS = intPreferencesKey("ai_wins")
    val AI_LOSSES = intPreferencesKey("ai_losses")
    val PVP_GAMES = intPreferencesKey("pvp_games")
    val LOCAL_NAME = stringPreferencesKey("local_player_name")
    val COUNTRY_FLAG = stringPreferencesKey("country_flag")
    val COINS = intPreferencesKey("coins")
    val WIN_STREAK = intPreferencesKey("win_streak")
  }

  val settingsFlow: Flow<MillsSettings> =
    context.millsDataStore.data.map { prefs ->
      val themeCode = prefs[Keys.THEME_MODE] ?: 1
      MillsSettings(
        hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
        allowFlying = prefs[Keys.ALLOW_FLYING] ?: true,
        darkThemeOverride =
          when (themeCode) {
            2 -> false
            else -> true
          },
        aiWins = prefs[Keys.AI_WINS] ?: 0,
        aiLosses = prefs[Keys.AI_LOSSES] ?: 0,
        pvpGames = prefs[Keys.PVP_GAMES] ?: 0,
        localPlayerName = prefs[Keys.LOCAL_NAME] ?: "Player",
        countryFlag = prefs[Keys.COUNTRY_FLAG] ?: "🇮🇳",
        coins = prefs[Keys.COINS] ?: 50,
        winStreak = prefs[Keys.WIN_STREAK] ?: 0,
      )
    }

  suspend fun setHapticsEnabled(enabled: Boolean) {
    context.millsDataStore.edit { it[Keys.HAPTICS] = enabled }
  }

  suspend fun setAllowFlying(enabled: Boolean) {
    context.millsDataStore.edit { it[Keys.ALLOW_FLYING] = enabled }
  }

  suspend fun setLocalPlayerName(name: String) {
    val clean = name.trim().take(24).ifEmpty { "Player" }
    context.millsDataStore.edit { it[Keys.LOCAL_NAME] = clean }
  }

  suspend fun setCountryFlag(flag: String) {
    context.millsDataStore.edit { it[Keys.COUNTRY_FLAG] = flag }
  }

  suspend fun addCoins(amount: Int) {
    context.millsDataStore.edit { prefs ->
      val current = prefs[Keys.COINS] ?: 50
      prefs[Keys.COINS] = (current + amount).coerceAtLeast(0)
    }
  }

  suspend fun cycleThemeMode(currentDarkOverride: Boolean?) {
    val nextCode = if (currentDarkOverride == false) 1 else 2
    context.millsDataStore.edit { it[Keys.THEME_MODE] = nextCode }
  }

  suspend fun recordMatchResult(isVsAi: Boolean, humanWon: Boolean) {
    context.millsDataStore.edit { prefs ->
      if (isVsAi) {
        if (humanWon) {
          prefs[Keys.AI_WINS] = (prefs[Keys.AI_WINS] ?: 0) + 1
          prefs[Keys.WIN_STREAK] = (prefs[Keys.WIN_STREAK] ?: 0) + 1
          prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 50) + 25
        } else {
          prefs[Keys.AI_LOSSES] = (prefs[Keys.AI_LOSSES] ?: 0) + 1
          prefs[Keys.WIN_STREAK] = 0
        }
      } else {
        prefs[Keys.PVP_GAMES] = (prefs[Keys.PVP_GAMES] ?: 0) + 1
        prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 50) + 10
      }
    }
  }
}
