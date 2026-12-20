package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ScreenOrientation
import com.example.ui.theme.SiteToAppThemeTokens

@Composable
fun AdvancedSettingsSection(
  expanded: Boolean,
  fullscreen: Boolean,
  pullToRefresh: Boolean,
  allowExternalLinks: Boolean,
  orientation: ScreenOrientation,
  onToggleExpanded: () -> Unit,
  onFullscreenChanged: (Boolean) -> Unit,
  onPullToRefreshChanged: (Boolean) -> Unit,
  onAllowExternalLinksChanged: (Boolean) -> Unit,
  onOrientationSelected: (ScreenOrientation) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    OutlinedButton(
      onClick = onToggleExpanded,
      shape = RoundedCornerShape(20.dp),
      border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
      colors =
        androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
          containerColor = MaterialTheme.colorScheme.surface,
          contentColor = MaterialTheme.colorScheme.onSurface,
        ),
      modifier = Modifier.fillMaxWidth().height(54.dp).testTag("more_settings_button"),
    ) {
      Text(
        text =
          stringResource(
            if (expanded) R.string.btn_more_settings_open else R.string.btn_more_settings_closed
          ),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSurface,
      )
    }

    AnimatedVisibility(
      visible = expanded,
      enter = fadeIn(spring()) + expandVertically(spring()),
      exit = fadeOut(spring()) + shrinkVertically(spring()),
    ) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
          SettingSwitchRow(
            title = stringResource(R.string.setting_fullscreen),
            subtitle = stringResource(R.string.setting_fullscreen_desc),
            checked = fullscreen,
            onCheckedChange = onFullscreenChanged,
            testTag = "switch_fullscreen",
          )
          HorizontalDivider(color = SiteToAppThemeTokens.colors.cardBorder)

          SettingSwitchRow(
            title = stringResource(R.string.setting_pull_to_refresh),
            subtitle = stringResource(R.string.setting_pull_to_refresh_desc),
            checked = pullToRefresh,
            onCheckedChange = onPullToRefreshChanged,
            testTag = "switch_pull_to_refresh",
          )
          HorizontalDivider(color = SiteToAppThemeTokens.colors.cardBorder)

          SettingSwitchRow(
            title = stringResource(R.string.setting_external_links),
            subtitle = stringResource(R.string.setting_external_links_desc),
            checked = allowExternalLinks,
            onCheckedChange = onAllowExternalLinksChanged,
            testTag = "switch_external_links",
          )
          HorizontalDivider(color = SiteToAppThemeTokens.colors.cardBorder)

          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = stringResource(R.string.setting_orientation),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ScreenOrientation.entries.forEach { option ->
              val selected = option == orientation
              Surface(
                modifier =
                  Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(
                      interactionSource = remember { MutableInteractionSource() },
                      indication = ripple(bounded = true),
                      role = Role.RadioButton,
                      onClick = { onOrientationSelected(option) },
                    )
                    .testTag("orientation_${option.name.lowercase()}"),
                shape = RoundedCornerShape(14.dp),
                color =
                  if (selected) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    SiteToAppThemeTokens.colors.subtleSurface
                  },
                border =
                  BorderStroke(
                    width = 1.dp,
                    color =
                      if (selected) {
                        MaterialTheme.colorScheme.primary
                      } else {
                        SiteToAppThemeTokens.colors.cardBorder
                      },
                  ),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Text(
                    text = stringResource(option.labelRes),
                    style =
                      MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      ),
                    color =
                      if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                      } else {
                        MaterialTheme.colorScheme.onSurface
                      },
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
        }
      }
    }
  }
}

@Composable
private fun SettingSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = SiteToAppThemeTokens.colors.mutedText,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = SiteToAppThemeTokens.colors.goldAccent,
          uncheckedThumbColor = SiteToAppThemeTokens.colors.mutedText,
          uncheckedTrackColor = SiteToAppThemeTokens.colors.subtleSurface,
          uncheckedBorderColor = SiteToAppThemeTokens.colors.cardBorder,
        ),
    )
  }
}
