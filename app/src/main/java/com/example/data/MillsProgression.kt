package com.example.data

import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

data class CountryOption(
  val flag: String,
  val name: String,
  val code: String = "",
)

fun isoToFlagEmoji(countryCode: String): String {
  val upper = countryCode.trim().uppercase(Locale.ENGLISH)
  if (upper.length != 2 || !upper.all { it in 'A'..'Z' }) return "🌍"
  val first = Character.toChars(0x1F1E6 + (upper[0] - 'A'))
  val second = Character.toChars(0x1F1E6 + (upper[1] - 'A'))
  return String(first) + String(second)
}

val ALL_COUNTRIES: List<CountryOption> by lazy {
  val all =
    Locale.getISOCountries()
      .mapNotNull { code ->
        val cleanCode = code.trim().uppercase(Locale.ENGLISH)
        if (cleanCode.length != 2) return@mapNotNull null
        val display = Locale("", cleanCode).getDisplayCountry(Locale.ENGLISH).trim()
        if (display.isBlank() || display.equals(cleanCode, ignoreCase = true)) {
          return@mapNotNull null
        }
        CountryOption(
          flag = isoToFlagEmoji(cleanCode),
          name = display,
          code = cleanCode,
        )
      }
      .distinctBy { it.flag }
      .sortedBy { it.name.lowercase(Locale.ENGLISH) }

  val india = all.firstOrNull { it.code == "IN" } ?: CountryOption("🇮🇳", "India", "IN")
  listOf(india) + all.filterNot { it.code == "IN" }
}

val COUNTRY_OPTIONS: List<CountryOption>
  get() = ALL_COUNTRIES

fun countryNameForFlag(flag: String): String {
  return ALL_COUNTRIES.firstOrNull { it.flag == flag }?.name ?: "International"
}

data class AvatarPreset(
  val index: Int,
  val label: String,
  val gradient: List<Color>,
  val accentTint: Color,
)

val AVATAR_PRESETS =
  listOf(
    AvatarPreset(0, "Highland Sunrise", listOf(Color(0xFF91B876), Color(0xFF4B7544), Color(0xFF2B462C)), Color(0xFFF6E7C1)),
    AvatarPreset(1, "Skyline Flight", listOf(Color(0xFFE79586), Color(0xFFB56A78), Color(0xFF5D3A58)), Color(0xFFFFEDE8)),
    AvatarPreset(2, "Ocean Dusk", listOf(Color(0xFF63A1CF), Color(0xFF346794), Color(0xFF1A3756)), Color(0xFFDDF1FF)),
    AvatarPreset(3, "Amber Dunes", listOf(Color(0xFFE7A94E), Color(0xFFB86E26), Color(0xFF663811)), Color(0xFFFFF0D4)),
    AvatarPreset(4, "Royal Twilight", listOf(Color(0xFF8378D6), Color(0xFF50469B), Color(0xFF282259)), Color(0xFFE7E4FF)),
    AvatarPreset(5, "Emerald Pines", listOf(Color(0xFF53B376), Color(0xFF2B7A4B), Color(0xFF144229)), Color(0xFFD7FCE5)),
    AvatarPreset(6, "Crimson Crest", listOf(Color(0xFFE06458), Color(0xFFA6342F), Color(0xFF541819)), Color(0xFFFFE1DF)),
    AvatarPreset(7, "Aurora Slate", listOf(Color(0xFF49A9AF), Color(0xFF296473), Color(0xFF17313D)), Color(0xFFD6F9FA)),
  )

enum class BoardSkin(
  val id: String,
  val title: String,
  val subtitle: String,
  val coinCost: Int,
  val requiresPro: Boolean,
  val previewTop: Color,
  val previewBottom: Color,
  val previewLine: Color,
) {
  CLASSIC_OAK(
    id = "classic_oak",
    title = "Classic Oak",
    subtitle = "Warm golden maple wood",
    coinCost = 0,
    requiresPro = false,
    previewTop = Color(0xFFE7BD87),
    previewBottom = Color(0xFFC99155),
    previewLine = Color(0xFF2B1C11),
  ),
  DARK_WALNUT(
    id = "dark_walnut",
    title = "Royal Walnut",
    subtitle = "Deep espresso wood & brass lines",
    coinCost = 60,
    requiresPro = false,
    previewTop = Color(0xFF473327),
    previewBottom = Color(0xFF2B1D15),
    previewLine = Color(0xFFE6BE6A),
  ),
  EMERALD_FELT(
    id = "emerald_felt",
    title = "Emerald Felt",
    subtitle = "Tournament felt & ivory inlay",
    coinCost = 100,
    requiresPro = true,
    previewTop = Color(0xFF245940),
    previewBottom = Color(0xFF153827),
    previewLine = Color(0xFFECDFC4),
  ),
  OBSIDIAN_GOLD(
    id = "obsidian_gold",
    title = "Obsidian Gold",
    subtitle = "Sleek charcoal stone & gold grid",
    coinCost = 140,
    requiresPro = true,
    previewTop = Color(0xFF33363D),
    previewBottom = Color(0xFF1D1F24),
    previewLine = Color(0xFFF2C14E),
  );

  companion object {
    fun fromId(id: String?): BoardSkin = entries.firstOrNull { it.id == id } ?: CLASSIC_OAK
  }
}

val MATCH_STAKES = listOf(0, 25, 50, 100)

data class RecentGameRecord(
  val opponentUid: String = "",
  val opponentName: String,
  val opponentFlag: String,
  val opponentAvatarIndex: Int,
  val coinsDelta: Int,
  val pointsDelta: Int,
  val eloDelta: Double,
  val won: Boolean,
  val isDraw: Boolean,
  val modeLabel: String,
  val timestampMs: Long,
)

data class FriendRecord(
  val uid: String,
  val name: String,
  val flag: String = "🇮🇳",
  val avatarIndex: Int = 0,
  val elo: Int = 1000,
  val addedAtMs: Long = System.currentTimeMillis(),
)

data class DirectMessageRecord(
  val id: String,
  val friendUid: String,
  val senderId: String,
  val senderName: String,
  val text: String,
  val timestampMs: Long,
)

object RecentGamesCodec {
  private const val MAX_RECORDS = 25

  fun decode(rawJson: String): List<RecentGameRecord> {
    if (rawJson.isBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(rawJson)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val oppName = obj.optString("opponentName", "Opponent")
          val fallbackUid =
            obj.optString("opponentUid", "").ifBlank {
              "recent_${oppName.lowercase(Locale.ENGLISH).replace(Regex("[^a-z0-9]"), "_")}"
            }
          add(
            RecentGameRecord(
              opponentUid = fallbackUid,
              opponentName = oppName,
              opponentFlag = obj.optString("opponentFlag", "🇮🇳"),
              opponentAvatarIndex = obj.optInt("opponentAvatarIndex", 0),
              coinsDelta = obj.optInt("coinsDelta", 0),
              pointsDelta = obj.optInt("pointsDelta", 0),
              eloDelta = obj.optDouble("eloDelta", 0.0),
              won = obj.optBoolean("won", false),
              isDraw = obj.optBoolean("isDraw", false),
              modeLabel = obj.optString("modeLabel", "Match"),
              timestampMs = obj.optLong("timestampMs", 0L),
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  fun encode(records: List<RecentGameRecord>): String {
    val array = JSONArray()
    records.take(MAX_RECORDS).forEach { rec ->
      val obj =
        JSONObject()
          .put("opponentUid", rec.opponentUid)
          .put("opponentName", rec.opponentName)
          .put("opponentFlag", rec.opponentFlag)
          .put("opponentAvatarIndex", rec.opponentAvatarIndex)
          .put("coinsDelta", rec.coinsDelta)
          .put("pointsDelta", rec.pointsDelta)
          .put("eloDelta", rec.eloDelta)
          .put("won", rec.won)
          .put("isDraw", rec.isDraw)
          .put("modeLabel", rec.modeLabel)
          .put("timestampMs", rec.timestampMs)
      array.put(obj)
    }
    return array.toString()
  }
}

object FriendsCodec {
  private const val MAX_FRIENDS = 80

  fun decode(rawJson: String): List<FriendRecord> {
    if (rawJson.isBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(rawJson)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val uid = obj.optString("uid", "").trim()
          if (uid.isBlank()) continue
          add(
            FriendRecord(
              uid = uid,
              name = obj.optString("name", "Player"),
              flag = obj.optString("flag", "🇮🇳"),
              avatarIndex = obj.optInt("avatarIndex", 0),
              elo = obj.optInt("elo", 1000),
              addedAtMs = obj.optLong("addedAtMs", 0L),
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  fun encode(friends: List<FriendRecord>): String {
    val array = JSONArray()
    friends.take(MAX_FRIENDS).forEach { f ->
      val obj =
        JSONObject()
          .put("uid", f.uid)
          .put("name", f.name)
          .put("flag", f.flag)
          .put("avatarIndex", f.avatarIndex)
          .put("elo", f.elo)
          .put("addedAtMs", f.addedAtMs)
      array.put(obj)
    }
    return array.toString()
  }
}

object DirectMessagesCodec {
  private const val MAX_MESSAGES = 240

  fun decode(rawJson: String): List<DirectMessageRecord> {
    if (rawJson.isBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(rawJson)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val id = obj.optString("id", "").trim()
          val friendUid = obj.optString("friendUid", "").trim()
          val text = obj.optString("text", "")
          if (id.isBlank() || friendUid.isBlank() || text.isBlank()) continue
          add(
            DirectMessageRecord(
              id = id,
              friendUid = friendUid,
              senderId = obj.optString("senderId", ""),
              senderName = obj.optString("senderName", "Player"),
              text = text,
              timestampMs = obj.optLong("timestampMs", 0L),
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  fun encode(messages: List<DirectMessageRecord>): String {
    val array = JSONArray()
    messages.takeLast(MAX_MESSAGES).forEach { msg ->
      val obj =
        JSONObject()
          .put("id", msg.id)
          .put("friendUid", msg.friendUid)
          .put("senderId", msg.senderId)
          .put("senderName", msg.senderName)
          .put("text", msg.text)
          .put("timestampMs", msg.timestampMs)
      array.put(obj)
    }
    return array.toString()
  }
}

data class AchievementDef(
  val id: String,
  val title: String,
  val description: String,
  val coinReward: Int,
  val badgeColor: Color,
)

val ALL_ACHIEVEMENTS =
  listOf(
    AchievementDef(
      id = "first_game",
      title = "First Move",
      description = "Complete your very first game of Mills",
      coinReward = 15,
      badgeColor = Color(0xFFE5534B),
    ),
    AchievementDef(
      id = "first_win",
      title = "First Victory",
      description = "Win a match against a bot or online player",
      coinReward = 25,
      badgeColor = Color(0xFF4CAF50),
    ),
    AchievementDef(
      id = "streak_3",
      title = "On Fire",
      description = "Win 3 matches in a row",
      coinReward = 35,
      badgeColor = Color(0xFFF28B3C),
    ),
    AchievementDef(
      id = "daily_3",
      title = "Daily Habit",
      description = "Reach a 3-day daily play streak",
      coinReward = 40,
      badgeColor = Color(0xFFFF7043),
    ),
    AchievementDef(
      id = "daily_7",
      title = "Weekly Legend",
      description = "Reach a 7-day daily play streak",
      coinReward = 75,
      badgeColor = Color(0xFFF2C14E),
    ),
    AchievementDef(
      id = "bot_easy",
      title = "Warming Up",
      description = "Defeat the Easy Bot",
      coinReward = 20,
      badgeColor = Color(0xFF5D8AF2),
    ),
    AchievementDef(
      id = "bot_medium",
      title = "Board Tactician",
      description = "Defeat the Medium Bot",
      coinReward = 35,
      badgeColor = Color(0xFF4F9D8F),
    ),
    AchievementDef(
      id = "bot_hard",
      title = "Grand Strategist",
      description = "Defeat the Hard Bot",
      coinReward = 60,
      badgeColor = Color(0xFF9C6ADE),
    ),
    AchievementDef(
      id = "online_win",
      title = "World Challenger",
      description = "Win an Online Quick Match or Friend room",
      coinReward = 40,
      badgeColor = Color(0xFF3E8EDE),
    ),
    AchievementDef(
      id = "coin_collector",
      title = "Coin Vault",
      description = "Hold 150 or more Coins at once",
      coinReward = 25,
      badgeColor = Color(0xFF59B34D),
    ),
    AchievementDef(
      id = "veteran_10",
      title = "Veteran Player",
      description = "Complete 10 total games",
      coinReward = 50,
      badgeColor = Color(0xFFD4A345),
    ),
    AchievementDef(
      id = "royal_pro",
      title = "Royal Patron",
      description = "Unlock Royal Pro or collect a new board skin",
      coinReward = 30,
      badgeColor = Color(0xFFE6BE6A),
    ),
  )

data class PlayerRankSummary(
  val worldWeek: Int,
  val countryWeek: Int,
  val worldYear: Int,
  val countryYear: Int,
)

object MillsProgression {
  const val PRO_UNLOCK_COIN_COST = 200
  const val FREE_COINS_COOLDOWN_MS = 6L * 60L * 60L * 1000L // 6 hours

  fun currentEpochDay(nowMs: Long = System.currentTimeMillis()): Long = nowMs / 86_400_000L

  fun formatMonthYear(nowMs: Long = System.currentTimeMillis()): String {
    val fmt = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH)
    return fmt.format(Date(nowMs))
  }

  fun dailyStreakRewardCoins(streakDays: Int): Int {
    return when {
      streakDays >= 14 -> 50
      streakDays >= 7 -> 35
      else -> 25
    }
  }

  fun computeEloDelta(
    playerElo: Double,
    opponentElo: Double,
    won: Boolean,
    isDraw: Boolean,
  ): Double {
    val expected = 1.0 / (1.0 + 10.0.pow((opponentElo - playerElo) / 400.0))
    val actual =
      when {
        isDraw -> 0.5
        won -> 1.0
        else -> 0.0
      }
    val raw = 28.0 * (actual - expected)
    return (raw * 10.0).roundToInt() / 10.0
  }

  fun computeRankings(points: Int, coins: Int, byCoins: Boolean): PlayerRankSummary {
    val score = if (byCoins) coins else points
    val worldWeek = (6200 - (score * 9).coerceAtMost(6150)).coerceAtLeast(1)
    val countryWeek = (worldWeek / 11 + 8).coerceAtLeast(1)
    val worldYear = (worldWeek * 7 + 420).coerceAtLeast(1)
    val countryYear = (countryWeek * 12 + 35).coerceAtLeast(1)
    return PlayerRankSummary(
      worldWeek = worldWeek,
      countryWeek = countryWeek,
      worldYear = worldYear,
      countryYear = countryYear,
    )
  }
}
