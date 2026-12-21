package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ApkBuilder
import com.example.data.AppThemeSwatch
import com.example.data.BuildHistoryItem
import com.example.ui.AppPage
import com.example.ui.components.SiteToAppLogo
import com.example.ui.theme.SiteToAppThemeTokens

@Composable
fun SecondaryPageScaffold(
  title: String,
  onBack: () -> Unit,
  trailingAction: (@Composable () -> Unit)? = null,
  content: @Composable () -> Unit,
) {
  BackHandler(onBack = onBack)

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.systemBars,
  ) { innerPadding ->
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier
            .widthIn(max = 520.dp)
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
            ) {
              IconButton(onClick = onBack, modifier = Modifier.testTag("secondary_back_button")) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = stringResource(R.string.cd_back),
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            Text(
              text = title,
              style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
              color = MaterialTheme.colorScheme.onBackground,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          trailingAction?.invoke()
        }

        content()
      }
    }
  }
}

@Composable
fun HistoryPage(
  items: List<BuildHistoryItem>,
  onLoadItem: (BuildHistoryItem) -> Unit,
  onDeleteItem: (String) -> Unit,
  onClearAll: () -> Unit,
  onBack: () -> Unit,
) {
  SecondaryPageScaffold(
    title = stringResource(R.string.history_title),
    onBack = onBack,
    trailingAction =
      if (items.isNotEmpty()) {
        {
          TextButton(
            onClick = onClearAll,
            modifier = Modifier.testTag("history_clear_all_button"),
          ) {
            Text(
              text = stringResource(R.string.history_clear_all),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      } else {
        null
      },
  ) {
    if (items.isEmpty()) {
      Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.History,
            contentDescription = null,
            tint = SiteToAppThemeTokens.colors.mutedText,
            modifier = Modifier.size(40.dp),
          )
          Text(
            text = stringResource(R.string.history_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )
          Text(
            text = stringResource(R.string.history_empty_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = SiteToAppThemeTokens.colors.mutedText,
            textAlign = TextAlign.Center,
          )
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(items, key = { it.id }) { item ->
          val swatch = AppThemeSwatch.fromHex(item.swatchHex)
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier =
                  Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(swatch.color),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = ApkBuilder.firstDisplayLetter(item.appName),
                  style = MaterialTheme.typography.titleLarge,
                  color = Color.White,
                )
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = item.appName,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                  Text(
                    text = item.siteUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = SiteToAppThemeTokens.colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
                Text(
                  text = stringResource(R.string.history_version_format, item.versionCode, item.sizeKb),
                  style = MaterialTheme.typography.bodySmall,
                  color = SiteToAppThemeTokens.colors.goldAccent,
                )
              }
              IconButton(onClick = { onDeleteItem(item.id) }) {
                Icon(
                  imageVector = Icons.Outlined.DeleteOutline,
                  contentDescription = stringResource(R.string.cd_delete_item),
                  tint = SiteToAppThemeTokens.colors.mutedText,
                  modifier = Modifier.size(20.dp),
                )
              }
              Button(
                onClick = { onLoadItem(item) },
                shape = RoundedCornerShape(12.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                modifier = Modifier.height(48.dp),
              ) {
                Text(
                  text = stringResource(R.string.history_load_btn),
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                )
              }
            }
          }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
fun AboutPage(onBack: () -> Unit) {
  SecondaryPageScaffold(title = stringResource(R.string.about_title), onBack = onBack) {
    Column(
      modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(22.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          SiteToAppLogo(
            size = 76.dp,
            contentDescription = stringResource(R.string.cd_logo),
          )
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(R.string.app_version_display),
            style = MaterialTheme.typography.bodySmall,
            color = SiteToAppThemeTokens.colors.mutedText,
          )
          Text(
            text = stringResource(R.string.about_summary),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
            textAlign = TextAlign.Center,
          )
        }
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
          InfoKeyValueRow(
            label = stringResource(R.string.about_label_developer),
            value = stringResource(R.string.developer_name),
            isLtr = true,
          )
          HorizontalDivider(color = SiteToAppThemeTokens.colors.cardBorder)
          InfoKeyValueRow(
            label = stringResource(R.string.about_label_version),
            value = "1.0.0",
            isLtr = true,
          )
          HorizontalDivider(color = SiteToAppThemeTokens.colors.cardBorder)
          InfoKeyValueRow(
            label = stringResource(R.string.about_label_email),
            value = stringResource(R.string.support_email),
            isLtr = true,
          )
          HorizontalDivider(color = SiteToAppThemeTokens.colors.cardBorder)
          InfoKeyValueRow(
            label = stringResource(R.string.about_label_package),
            value = stringResource(R.string.about_package_value),
            isLtr = true,
          )
        }
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
fun TextPolicyPage(
  page: AppPage,
  onBack: () -> Unit,
) {
  val titleRes: Int
  val sections: List<Pair<Int, Int>>
  when (page) {
    AppPage.PRIVACY -> {
      titleRes = R.string.privacy_title
      sections =
        listOf(
          R.string.privacy_body_1_title to R.string.privacy_body_1_text,
          R.string.privacy_body_2_title to R.string.privacy_body_2_text,
          R.string.privacy_body_3_title to R.string.privacy_body_3_text,
          R.string.privacy_body_4_title to R.string.privacy_body_4_text,
        )
    }
    AppPage.TERMS -> {
      titleRes = R.string.terms_title
      sections =
        listOf(
          R.string.terms_body_1_title to R.string.terms_body_1_text,
          R.string.terms_body_2_title to R.string.terms_body_2_text,
          R.string.terms_body_3_title to R.string.terms_body_3_text,
        )
    }
    else -> {
      titleRes = R.string.help_title
      sections =
        listOf(
          R.string.help_section_1_title to R.string.help_section_1_body,
          R.string.help_section_2_title to R.string.help_section_2_body,
          R.string.help_section_3_title to R.string.help_section_3_body,
          R.string.help_section_4_title to R.string.help_section_4_body,
        )
    }
  }

  SecondaryPageScaffold(title = stringResource(titleRes), onBack = onBack) {
    Column(
      modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      sections.forEach { (headingRes, bodyRes) ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = stringResource(headingRes),
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = stringResource(bodyRes),
              style = MaterialTheme.typography.bodyMedium,
              color = SiteToAppThemeTokens.colors.mutedText,
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun InfoKeyValueRow(
  label: String,
  value: String,
  isLtr: Boolean = false,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = SiteToAppThemeTokens.colors.mutedText,
    )
    Spacer(modifier = Modifier.width(12.dp))
    CompositionLocalProvider(
      LocalLayoutDirection provides if (isLtr) LayoutDirection.Ltr else LayoutDirection.Rtl
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
