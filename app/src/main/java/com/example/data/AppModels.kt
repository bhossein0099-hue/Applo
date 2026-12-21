package com.example.data

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.SwatchCharcoal
import com.example.ui.theme.SwatchForest
import com.example.ui.theme.SwatchGold
import com.example.ui.theme.SwatchSlate

@Immutable
enum class AppThemeSwatch(
  val hex: String,
  val color: Color,
  @param:StringRes val labelRes: Int,
) {
  CHARCOAL(hex = "#25272B", color = SwatchCharcoal, labelRes = R.string.cd_swatch_obsidian),
  SLATE(hex = "#3F4A6B", color = SwatchSlate, labelRes = R.string.cd_swatch_slate),
  FOREST(hex = "#1F3A2F", color = SwatchForest, labelRes = R.string.cd_swatch_forest),
  GOLD(hex = "#B89A64", color = SwatchGold, labelRes = R.string.cd_swatch_gold);

  companion object {
    fun fromHex(hex: String): AppThemeSwatch =
      entries.firstOrNull { it.hex.equals(hex, ignoreCase = true) } ?: CHARCOAL
  }
}

enum class ScreenOrientation(
  val manifestValue: String,
  @param:StringRes val labelRes: Int,
) {
  AUTO(manifestValue = "unspecified", labelRes = R.string.orientation_auto),
  PORTRAIT(manifestValue = "portrait", labelRes = R.string.orientation_portrait),
  LANDSCAPE(manifestValue = "landscape", labelRes = R.string.orientation_landscape);

  companion object {
    fun fromName(name: String): ScreenOrientation =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: PORTRAIT
  }
}

@Immutable
data class ProjectIdentity(
  val packageName: String,
  val versionCode: Int,
)

@Immutable
data class BuildConfigInput(
  val appName: String,
  val siteUrl: String,
  val swatch: AppThemeSwatch,
  val fullscreen: Boolean,
  val pullToRefresh: Boolean,
  val allowExternalLinks: Boolean,
  val orientation: ScreenOrientation,
  val identity: ProjectIdentity,
)

@Immutable
data class BuildArtifact(
  val fileName: String,
  val absolutePath: String,
  val sizeBytes: Long,
  val packageName: String,
  val versionCode: Int,
) {
  val sizeKb: Long
    get() = (sizeBytes / 1024L).coerceAtLeast(1L)
}

@Immutable
data class BuildHistoryItem(
  val id: String,
  val appName: String,
  val siteUrl: String,
  val swatchHex: String,
  val packageName: String,
  val versionCode: Int,
  val fileName: String,
  val sizeKb: Long,
  val timestampMillis: Long,
  val fullscreen: Boolean,
  val pullToRefresh: Boolean,
  val allowExternalLinks: Boolean,
  val orientationName: String,
)
