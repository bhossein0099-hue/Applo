package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.SiteToAppViewModel
import com.example.ui.UiMessage
import com.example.ui.components.AdvancedSettingsSection
import com.example.ui.components.IdentityCard
import com.example.ui.components.SiteToAppLogo
import com.example.ui.theme.SiteToAppThemeTokens
import java.io.File

@Composable
fun BuilderScreen(viewModel: SiteToAppViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val focusManager = LocalFocusManager.current
  val snackbarHostState = remember { SnackbarHostState() }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
      if (uri != null) {
        viewModel.onIconPicked(uri)
      }
    }

  val saveDocumentLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
      if (uri != null) {
        viewModel.saveArtifactToUri(uri)
      }
    }

  LaunchedEffect(Unit) {
    viewModel.messages.collect { message ->
      when (message) {
        is UiMessage.Resource -> snackbarHostState.showSnackbar(context.getString(message.resId))
      }
    }
  }

  val shareChooserTitle = stringResource(R.string.share_chooser_title)
  val animatedProgress by
    animateFloatAsState(
      targetValue = state.buildProgress,
      animationSpec = tween(durationMillis = 260),
      label = "buildProgress",
    )

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
  ) { innerPadding ->
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .padding(innerPadding)
          .imePadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
      ) {
        // Header: Right = Logo + Persian title + English micro label, Left = Moon/Sun toggle
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SiteToAppLogo(
              size = 44.dp,
              contentDescription = stringResource(R.string.cd_logo),
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
              CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                  text = stringResource(R.string.app_subtitle_en),
                  style = MaterialTheme.typography.labelSmall,
                  color = SiteToAppThemeTokens.colors.mutedText,
                )
              }
            }
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
          ) {
            IconButton(
              onClick = viewModel::toggleDarkMode,
              modifier = Modifier.testTag("theme_toggle_button"),
            ) {
              Icon(
                imageVector =
                  if (state.isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = stringResource(R.string.cd_toggle_theme),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
              )
            }
          }
        }

        // Hero block
        Column(
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = stringResource(R.string.hero_title),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.hero_subtitle),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            color = SiteToAppThemeTokens.colors.mutedText,
          )
        }

        // Main Identity Card
        IdentityCard(
          appName = state.appName,
          siteUrl = state.siteUrl,
          appNameErrorRes = state.appNameErrorRes,
          siteUrlErrorRes = state.siteUrlErrorRes,
          selectedSwatch = state.selectedSwatch,
          customIconBitmap = state.customIconBitmap,
          onAppNameChange = viewModel::onAppNameChange,
          onSiteUrlChange = viewModel::onSiteUrlChange,
          onPickIconClick = {
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          onClearIconClick = viewModel::onClearCustomIcon,
          onSwatchSelected = viewModel::onSwatchSelected,
          onUrlDone = {
            focusManager.clearFocus()
            viewModel.buildAppProject()
          },
        )

        // Collapsible advanced settings + Build CTA + Ready section
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          AdvancedSettingsSection(
            expanded = state.isSettingsExpanded,
            fullscreen = state.fullscreen,
            pullToRefresh = state.pullToRefresh,
            allowExternalLinks = state.allowExternalLinks,
            orientation = state.orientation,
            onToggleExpanded = viewModel::toggleSettingsExpanded,
            onFullscreenChanged = viewModel::onFullscreenChanged,
            onPullToRefreshChanged = viewModel::onPullToRefreshChanged,
            onAllowExternalLinksChanged = viewModel::onAllowExternalLinksChanged,
            onOrientationSelected = viewModel::onOrientationSelected,
          )

          // Big gold primary CTA
          Button(
            onClick = {
              focusManager.clearFocus()
              viewModel.buildAppProject()
            },
            enabled = !state.isBuilding,
            shape = RoundedCornerShape(20.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
              ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp).testTag("build_app_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text =
                stringResource(
                  if (state.isBuilding) R.string.btn_building else R.string.btn_build_app
                ),
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
          }

          // Progress bar while building
          AnimatedVisibility(
            visible = state.isBuilding,
            enter = fadeIn(spring()) + expandVertically(spring()),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(180)),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
                color = SiteToAppThemeTokens.colors.goldAccent,
                trackColor = SiteToAppThemeTokens.colors.cardBorder,
                strokeCap = StrokeCap.Round,
              )
              state.buildStepRes?.let { stepRes ->
                Text(
                  text = stringResource(stepRes),
                  style = MaterialTheme.typography.bodySmall,
                  color = SiteToAppThemeTokens.colors.mutedText,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }

          // Ready / Download section after build completes
          val artifact = state.artifact
          AnimatedVisibility(
            visible = artifact != null && !state.isBuilding,
            enter = fadeIn(spring()) + expandVertically(spring()),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(150)),
          ) {
            if (artifact != null) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = stringResource(R.string.build_ready_format, artifact.sizeKb),
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                  color = SiteToAppThemeTokens.colors.success,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.testTag("build_ready_label"),
                )

                OutlinedButton(
                  onClick = { saveDocumentLauncher.launch(artifact.fileName) },
                  shape = RoundedCornerShape(18.dp),
                  border = BorderStroke(1.2.dp, SiteToAppThemeTokens.colors.goldAccent),
                  modifier =
                    Modifier.fillMaxWidth().height(52.dp).testTag("save_package_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(19.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = stringResource(R.string.btn_save_package),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceEvenly,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  TextButton(
                    onClick = {
                      val file = File(artifact.absolutePath)
                      if (file.exists()) {
                        val contentUri =
                          FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file,
                          )
                        val shareIntent =
                          Intent(Intent.ACTION_SEND).apply {
                            type = "application/zip"
                            putExtra(Intent.EXTRA_STREAM, contentUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                          }
                        context.startActivity(
                          Intent.createChooser(shareIntent, shareChooserTitle)
                        )
                      }
                    },
                    modifier = Modifier.testTag("share_package_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Share,
                      contentDescription = null,
                      tint = SiteToAppThemeTokens.colors.mutedText,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = stringResource(R.string.btn_share_package),
                      style = MaterialTheme.typography.labelMedium,
                      color = SiteToAppThemeTokens.colors.mutedText,
                    )
                  }

                  TextButton(
                    onClick = { viewModel.setGuideSheetVisible(true) },
                    modifier = Modifier.testTag("build_guide_button"),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                      contentDescription = null,
                      tint = SiteToAppThemeTokens.colors.mutedText,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = stringResource(R.string.btn_build_guide),
                      style = MaterialTheme.typography.labelMedium,
                      color = SiteToAppThemeTokens.colors.mutedText,
                    )
                  }
                }
              }
            }
          }
        }

        // Centered footer notes
        Column(
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = stringResource(R.string.footer_internet_required),
            style = MaterialTheme.typography.bodySmall,
            color = SiteToAppThemeTokens.colors.mutedText,
            textAlign = TextAlign.Center,
          )
          Text(
            text = stringResource(R.string.footer_keep_data),
            style = MaterialTheme.typography.bodySmall,
            color = SiteToAppThemeTokens.colors.mutedText.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
          )
        }
      }
    }
  }

  if (state.isGuideSheetVisible) {
    GuideBottomSheet(onDismiss = { viewModel.setGuideSheetVisible(false) })
  }
}
