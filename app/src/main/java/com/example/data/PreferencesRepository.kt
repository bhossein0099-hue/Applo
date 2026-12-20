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

private val Context.siteToAppDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "site_to_app_prefs")

class PreferencesRepository(private val context: Context) {
  private val darkModeKey = booleanPreferencesKey("dark_mode_enabled")

  val isDarkMode: Flow<Boolean> =
    context.siteToAppDataStore.data.map { prefs -> prefs[darkModeKey] ?: false }

  suspend fun setDarkMode(enabled: Boolean) {
    context.siteToAppDataStore.edit { prefs -> prefs[darkModeKey] = enabled }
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
    val pkgName =
      existing[pkgKey]
        ?: buildDeterministicPackageName(host)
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
}
