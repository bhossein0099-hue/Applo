package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
import com.example.data.AndroidProjectZipGenerator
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
) {
  val animatedSwatchColor by
    animateColorAsState(
      targetValue = selectedSwatch.color,
      animationSpec = tween(durationMillis = 260),
      label = "swatchColor",
    )

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(28.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
    tonalElevation = 0.dp,
    shadowElevation = 2.dp,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(22.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // Header Row: Right side title/subtitle, Left side 64dp icon preview
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = stringResource(R.string.card_identity_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = stringResource(R.string.card_identity_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = SiteToAppThemeTokens.colors.mutedText,
          )
        }

        // 64dp Icon Preview
        val previewDesc = stringResource(R.string.cd_icon_preview)
        Box(
          modifier =
            Modifier
              .size(64.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(animatedSwatchColor)
              .border(1.dp, Color.Black.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
              .semantics { contentDescription = previewDesc },
          contentAlignment = Alignment.Center,
        ) {
          AnimatedContent(
            targetState = Pair(customIconBitmap, appName.trim().isNotEmpty()),
            transitionSpec = {
              (fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.9f))
                .togetherWith(fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.9f))
            },
            label = "iconPreview",
          ) { (bitmap, hasName) ->
            when {
              bitmap != null -> {
                Image(
                  bitmap = bitmap.asImageBitmap(),
                  contentDescription = previewDesc,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
              hasName -> {
                Text(
                  text = AndroidProjectZipGenerator.firstDisplayLetter(appName),
                  style =
                    MaterialTheme.typography.headlineSmall.copy(
                      fontSize = 28.sp,
                      fontWeight = FontWeight.Bold,
                    ),
                  color = Color.White,
                )
              }
              else -> {
                MiniAppGlyph(modifier = Modifier.size(34.dp), tint = Color.White)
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
          color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedTextField(
          value = appName,
          onValueChange = onAppNameChange,
          placeholder = {
            Text(
              text = stringResource(R.string.placeholder_app_name),
              style = MaterialTheme.typography.bodyLarge,
              color = SiteToAppThemeTokens.colors.mutedText.copy(alpha = 0.72f),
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
          shape = RoundedCornerShape(16.dp),
          colors = fieldColors(),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
          modifier = Modifier.fillMaxWidth().testTag("app_name_input"),
        )
      }

      // Field: Website URL (LTR for natural editing)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.label_site_url),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          OutlinedTextField(
            value = siteUrl,
            onValueChange = onSiteUrlChange,
            placeholder = {
              Text(
                text = stringResource(R.string.placeholder_site_url),
                style = MaterialTheme.typography.bodyLarge,
                color = SiteToAppThemeTokens.colors.mutedText.copy(alpha = 0.72f),
              )
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Start),
            singleLine = true,
            isError = siteUrlErrorRes != null,
            supportingText =
              siteUrlErrorRes?.let { resId ->
                {
                  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                      text = stringResource(resId),
                      style = MaterialTheme.typography.bodySmall,
                      modifier = Modifier.fillMaxWidth(),
                    )
                  }
                }
              },
            shape = RoundedCornerShape(16.dp),
            colors = fieldColors(),
            keyboardOptions =
              KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Done,
              ),
            keyboardActions = KeyboardActions(onDone = { onUrlDone() }),
            modifier = Modifier.fillMaxWidth().testTag("site_url_input"),
          )
        }
      }

      // Outlined button: Pick Icon (+ optional reset)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onPickIconClick,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
          modifier = Modifier.weight(1f).height(50.dp).testTag("pick_icon_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Image,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.btn_choose_icon),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        if (customIconBitmap != null) {
          Surface(
            shape = RoundedCornerShape(16.dp),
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

      // Color Swatches
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = stringResource(R.string.label_output_color),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          AppThemeSwatch.entries.forEach { swatch ->
            ColorSwatchItem(
              swatch = swatch,
              isSelected = swatch == selectedSwatch,
              onClick = { onSwatchSelected(swatch) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ColorSwatchItem(
  swatch: AppThemeSwatch,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  val ringWidth by
    animateDpAsState(
      targetValue = if (isSelected) 2.dp else 0.dp,
      animationSpec = spring(dampingRatio = 0.7f, stiffness = 450f),
      label = "ringWidth",
    )
  val desc =
    if (isSelected) {
      "${stringResource(swatch.labelRes)}، ${stringResource(R.string.cd_selected)}"
    } else {
      stringResource(swatch.labelRes)
    }

  Box(
    modifier =
      Modifier
        .size(48.dp)
        .clip(RoundedCornerShape(16.dp))
        .then(
          if (ringWidth > 0.dp) {
            Modifier.border(
              width = ringWidth,
              color = SiteToAppThemeTokens.colors.swatchRing,
              shape = RoundedCornerShape(16.dp),
            )
          } else {
            Modifier
          }
        )
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = true),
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
    Box(
      modifier =
        Modifier
          .size(38.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(swatch.color),
      contentAlignment = Alignment.Center,
    ) {
      if (isSelected) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = stringResource(R.string.cd_check),
          tint = Color.White,
          modifier = Modifier.size(20.dp),
        )
      }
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
