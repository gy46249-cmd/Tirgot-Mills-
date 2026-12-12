package com.example.ui.screens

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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.ALL_COUNTRIES
import com.example.data.AVATAR_PRESETS
import com.example.data.MillsSettings
import com.example.data.countryNameForFlag
import com.example.ui.theme.AccentAmberGold
import com.example.ui.theme.AccentGreenCoin
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.SaffronBgBottom
import com.example.ui.theme.SaffronBgTop
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.WarmLinen
import java.util.Locale

private val SettingsCardBg = Color(0xFF1F1F1F)
private val SettingsDividerColor = Color(0xFF343434)
private val SettingsPillBg = Color(0xFF666666)
private val SettingsSwitchGreen = Color(0xFF34C759)
private val SettingsMutedLabel = Color(0xFFCCCCCC)
private val SettingsDangerRed = Color(0xFFD6453A)

@Composable
fun SettingsTab(
  isSignedIn: Boolean,
  userEmail: String?,
  displayName: String,
  flag: String,
  settings: MillsSettings,
  onUpdateNickname: (String) -> Unit,
  onSelectFlag: (String) -> Unit,
  onSelectAvatar: (Int) -> Unit,
  onSelectThemeMode: (AppThemeMode) -> Unit,
  onOpenShop: () -> Unit,
  onToggleAllowFlying: (Boolean) -> Unit,
  onToggleHaptics: () -> Unit,
  onToggleSoundEffects: (Boolean) -> Unit = {},
  onOpenRules: () -> Unit,
  onRequireSignIn: () -> Unit,
  onSignOut: () -> Unit,
) {
  var showAvatarDialog by remember { mutableStateOf(false) }
  var showRenameDialog by remember { mutableStateOf(false) }
  var showCountryPicker by remember { mutableStateOf(false) }
  var showThemeDialog by remember { mutableStateOf(false) }

  val resolvedCountryName = remember(flag) { countryNameForFlag(flag) }

  Column(
    modifier =
      Modifier.widthIn(max = 520.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState()),
  ) {
    Text(
      text = "Settings",
      fontFamily = PlusJakartaFontFamily,
      fontSize = 32.sp,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onBackground,
      modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp),
    )

    Surface(
      shape = RoundedCornerShape(28.dp),
      color = SettingsCardBg,
      shadowElevation = 8.dp,
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 4.dp)
          .defaultMinSize(minHeight = 700.dp),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        // ---- Profile Section ----
        Text(
          text = "Profile",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Medium,
          color = SettingsMutedLabel,
          modifier = Modifier.padding(bottom = 4.dp),
        )

        // Photo Row
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .defaultMinSize(minHeight = 84.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { showAvatarDialog = true }
              .padding(vertical = 6.dp)
              .testTag("settings_photo_row"),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Photo",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
          )
          PlayerAvatarGraphic(
            avatarIndex = settings.avatarIndex,
            displayName = displayName,
            size = 76.dp,
            borderWidth = 3.dp,
          )
        }

        HorizontalDivider(color = SettingsDividerColor)

        // Name Row
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .defaultMinSize(minHeight = 56.dp)
              .padding(vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Name",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
          )
          Surface(
            onClick = { showRenameDialog = true },
            shape = RoundedCornerShape(50),
            color = SettingsPillBg,
            modifier =
              Modifier.width(204.dp)
                .defaultMinSize(minHeight = 40.dp)
                .testTag("settings_name_pill"),
          ) {
            Box(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
              )
            }
          }
        }

        HorizontalDivider(color = SettingsDividerColor)

        // Country Row (All World Countries)
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .defaultMinSize(minHeight = 56.dp)
              .padding(vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Country",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
          )
          Surface(
            onClick = { showCountryPicker = true },
            shape = RoundedCornerShape(50),
            color = SettingsPillBg,
            modifier =
              Modifier.width(204.dp)
                .defaultMinSize(minHeight = 40.dp)
                .testTag("settings_country_pill"),
          ) {
            Box(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
              Text(
                text = flag,
                fontSize = 18.sp,
                modifier = Modifier.align(Alignment.CenterStart),
              )
              Text(
                text = resolvedCountryName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 26.dp),
              )
            }
          }
        }

        HorizontalDivider(color = SettingsDividerColor)

        // Email Row
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .defaultMinSize(minHeight = 52.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable(enabled = !isSignedIn) { onRequireSignIn() }
              .padding(vertical = 6.dp)
              .testTag("settings_email_row"),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Email",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
          )
          if (isSignedIn) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.widthIn(max = 220.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Registered",
                tint = SettingsSwitchGreen,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = userEmail?.takeIf { it.isNotBlank() } ?: "Google Connected",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFE0E0E0),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          } else {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = SettingsDangerRed,
                modifier = Modifier.size(19.dp),
              )
              Text(
                text = "Not registered",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = SettingsDangerRed,
              )
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Register email",
                tint = Color(0xFFB5B5B5),
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }

        HorizontalDivider(color = SettingsDividerColor)

        Spacer(Modifier.height(10.dp))

        // ---- Buy Pro, Coins & more ----
        Text(
          text = "Buy Pro, Coins & more",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Medium,
          color = SettingsMutedLabel,
          modifier = Modifier.padding(bottom = 8.dp),
        )

        Button(
          onClick = onOpenShop,
          shape = RoundedCornerShape(50),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = Color.White,
              contentColor = Color(0xFF111111),
            ),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_shop_button"),
        ) {
          Text(
            text = if (settings.proUnlocked) "Shop • Pro Active" else "Shop",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Spacer(Modifier.width(8.dp))
          Icon(
            imageVector = Icons.Filled.ShoppingCart,
            contentDescription = null,
            modifier = Modifier.size(19.dp),
          )
        }

        Spacer(Modifier.height(14.dp))

        // ---- Appearance Section ----
        Text(
          text = "Appearance",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Medium,
          color = SettingsMutedLabel,
          modifier = Modifier.padding(bottom = 4.dp),
        )

        SettingsChevronRow(
          label = "Color mode",
          value = settings.themeMode.label,
          onClick = { showThemeDialog = true },
          testTag = "settings_color_mode_row",
        )

        HorizontalDivider(color = SettingsDividerColor)

        SettingsChevronRow(
          label = "Board theme",
          value = settings.boardSkin.title,
          onClick = onOpenShop,
          testTag = "settings_board_theme_row",
        )

        HorizontalDivider(color = SettingsDividerColor)

        Spacer(Modifier.height(10.dp))

        // ---- Game Section ----
        Text(
          text = "Game",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Medium,
          color = SettingsMutedLabel,
          modifier = Modifier.padding(bottom = 4.dp),
        )

        SettingsToggleRow(
          label = "Sound effects",
          checked = settings.soundEffectsEnabled,
          onCheckedChange = onToggleSoundEffects,
          testTag = "settings_sound_switch",
        )

        HorizontalDivider(color = SettingsDividerColor)

        SettingsToggleRow(
          label = "Haptic feedback",
          checked = settings.hapticsEnabled,
          onCheckedChange = { onToggleHaptics() },
          testTag = "settings_haptics_switch",
        )

        HorizontalDivider(color = SettingsDividerColor)

        SettingsToggleRow(
          label = "Flying rule (3 pieces)",
          checked = settings.allowFlying,
          onCheckedChange = onToggleAllowFlying,
          testTag = "settings_flying_switch",
        )

        HorizontalDivider(color = SettingsDividerColor)

        SettingsChevronRow(
          label = "How to play Mills",
          value = "View",
          onClick = onOpenRules,
          testTag = "settings_rules_row",
        )

        if (isSignedIn) {
          HorizontalDivider(color = SettingsDividerColor)
          Spacer(Modifier.height(14.dp))
          OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color(0xFF555555)),
            colors =
              ButtonDefaults.outlinedButtonColors(
                contentColor = Color.White,
              ),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sign out of Google")
          }
        }
      }
    }
  }

  if (showCountryPicker) {
    CountryPickerDialog(
      selectedFlag = flag,
      onDismiss = { showCountryPicker = false },
      onSelectCountry = { option ->
        onSelectFlag(option.flag)
        showCountryPicker = false
      },
    )
  }

  if (showRenameDialog) {
    RenamePlayerDialog(
      initialName = displayName,
      onDismiss = { showRenameDialog = false },
      onSave = { newName ->
        onUpdateNickname(newName)
        showRenameDialog = false
      },
    )
  }

  if (showAvatarDialog) {
    AvatarPickerDialog(
      displayName = displayName,
      selectedAvatarIndex = settings.avatarIndex,
      onDismiss = { showAvatarDialog = false },
      onSelectAvatar = { index ->
        onSelectAvatar(index)
        showAvatarDialog = false
      },
    )
  }

  if (showThemeDialog) {
    ThemeModePickerDialog(
      selectedMode = settings.themeMode,
      onDismiss = { showThemeDialog = false },
      onSelectMode = { mode ->
        onSelectThemeMode(mode)
        showThemeDialog = false
      },
    )
  }
}

@Composable
private fun SettingsChevronRow(
  label: String,
  value: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .defaultMinSize(minHeight = 52.dp)
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .padding(vertical = 6.dp)
        .testTag(testTag),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      color = Color.White,
    )
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.bodyLarge,
        color = Color(0xFFE0E0E0),
      )
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = Color(0xFFB5B5B5),
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
private fun SettingsToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .defaultMinSize(minHeight = 54.dp)
        .padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      color = Color.White,
      modifier = Modifier.weight(1f).padding(end = 12.dp),
    )
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = SettingsSwitchGreen,
          checkedBorderColor = SettingsSwitchGreen,
          uncheckedThumbColor = Color.White,
          uncheckedTrackColor = Color(0xFF555555),
          uncheckedBorderColor = Color(0xFF6E6E6E),
        ),
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
fun CountryPickerDialog(
  selectedFlag: String,
  onDismiss: () -> Unit,
  onSelectCountry: (com.example.data.CountryOption) -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }

  val filteredCountries =
    remember(searchQuery) {
      val clean = searchQuery.trim().lowercase(Locale.ENGLISH)
      if (clean.isEmpty()) ALL_COUNTRIES
      else {
        ALL_COUNTRIES.filter {
          it.name.lowercase(Locale.ENGLISH).contains(clean) ||
            it.code.lowercase(Locale.ENGLISH).contains(clean)
        }
      }
    }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF262626),
      modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "Select Country",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
            Text(
              text = "${ALL_COUNTRIES.size} countries available",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFFBDBDBD),
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
          }
        }

        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Search country (e.g. India, Japan...)") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(Icons.Filled.Close, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("country_search_input"),
        )

        if (filteredCountries.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxWidth().height(180.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "No country matched \"$searchQuery\"",
              style = MaterialTheme.typography.bodyMedium,
              color = Color(0xFFB5B5B5),
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().height(340.dp).testTag("country_picker_list"),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            items(filteredCountries, key = { it.code.ifBlank { it.name } }) { option ->
              val isSelected = option.flag == selectedFlag
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) AccentAmberGold.copy(alpha = 0.2f) else Color.Transparent,
                border = if (isSelected) BorderStroke(1.dp, AccentAmberGold) else null,
                modifier =
                  Modifier.fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectCountry(option) }
                    .testTag("country_item_${option.code}"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Text(text = option.flag, fontSize = 22.sp)
                  Text(
                    text = option.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Filled.Check,
                      contentDescription = "Selected",
                      tint = AccentAmberGold,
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
  }
}

@Composable
private fun RenamePlayerDialog(
  initialName: String,
  onDismiss: () -> Unit,
  onSave: (String) -> Unit,
) {
  var nameText by remember { mutableStateOf(initialName) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Player Name") },
    text = {
      OutlinedTextField(
        value = nameText,
        onValueChange = { if (it.length <= 24) nameText = it },
        label = { Text("Enter name (e.g. govind)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("rename_player_input"),
      )
    },
    confirmButton = {
      Button(
        onClick = { onSave(nameText) },
        enabled = nameText.trim().isNotEmpty(),
        modifier = Modifier.testTag("rename_player_save"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AvatarPickerDialog(
  displayName: String,
  selectedAvatarIndex: Int,
  onDismiss: () -> Unit,
  onSelectAvatar: (Int) -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Choose Profile Photo") },
    text = {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        AVATAR_PRESETS.forEach { preset ->
          val selected = preset.index == selectedAvatarIndex
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier =
              Modifier.clip(RoundedCornerShape(12.dp))
                .clickable { onSelectAvatar(preset.index) }
                .padding(4.dp),
          ) {
            Box(
              modifier =
                Modifier.border(
                  width = if (selected) 2.5.dp else 0.dp,
                  color = if (selected) AccentAmberGold else Color.Transparent,
                  shape = CircleShape,
                )
                .padding(2.dp),
            ) {
              PlayerAvatarGraphic(
                avatarIndex = preset.index,
                displayName = displayName,
                size = 56.dp,
                borderWidth = 2.5.dp,
              )
            }
            Text(
              text = preset.label.substringBefore(" "),
              style = MaterialTheme.typography.labelSmall,
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
private fun ThemeModePickerDialog(
  selectedMode: AppThemeMode,
  onDismiss: () -> Unit,
  onSelectMode: (AppThemeMode) -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF262626),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Color mode",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )

        AppThemeMode.entries.forEach { mode ->
          val isSelected = mode == selectedMode
          val swatchBrush =
            when (mode) {
              AppThemeMode.SAFFRON -> Brush.verticalGradient(listOf(SaffronBgTop, SaffronBgBottom))
              AppThemeMode.DARK -> Brush.verticalGradient(listOf(SlateBackground, Color(0xFF343434)))
              AppThemeMode.LIGHT -> Brush.verticalGradient(listOf(WarmLinen, Color(0xFFE0D1BF)))
            }
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isSelected) AccentAmberGold.copy(alpha = 0.18f) else Color(0xFF333333),
            border = if (isSelected) BorderStroke(1.5.dp, AccentAmberGold) else null,
            modifier =
              Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onSelectMode(mode) }
                .testTag("theme_option_${mode.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(28.dp)
                    .clip(CircleShape)
                    .background(swatchBrush)
                    .border(1.5.dp, Color.White, CircleShape)
              )
              Text(
                text = mode.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = Color.White,
                modifier = Modifier.weight(1f),
              )
              if (isSelected) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = "Selected",
                  tint = AccentGreenCoin,
                )
              }
            }
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) {
            Text("Cancel", color = Color(0xFFE0E0E0))
          }
        }
      }
    }
  }
}
