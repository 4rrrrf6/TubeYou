package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tubeYouDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "tubeyou_mod_prefs")

class LocalPreferencesStore(private val context: Context) {

  private object Keys {
    val DESIGN_STYLE = stringPreferencesKey("design_style")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val DYNAMIC_COLORS = booleanPreferencesKey("dynamic_colors")
    val CUSTOM_ACCENT = stringPreferencesKey("custom_accent")
    val GLASS_ALPHA = doublePreferencesKey("glass_alpha")
    val GLASS_BLUR = doublePreferencesKey("glass_blur")
    val CARD_RADIUS = intPreferencesKey("card_radius")
    val ANIMATIONS = booleanPreferencesKey("animations")
    val VISUAL_DENSITY = stringPreferencesKey("visual_density")
    val NAV_MODE = stringPreferencesKey("nav_mode")
    val AUTO_ADAPT = booleanPreferencesKey("auto_adapt")
    val FORCE_DEVICE = stringPreferencesKey("force_device")
    val FOLDABLE = booleanPreferencesKey("foldable")
    val TABLET_COLS = intPreferencesKey("tablet_cols")
    val HOME_COLS = intPreferencesKey("home_cols")
    val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
    val GUEST_MODE = booleanPreferencesKey("guest_mode")
    val YOUTUBE_OAUTH_LINKED = booleanPreferencesKey("youtube_oauth_linked")
  }

  val cachedSettings: Flow<UserSettings> =
      context.tubeYouDataStore.data.map { prefs ->
        UserSettings(
            designStyle = prefs[Keys.DESIGN_STYLE] ?: UserSettings().designStyle,
            themeMode = prefs[Keys.THEME_MODE] ?: UserSettings().themeMode,
            dynamicColors = prefs[Keys.DYNAMIC_COLORS] ?: UserSettings().dynamicColors,
            customAccentHex = prefs[Keys.CUSTOM_ACCENT] ?: UserSettings().customAccentHex,
            glassTransparency = prefs[Keys.GLASS_ALPHA] ?: UserSettings().glassTransparency,
            glassBlurDp = prefs[Keys.GLASS_BLUR] ?: UserSettings().glassBlurDp,
            cardCornerRadiusDp = prefs[Keys.CARD_RADIUS] ?: UserSettings().cardCornerRadiusDp,
            animationsEnabled = prefs[Keys.ANIMATIONS] ?: UserSettings().animationsEnabled,
            visualDensity = prefs[Keys.VISUAL_DENSITY] ?: UserSettings().visualDensity,
            navMode = prefs[Keys.NAV_MODE] ?: UserSettings().navMode,
            autoAdaptDevice = prefs[Keys.AUTO_ADAPT] ?: UserSettings().autoAdaptDevice,
            forceDeviceLayout = prefs[Keys.FORCE_DEVICE] ?: UserSettings().forceDeviceLayout,
            foldableSupport = prefs[Keys.FOLDABLE] ?: UserSettings().foldableSupport,
            tabletColumns = prefs[Keys.TABLET_COLS] ?: UserSettings().tabletColumns,
            homeColumns = prefs[Keys.HOME_COLS] ?: UserSettings().homeColumns,
        )
      }

  val activeProfileId: Flow<String> =
      context.tubeYouDataStore.data.map { prefs -> prefs[Keys.ACTIVE_PROFILE_ID] ?: "default" }

  val guestMode: Flow<Boolean> =
      context.tubeYouDataStore.data.map { prefs -> prefs[Keys.GUEST_MODE] ?: false }

  val youtubeOAuthLinked: Flow<Boolean> =
      context.tubeYouDataStore.data.map { prefs -> prefs[Keys.YOUTUBE_OAUTH_LINKED] ?: false }

  suspend fun saveSettingsSnapshot(settings: UserSettings) {
    context.tubeYouDataStore.edit { prefs ->
      prefs[Keys.DESIGN_STYLE] = settings.designStyle
      prefs[Keys.THEME_MODE] = settings.themeMode
      prefs[Keys.DYNAMIC_COLORS] = settings.dynamicColors
      prefs[Keys.CUSTOM_ACCENT] = settings.customAccentHex
      prefs[Keys.GLASS_ALPHA] = settings.glassTransparency
      prefs[Keys.GLASS_BLUR] = settings.glassBlurDp
      prefs[Keys.CARD_RADIUS] = settings.cardCornerRadiusDp
      prefs[Keys.ANIMATIONS] = settings.animationsEnabled
      prefs[Keys.VISUAL_DENSITY] = settings.visualDensity
      prefs[Keys.NAV_MODE] = settings.navMode
      prefs[Keys.AUTO_ADAPT] = settings.autoAdaptDevice
      prefs[Keys.FORCE_DEVICE] = settings.forceDeviceLayout
      prefs[Keys.FOLDABLE] = settings.foldableSupport
      prefs[Keys.TABLET_COLS] = settings.tabletColumns
      prefs[Keys.HOME_COLS] = settings.homeColumns
    }
  }

  suspend fun setActiveProfileId(profileId: String) {
    context.tubeYouDataStore.edit { prefs -> prefs[Keys.ACTIVE_PROFILE_ID] = profileId }
  }

  suspend fun setGuestMode(enabled: Boolean) {
    context.tubeYouDataStore.edit { prefs -> prefs[Keys.GUEST_MODE] = enabled }
  }

  suspend fun setYouTubeOAuthLinked(linked: Boolean) {
    context.tubeYouDataStore.edit { prefs -> prefs[Keys.YOUTUBE_OAUTH_LINKED] = linked }
  }
}
