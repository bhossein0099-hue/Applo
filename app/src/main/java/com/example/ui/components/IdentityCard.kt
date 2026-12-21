package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ApkBuilder
import com.example.data.AppThemeSwatch
import com.example.ui.theme.SiteToAppThemeTokens

@Composable
fun IdentityCard(
  appName: String,
  siteUrl: String,
  appNameErrorRes: Int?,
  siteUrlErrorRes: Int?,
  selectedSwatch: AppThemeSwatch,
  customIconBitmap: Bitmap?,
  onAppNameChange: (String) -> Unit,
  onSiteUrlChange: (String) -> Unit,
  onPickIconClick: () -> Unit,
  onClearIconClick: () -> Unit,
  onSwatchSelected: (AppThemeSwatch) -> Unit,
  onUrlDone: () -> Unit,
  modifier: Modifier = Modifier,
  iconCropZoom: Float = 1f,
  onIconPreviewClick: () -> Unit = {},
) {
  val animatedSwatchColor by
    animateColorAsState(
      targetValue = selectedSwatch.color,
      animationSpec = tween(durationMillis = 240),
      label = "swatchColor",
    )
  val scope = rememberCoroutineScope()
  val appNameBringIntoView = remember { BringIntoViewRequester() }
  val siteUrlBringIntoView = remember { BringIntoViewRequester() }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(28.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
    tonalElevation = 0.dp,
    shadowElevation = 1.dp,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Header Row: Right = Title/Subtitle, Left = 64dp rounded icon preview
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = stringResource(R.string.card_identity_title),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = stringResource(R.string.card_identity_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = SiteToAppThemeTokens.colors.mutedText,
          )
        }

        val previewDesc = stringResource(R.string.cd_icon_preview)
        Box(
          modifier =
            Modifier
              .size(64.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(animatedSwatchColor)
              .then(
                if (customIconBitmap != null) {
                  Modifier.clickable(
                    role = Role.Button,
                    onClick = onIconPreviewClick,
                  )
                } else {
                  Modifier
                }
              )
              .semantics { contentDescription = previewDesc }
              .testTag("icon_preview_box"),
          contentAlignment = Alignment.Center,
        ) {
          AnimatedContent(
            targetState = Pair(customIconBitmap, appName.trim().isNotEmpty()),
            transitionSpec = {
              (fadeIn(tween(160)) + scaleIn(tween(160), initialScale = 0.92f))
                .togetherWith(fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.92f))
            },
            label = "iconPreview",
          ) { (bitmap, hasName) ->
            when {
              bitmap != null -> {
                Image(
                  bitmap = bitmap.asImageBitmap(),
                  contentDescription = previewDesc,
                  contentScale = ContentScale.Crop,
                  modifier =
                    Modifier
                      .fillMaxSize()
                      .graphicsLayer(scaleX = iconCropZoom, scaleY = iconCropZoom),
                )
              }
              hasName -> {
                Text(
                  text = ApkBuilder.firstDisplayLetter(appName),
                  style =
                    MaterialTheme.typography.headlineSmall.copy(
                      fontSize = 28.sp,
                      fontWeight = FontWeight.Bold,
                    ),
                  color = Color.White,
                )
              }
              else -> {
                MiniAppGlyph(modifier = Modifier.size(32.dp), tint = Color.White)
              }
            }
          }
        }
      }

      // Field: App Name
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.label_app_name),
          style = MaterialTheme.typography.labelMedium,
          color = SiteToAppThemeTokens.colors.mutedText,
        )
        OutlinedTextField(
          value = appName,
          onValueChange = onAppNameChange,
          placeholder = {
            Text(
              text = stringResource(R.string.placeholder_app_name),
              style = MaterialTheme.typography.bodyLarge,
              color = SiteToAppThemeTokens.colors.mutedText.copy(alpha = 0.65f),
            )
          },
          singleLine = true,
          isError = appNameErrorRes != null,
          supportingText =
            appNameErrorRes?.let { resId ->
              {
                Text(
                  text = stringResource(resId),
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            },
          shape = RoundedCornerShape(18.dp),
          colors = fieldColors(),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
          modifier =
            Modifier
              .fillMaxWidth()
              .bringIntoViewRequester(appNameBringIntoView)
              .onFocusEvent { focusState ->
                if (focusState.isFocused) {
                  scope.launch {
                    delay(300)
                    appNameBringIntoView.bringIntoView()
                  }
                }
              }
              .testTag("app_name_input"),
        )
      }

      // Field: Website URL (LTR input)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.label_site_url),
          style = MaterialTheme.typography.labelMedium,
          color = SiteToAppThemeTokens.colors.mutedText,
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          OutlinedTextField(
            value = siteUrl,
            onValueChange = onSiteUrlChange,
            placeholder = {
              Text(
                text = stringResource(R.string.placeholder_site_url),
                style = MaterialTheme.typography.bodyLarge,
                color = SiteToAppThemeTokens.colors.mutedText.copy(alpha = 0.65f),
              )
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Start),
            singleLine = true,
            isError = siteUrlErrorRes != null,
            supportingText =
              when {
                siteUrlErrorRes != null -> {
                  {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                      Text(
                        text = stringResource(siteUrlErrorRes),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth(),
                      )
                    }
                  }
                }
                siteUrl.trim().startsWith("http://", ignoreCase = true) -> {
                  {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                      Text(
                        text = stringResource(R.string.warning_http_only),
                        style = MaterialTheme.typography.bodySmall,
                        color = SiteToAppThemeTokens.colors.goldAccent,
                        modifier = Modifier.fillMaxWidth(),
                      )
                    }
                  }
                }
                else -> null
              },
            shape = RoundedCornerShape(18.dp),
            colors = fieldColors(),
            keyboardOptions =
              KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Done,
              ),
            keyboardActions = KeyboardActions(onDone = { onUrlDone() }),
            modifier =
              Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(siteUrlBringIntoView)
                .onFocusEvent { focusState ->
                  if (focusState.isFocused) {
                    scope.launch {
                      delay(300)
                      siteUrlBringIntoView.bringIntoView()
                    }
                  }
                }
                .testTag("site_url_input"),
          )
        }
      }

      // Clean full-width outlined button: Pick Icon (no icon clutter, matches reference)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onPickIconClick,
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
          colors =
            ButtonDefaults.outlinedButtonColors(
              containerColor = MaterialTheme.colorScheme.surface,
              contentColor = MaterialTheme.colorScheme.onSurface,
            ),
          modifier = Modifier.weight(1f).height(52.dp).testTag("pick_icon_button"),
        ) {
          Text(
            text = stringResource(R.string.btn_choose_icon),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        if (customIconBitmap != null) {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = SiteToAppThemeTokens.colors.subtleSurface,
            border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
          ) {
            IconButton(
              onClick = onClearIconClick,
              modifier = Modifier.testTag("clear_icon_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.cd_clear_icon),
                tint = SiteToAppThemeTokens.colors.mutedText,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      // Color Swatches — 4 full-width equal rounded rectangles matching reference video
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = stringResource(R.string.label_output_color),
          style = MaterialTheme.typography.labelMedium,
          color = SiteToAppThemeTokens.colors.mutedText,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          AppThemeSwatch.entries.forEach { swatch ->
            FullWidthColorSwatch(
              swatch = swatch,
              isSelected = swatch == selectedSwatch,
              onClick = { onSwatchSelected(swatch) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FullWidthColorSwatch(
  swatch: AppThemeSwatch,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val desc =
    if (isSelected) {
      "${stringResource(swatch.labelRes)}، ${stringResource(R.string.cd_selected)}"
    } else {
      stringResource(swatch.labelRes)
    }

  Box(
    modifier =
      modifier
        .height(52.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(swatch.color)
        .then(
          if (isSelected) {
            Modifier.border(
              width = 1.5.dp,
              color = Color.White.copy(alpha = 0.25f),
              shape = RoundedCornerShape(16.dp),
            )
          } else {
            Modifier
          }
        )
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = true, color = Color.White),
          role = Role.RadioButton,
          onClick = onClick,
        )
        .semantics {
          contentDescription = desc
          selected = isSelected
        }
        .testTag("swatch_${swatch.name.lowercase()}"),
    contentAlignment = Alignment.Center,
  ) {
    if (isSelected) {
      Icon(
        imageVector = Icons.Rounded.Check,
        contentDescription = stringResource(R.string.cd_check),
        tint = Color.White,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

@Composable
private fun fieldColors() =
  OutlinedTextFieldDefaults.colors(
    focusedBorderColor = SiteToAppThemeTokens.colors.goldAccent,
    unfocusedBorderColor = SiteToAppThemeTokens.colors.cardBorder,
    focusedContainerColor = SiteToAppThemeTokens.colors.subtleSurface,
    unfocusedContainerColor = SiteToAppThemeTokens.colors.subtleSurface,
    cursorColor = SiteToAppThemeTokens.colors.goldAccent,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    errorBorderColor = MaterialTheme.colorScheme.error,
    errorSupportingTextColor = MaterialTheme.colorScheme.error,
  )
