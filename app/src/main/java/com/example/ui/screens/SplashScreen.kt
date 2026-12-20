package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.SiteToAppLogo
import com.example.ui.theme.SiteToAppThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {
  val logoAlpha = remember { Animatable(0f) }
  val logoScale = remember { Animatable(0.88f) }
  val creditAlpha = remember { Animatable(0f) }

  LaunchedEffect(Unit) {
    launch {
      logoAlpha.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
      )
    }
    launch {
      logoScale.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
      )
    }
    delay(320)
    creditAlpha.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
    )
    delay(1000)
    onFinished()
  }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .safeDrawingPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      SiteToAppLogo(
        size = 104.dp,
        contentDescription = stringResource(R.string.cd_logo),
        modifier = Modifier.alpha(logoAlpha.value).scale(logoScale.value),
      )
      Spacer(modifier = Modifier.height(26.dp))
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
          text = stringResource(R.string.splash_credit),
          style =
            MaterialTheme.typography.bodyLarge.copy(
              fontWeight = FontWeight.Medium,
              fontSize = 15.sp,
              letterSpacing = 0.6.sp,
            ),
          color = SiteToAppThemeTokens.colors.mutedText,
          modifier = Modifier.alpha(creditAlpha.value),
        )
      }
    }
  }
}
