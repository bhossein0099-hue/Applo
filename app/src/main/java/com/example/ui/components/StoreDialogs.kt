package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.SiteToAppThemeTokens

@Composable
fun OwnershipConsentDialog(
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  var checked by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(26.dp),
    title = {
      Text(
        text = stringResource(R.string.consent_dialog_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
          text = stringResource(R.string.consent_dialog_desc),
          style = MaterialTheme.typography.bodyMedium,
          color = SiteToAppThemeTokens.colors.mutedText,
        )
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = SiteToAppThemeTokens.colors.subtleSurface,
          border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable { checked = !checked },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = checked,
              onCheckedChange = { checked = it },
              modifier = Modifier.testTag("ownership_consent_checkbox"),
              colors =
                CheckboxDefaults.colors(
                  checkedColor = SiteToAppThemeTokens.colors.goldAccent,
                  uncheckedColor = SiteToAppThemeTokens.colors.mutedText,
                ),
            )
            Text(
              text = stringResource(R.string.consent_checkbox_label),
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(start = 4.dp, end = 6.dp),
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        enabled = checked,
        shape = RoundedCornerShape(14.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        modifier = Modifier.testTag("ownership_consent_confirm_button"),
      ) {
        Text(
          text = stringResource(R.string.consent_confirm_btn),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(
          text = stringResource(R.string.consent_cancel_btn),
          color = SiteToAppThemeTokens.colors.mutedText,
        )
      }
    },
  )
}

@Composable
fun IconCropPreviewDialog(
  bitmap: Bitmap,
  zoom: Float,
  onZoomChange: (Float) -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(26.dp),
    title = {
      Text(
        text = stringResource(R.string.crop_dialog_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
              modifier =
                Modifier
                  .size(84.dp)
                  .clip(RoundedCornerShape(22.dp))
                  .background(SiteToAppThemeTokens.colors.subtleSurface),
            ) {
              Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.crop_preview_square),
                contentScale = ContentScale.Crop,
                modifier =
                  Modifier
                    .fillMaxSize()
                    .graphicsLayer(scaleX = zoom, scaleY = zoom),
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = stringResource(R.string.crop_preview_square),
              style = MaterialTheme.typography.bodySmall,
              color = SiteToAppThemeTokens.colors.mutedText,
            )
          }

          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
              modifier =
                Modifier
                  .size(84.dp)
                  .clip(CircleShape)
                  .background(SiteToAppThemeTokens.colors.subtleSurface),
            ) {
              Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.crop_preview_round),
                contentScale = ContentScale.Crop,
                modifier =
                  Modifier
                    .fillMaxSize()
                    .graphicsLayer(scaleX = zoom, scaleY = zoom),
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = stringResource(R.string.crop_preview_round),
              style = MaterialTheme.typography.bodySmall,
              color = SiteToAppThemeTokens.colors.mutedText,
            )
          }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "${stringResource(R.string.crop_zoom_label)} • ${String.format("%.1f", zoom)}×",
            style = MaterialTheme.typography.bodySmall,
            color = SiteToAppThemeTokens.colors.mutedText,
            textAlign = TextAlign.Start,
          )
          Slider(
            value = zoom,
            onValueChange = onZoomChange,
            valueRange = 1f..2.2f,
            colors =
              SliderDefaults.colors(
                thumbColor = SiteToAppThemeTokens.colors.goldAccent,
                activeTrackColor = SiteToAppThemeTokens.colors.goldAccent,
                inactiveTrackColor = SiteToAppThemeTokens.colors.cardBorder,
              ),
            modifier = Modifier.testTag("icon_crop_slider"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        shape = RoundedCornerShape(14.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        modifier = Modifier.testTag("crop_done_button"),
      ) {
        Text(
          text = stringResource(R.string.crop_done),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    },
  )
}
