package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.InkDark

/**
 * Custom crisp squircle brand badge featuring a dark-to-gold gradient (#25272B -> #B89A64)
 * with a white browser-window/globe outline flowing via an arrow into a smartphone shape.
 */
@Composable
fun SiteToAppLogo(
  size: Dp,
  contentDescription: String? = null,
  modifier: Modifier = Modifier,
  showShadow: Boolean = true,
) {
  val cornerRadiusDp = size * 0.28f
  val shadowMod =
    if (showShadow) {
      Modifier.shadow(
        elevation = if (size >= 72.dp) 18.dp else 8.dp,
        shape = RoundedCornerShape(cornerRadiusDp),
        ambientColor = InkDark.copy(alpha = 0.28f),
        spotColor = GoldAccent.copy(alpha = 0.34f),
      )
    } else {
      Modifier
    }

  Canvas(
    modifier =
      modifier
        .size(size)
        .then(shadowMod)
        .semantics {
          if (contentDescription != null) {
            this.contentDescription = contentDescription
          }
        }
  ) {
    val w = this.size.width
    val h = this.size.height
    val corner = w * 0.28f

    // Background squircle with smooth diagonal dark-to-gold gradient
    drawRoundRect(
      brush =
        Brush.linearGradient(
          colors = listOf(InkDark, Color(0xFF3E3A32), GoldAccent),
          start = Offset(0f, 0f),
          end = Offset(w, h),
        ),
      cornerRadius = CornerRadius(corner, corner),
    )

    // Subtle soft highlight rim for depth
    drawRoundRect(
      color = Color.White.copy(alpha = 0.14f),
      cornerRadius = CornerRadius(corner, corner),
      style = Stroke(width = w * 0.022f),
    )

    val strokeW = (w * 0.052f).coerceAtLeast(1.8f)
    val whiteStroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Left: Browser window outline
    val winLeft = w * 0.17f
    val winTop = h * 0.25f
    val winW = w * 0.41f
    val winH = h * 0.47f
    drawRoundRect(
      color = Color.White.copy(alpha = 0.96f),
      topLeft = Offset(winLeft, winTop),
      size = Size(winW, winH),
      cornerRadius = CornerRadius(w * 0.075f, w * 0.075f),
      style = whiteStroke,
    )

    // Browser title bar line
    val barY = winTop + winH * 0.24f
    drawLine(
      color = Color.White.copy(alpha = 0.85f),
      start = Offset(winLeft, barY),
      end = Offset(winLeft + winW, barY),
      strokeWidth = strokeW * 0.78f,
    )

    // Tiny browser dots
    val dotR = w * 0.017f
    val dotY = winTop + winH * 0.12f
    for (i in 0..1) {
      drawCircle(
        color = Color.White.copy(alpha = 0.9f),
        radius = dotR,
        center = Offset(winLeft + w * (0.075f + i * 0.06f), dotY),
      )
    }

    // Minimal globe lines inside browser window
    val globeCx = winLeft + winW * 0.46f
    val globeCy = barY + (winH - (barY - winTop)) * 0.52f
    val globeR = winW * 0.25f
    drawCircle(
      color = Color.White.copy(alpha = 0.95f),
      radius = globeR,
      center = Offset(globeCx, globeCy),
      style = Stroke(width = strokeW * 0.72f),
    )
    drawLine(
      color = Color.White.copy(alpha = 0.85f),
      start = Offset(globeCx - globeR, globeCy),
      end = Offset(globeCx + globeR, globeCy),
      strokeWidth = strokeW * 0.62f,
    )
    drawOval(
      color = Color.White.copy(alpha = 0.85f),
      topLeft = Offset(globeCx - globeR * 0.48f, globeCy - globeR),
      size = Size(globeR * 0.96f, globeR * 2f),
      style = Stroke(width = strokeW * 0.6f),
    )

    // Right: Smartphone silhouette outline
    val phoneLeft = w * 0.60f
    val phoneTop = h * 0.30f
    val phoneW = w * 0.24f
    val phoneH = h * 0.46f

    // Subtle dark backing behind phone edge so overlapping arrow pops cleanly
    drawRoundRect(
      color = Color(0xFF3E3A32).copy(alpha = 0.85f),
      topLeft = Offset(phoneLeft - w * 0.01f, phoneTop - w * 0.01f),
      size = Size(phoneW + w * 0.02f, phoneH + w * 0.02f),
      cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
    )
    drawRoundRect(
      color = Color.White,
      topLeft = Offset(phoneLeft, phoneTop),
      size = Size(phoneW, phoneH),
      cornerRadius = CornerRadius(w * 0.065f, w * 0.065f),
      style = whiteStroke,
    )
    // Home indicator bar on phone
    drawLine(
      color = Color.White.copy(alpha = 0.9f),
      start = Offset(phoneLeft + phoneW * 0.34f, phoneTop + phoneH - h * 0.065f),
      end = Offset(phoneLeft + phoneW * 0.66f, phoneTop + phoneH - h * 0.065f),
      strokeWidth = strokeW * 0.7f,
      cap = StrokeCap.Round,
    )

    // Flowing curved arrow from browser window into smartphone
    val arrowPath =
      Path().apply {
        moveTo(w * 0.46f, h * 0.63f)
        cubicTo(
          w * 0.50f,
          h * 0.50f,
          w * 0.60f,
          h * 0.49f,
          w * 0.69f,
          h * 0.51f,
        )
      }
    // Slight halo under arrow for crisp separation
    drawPath(
      path = arrowPath,
      color = InkDark.copy(alpha = 0.45f),
      style = Stroke(width = strokeW * 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
      path = arrowPath,
      color = Color.White,
      style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    // Arrow head pointing into smartphone
    val headPath =
      Path().apply {
        moveTo(w * 0.64f, h * 0.445f)
        lineTo(w * 0.71f, h * 0.51f)
        lineTo(w * 0.635f, h * 0.565f)
      }
    drawPath(
      path = headPath,
      color = Color.White,
      style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
  }
}

/**
 * Compact monochrome globe-to-smartphone emblem rendered inside the icon preview
 * when the user hasn't typed an app name or selected an image yet.
 */
@Composable
fun MiniAppGlyph(modifier: Modifier = Modifier, tint: Color = Color.White) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val strokeW = (w * 0.08f).coerceAtLeast(1.8f)
    val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    drawRoundRect(
      color = tint,
      topLeft = Offset(w * 0.24f, h * 0.14f),
      size = Size(w * 0.52f, h * 0.72f),
      cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
      style = stroke,
    )
    drawCircle(
      color = tint.copy(alpha = 0.92f),
      radius = w * 0.14f,
      center = Offset(w * 0.50f, h * 0.46f),
      style = Stroke(width = strokeW * 0.78f),
    )
    drawLine(
      color = tint.copy(alpha = 0.9f),
      start = Offset(w * 0.42f, h * 0.74f),
      end = Offset(w * 0.58f, h * 0.74f),
      strokeWidth = strokeW * 0.8f,
      cap = StrokeCap.Round,
    )
  }
}
