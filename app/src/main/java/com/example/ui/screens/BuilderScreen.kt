package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.WifiOff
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.AppPage
import com.example.ui.SiteToAppViewModel
import com.example.ui.UiMessage
import com.example.ui.components.AdvancedSettingsSection
import com.example.ui.components.IconCropPreviewDialog
import com.example.ui.components.IdentityCard
import com.example.ui.components.OwnershipConsentDialog
import com.example.ui.components.SiteToAppLogo
import com.example.ui.theme.SiteToAppThemeTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuilderScreen(viewModel: SiteToAppViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val focusManager = LocalFocusManager.current
  val snackbarHostState = remember { SnackbarHostState() }

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.refreshConnectivityStatus()
  }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
      if (uri != null) {
        viewModel.onIconPicked(uri)
      }
    }

  val saveApkLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive"),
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

  val animatedProgress by
    animateFloatAsState(
      targetValue = state.buildProgress,
      animationSpec = tween(durationMillis = 260),
      label = "buildProgress",
    )

  Crossfade(
    targetState = state.currentPage,
    animationSpec = tween(durationMillis = 220),
    label = "appPage",
  ) { page ->
    when (page) {
      AppPage.HISTORY -> {
        HistoryPage(
          items = state.historyItems,
          onLoadItem = viewModel::loadHistoryItem,
          onDeleteItem = viewModel::deleteHistoryItem,
          onClearAll = viewModel::clearHistory,
          onBack = viewModel::navigateBackToBuilder,
        )
      }
      AppPage.ABOUT -> {
        AboutPage(onBack = viewModel::navigateBackToBuilder)
      }
      AppPage.HELP, AppPage.PRIVACY, AppPage.TERMS -> {
        TextPolicyPage(page = page, onBack = viewModel::navigateBackToBuilder)
      }
      AppPage.BUILDER -> {
        Scaffold(
          containerColor = MaterialTheme.colorScheme.background,
          contentWindowInsets = WindowInsets.systemBars,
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
                  .widthIn(max = 520.dp)
                  .fillMaxWidth()
                  .verticalScroll(rememberScrollState())
                  .padding(horizontal = 20.dp, vertical = 14.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              // Minimal Header: Right = Logo + title + spaced EN subtitle, Left = circular moon toggle
              Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  SiteToAppLogo(
                    size = 38.dp,
                    contentDescription = stringResource(R.string.cd_logo),
                    showShadow = false,
                  )
                  Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                      text = stringResource(R.string.app_name),
                      style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                      color = MaterialTheme.colorScheme.onBackground,
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                      Text(
                        text = stringResource(R.string.app_subtitle_en),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.4.sp),
                        color = SiteToAppThemeTokens.colors.mutedText,
                      )
                    }
                  }
                }

                Surface(
                  shape = CircleShape,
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
                      modifier = Modifier.size(21.dp),
                    )
                  }
                }
              }

              // Subtle offline notice (building still works fully offline)
              AnimatedVisibility(
                visible = state.isOfflineNoticeVisible,
                enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(150)),
              ) {
                Surface(
                  modifier = Modifier.fillMaxWidth().testTag("offline_notice_banner"),
                  shape = RoundedCornerShape(16.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.WifiOff,
                      contentDescription = null,
                      tint = SiteToAppThemeTokens.colors.goldAccent,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = stringResource(R.string.offline_banner_notice),
                      style = MaterialTheme.typography.bodySmall,
                      color = SiteToAppThemeTokens.colors.mutedText,
                    )
                  }
                }
              }

              // Main Identity Card
              IdentityCard(
                appName = state.appName,
                siteUrl = state.siteUrl,
                appNameErrorRes = state.appNameErrorRes,
                siteUrlErrorRes = state.siteUrlErrorRes,
                selectedSwatch = state.selectedSwatch,
                customIconBitmap = state.customIconBitmap,
                iconCropZoom = state.iconCropZoom,
                onIconPreviewClick = { viewModel.setCropDialogVisible(true) },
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
                  viewModel.buildAppApk()
                },
              )

              // Collapsible white "تنظیمات بیشتر +" button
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

              // Solid gold primary button "ساخت اپ"
              Button(
                onClick = {
                  focusManager.clearFocus()
                  viewModel.buildAppApk()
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
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth().height(58.dp).testTag("build_app_button"),
              ) {
                Text(
                  text =
                    stringResource(
                      if (state.isBuilding) R.string.btn_building else R.string.btn_build_app
                    ),
                  style =
                    MaterialTheme.typography.labelLarge.copy(
                      fontSize = 16.sp,
                      fontWeight = FontWeight.Bold,
                    ),
                )
              }

              // Progress bar while building APK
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

              // Status line directly beneath "ساخت اپ"
              val artifact = state.artifact
              if (!state.isBuilding) {
                Text(
                  text =
                    if (artifact != null) {
                      stringResource(R.string.build_ready_format, artifact.sizeKb)
                    } else {
                      stringResource(R.string.status_offline_on_device)
                    },
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                  color =
                    if (artifact != null) {
                      SiteToAppThemeTokens.colors.success
                    } else {
                      SiteToAppThemeTokens.colors.mutedText
                    },
                  textAlign = TextAlign.Center,
                  modifier = Modifier.fillMaxWidth().testTag("build_ready_label"),
                )
              }

              // Full-width white button "ذخیرهٔ فایل نصب"
              OutlinedButton(
                onClick = {
                  if (artifact != null) {
                    saveApkLauncher.launch(artifact.fileName)
                  }
                },
                enabled = artifact != null && !state.isBuilding,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, SiteToAppThemeTokens.colors.cardBorder),
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    disabledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    disabledContentColor = SiteToAppThemeTokens.colors.mutedText,
                  ),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("save_package_button"),
              ) {
                Text(
                  text = stringResource(R.string.btn_save_package),
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                )
              }

              // Centered footer notes + compact subtle policy/utility navigation links
              Column(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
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

                FlowRow(
                  modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                  horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                  verticalArrangement = Arrangement.Center,
                ) {
                  val links =
                    listOf(
                      Triple(R.string.nav_history, AppPage.HISTORY, "nav_history_link"),
                      Triple(R.string.nav_help, AppPage.HELP, "nav_help_link"),
                      Triple(R.string.nav_about, AppPage.ABOUT, "nav_about_link"),
                      Triple(R.string.nav_privacy, AppPage.PRIVACY, "nav_privacy_link"),
                      Triple(R.string.nav_terms, AppPage.TERMS, "nav_terms_link"),
                    )
                  links.forEachIndexed { index, (labelRes, targetPage, tag) ->
                    FooterNavLink(
                      label = stringResource(labelRes),
                      onClick = { viewModel.navigateTo(targetPage) },
                      testTag = tag,
                    )
                    if (index < links.lastIndex) {
                      Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = SiteToAppThemeTokens.colors.mutedText.copy(alpha = 0.45f),
                        modifier = Modifier.align(Alignment.CenterVertically),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (state.isConsentDialogVisible) {
    OwnershipConsentDialog(
      onConfirm = viewModel::confirmOwnershipAndBuild,
      onDismiss = viewModel::dismissConsentDialog,
    )
  }

  val iconBitmap = state.customIconBitmap
  if (state.isCropDialogVisible && iconBitmap != null) {
    IconCropPreviewDialog(
      bitmap = iconBitmap,
      zoom = state.iconCropZoom,
      onZoomChange = viewModel::onIconCropZoomChange,
      onDismiss = { viewModel.setCropDialogVisible(false) },
    )
  }
}

@Composable
private fun FooterNavLink(
  label: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Box(
    modifier =
      Modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(10.dp))
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 6.dp, vertical = 4.dp)
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
      color = SiteToAppThemeTokens.colors.mutedText.copy(alpha = 0.85f),
    )
  }
}
