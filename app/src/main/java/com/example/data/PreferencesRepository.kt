package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.security.MessageDigest
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.siteToAppDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "site_to_app_prefs")

class PreferencesRepository(private val context: Context) {
  private val darkModeKey = booleanPreferencesKey("dark_mode_enabled")
  private val ownershipConfirmedKey = booleanPreferencesKey("ownership_confirmed")
  private val historyJsonKey = stringPreferencesKey("build_history_json")

  val isDarkMode: Flow<Boolean> =
    context.siteToAppDataStore.data.map { prefs -> prefs[darkModeKey] ?: false }

  val hasConfirmedOwnership: Flow<Boolean> =
    context.siteToAppDataStore.data.map { prefs -> prefs[ownershipConfirmedKey] ?: false }

  val buildHistory: Flow<List<BuildHistoryItem>> =
    context.siteToAppDataStore.data.map { prefs ->
      parseHistory(prefs[historyJsonKey] ?: "[]")
    }

  suspend fun setDarkMode(enabled: Boolean) {
    context.siteToAppDataStore.edit { prefs -> prefs[darkModeKey] = enabled }
  }

  suspend fun setOwnershipConfirmed(confirmed: Boolean) {
    context.siteToAppDataStore.edit { prefs -> prefs[ownershipConfirmedKey] = confirmed }
  }

  suspend fun addHistoryItem(item: BuildHistoryItem) {
    context.siteToAppDataStore.edit { prefs ->
      val current = parseHistory(prefs[historyJsonKey] ?: "[]").toMutableList()
      current.removeAll { it.packageName == item.packageName }
      current.add(0, item)
      val capped = current.take(MAX_HISTORY_ITEMS)
      prefs[historyJsonKey] = serializeHistory(capped)
    }
  }

  suspend fun deleteHistoryItem(id: String) {
    context.siteToAppDataStore.edit { prefs ->
      val updated = parseHistory(prefs[historyJsonKey] ?: "[]").filterNot { it.id == id }
      prefs[historyJsonKey] = serializeHistory(updated)
    }
  }

  suspend fun clearHistory() {
    context.siteToAppDataStore.edit { prefs -> prefs[historyJsonKey] = "[]" }
  }

  /**
   * Returns a stable applicationId and incremented versionCode for a given website host
   * so rebuilt apps can seamlessly update previously installed APKs on Android devices.
   */
  suspend fun allocateProjectIdentity(host: String): ProjectIdentity {
    val sanitizedKey = host.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "_")
    val pkgKey = stringPreferencesKey("pkg_$sanitizedKey")
    val verKey = intPreferencesKey("ver_$sanitizedKey")

    val existing = context.siteToAppDataStore.data.first()
    val pkgName = existing[pkgKey] ?: buildDeterministicPackageName(host)
    val nextVersion = (existing[verKey] ?: 0) + 1

    context.siteToAppDataStore.edit { prefs ->
      prefs[pkgKey] = pkgName
      prefs[verKey] = nextVersion
    }

    return ProjectIdentity(packageName = pkgName, versionCode = nextVersion)
  }

  private fun buildDeterministicPackageName(host: String): String {
    val slug =
      host
        .lowercase(Locale.ROOT)
        .removePrefix("www.")
        .replace(Regex("[^a-z0-9]"), "")
        .take(14)
        .ifEmpty { "webapp" }
    val safeSlug = if (slug.first().isDigit()) "app$slug" else slug
    val digest = MessageDigest.getInstance("SHA-256").digest(host.toByteArray(Charsets.UTF_8))
    val suffix =
      digest
        .take(3)
        .joinToString(separator = "") { byte ->
          val v = (byte.toInt() and 0xFF) % 26
          ('a' + v).toString()
        }
    return "com.sitetoapp.$safeSlug$suffix"
  }

  private fun parseHistory(json: String): List<BuildHistoryItem> =
    try {
      val array = JSONArray(json)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          add(
            BuildHistoryItem(
              id = obj.optString("id"),
              appName = obj.optString("appName"),
              siteUrl = obj.optString("siteUrl"),
              swatchHex = obj.optString("swatchHex", AppThemeSwatch.CHARCOAL.hex),
              packageName = obj.optString("packageName"),
              versionCode = obj.optInt("versionCode", 1),
              fileName = obj.optString("fileName"),
              sizeKb = obj.optLong("sizeKb", 1L),
              timestampMillis = obj.optLong("timestampMillis", 0L),
              fullscreen = obj.optBoolean("fullscreen", false),
              pullToRefresh = obj.optBoolean("pullToRefresh", true),
              allowExternalLinks = obj.optBoolean("allowExternalLinks", false),
              orientationName = obj.optString("orientationName", ScreenOrientation.PORTRAIT.name),
            )
          )
        }
      }
    } catch (_: Exception) {
      emptyList()
    }

  private fun serializeHistory(items: List<BuildHistoryItem>): String {
    val array = JSONArray()
    items.forEach { item ->
      array.put(
        JSONObject()
          .put("id", item.id)
          .put("appName", item.appName)
          .put("siteUrl", item.siteUrl)
          .put("swatchHex", item.swatchHex)
          .put("packageName", item.packageName)
          .put("versionCode", item.versionCode)
          .put("fileName", item.fileName)
          .put("sizeKb", item.sizeKb)
          .put("timestampMillis", item.timestampMillis)
          .put("fullscreen", item.fullscreen)
          .put("pullToRefresh", item.pullToRefresh)
          .put("allowExternalLinks", item.allowExternalLinks)
          .put("orientationName", item.orientationName)
      )
    }
    return array.toString()
  }

  companion object {
    private const val MAX_HISTORY_ITEMS = 30
  }
}
