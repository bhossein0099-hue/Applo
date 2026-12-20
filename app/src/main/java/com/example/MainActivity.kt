package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.SiteToAppViewModel
import com.example.ui.screens.BuilderScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.SiteToAppTheme

class MainActivity : ComponentActivity() {
  private val viewModel: SiteToAppViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      val state by viewModel.uiState.collectAsStateWithLifecycle()
      var showSplash by rememberSaveable { mutableStateOf(true) }

      LaunchedEffect(state.isDarkMode) {
        val barStyle =
          if (state.isDarkMode) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
          } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
          }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
      }

      SiteToAppTheme(darkTheme = state.isDarkMode) {
        Crossfade(
          targetState = showSplash,
          animationSpec = tween(durationMillis = 420),
          label = "splashToMain",
        ) { isSplash ->
          if (isSplash) {
            SplashScreen(onFinished = { showSplash = false })
          } else {
            BuilderScreen(viewModel = viewModel)
          }
        }
      }
    }
  }
}
