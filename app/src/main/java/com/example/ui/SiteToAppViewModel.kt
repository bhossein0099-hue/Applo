package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.ApkBuilder
import com.example.data.AppNameValidationResult
import com.example.data.AppPolicyValidator
import com.example.data.AppThemeSwatch
import com.example.data.BuildArtifact
import com.example.data.BuildConfigInput
import com.example.data.BuildHistoryItem
import com.example.data.NetworkStatusHelper
import com.example.data.PreferencesRepository
import com.example.data.ScreenOrientation
import com.example.data.UrlValidationResult
import com.example.data.UrlValidator
import java.io.File
import java.io.FileInputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppPage {
  BUILDER,
  HISTORY,
  HELP,
  ABOUT,
  PRIVACY,
  TERMS,
}

data class BuilderUiState(
  val isDarkMode: Boolean = false,
  val currentPage: AppPage = AppPage.BUILDER,
  val appName: String = "",
  val siteUrl: String = "",
  val appNameErrorRes: Int? = null,
  val siteUrlErrorRes: Int? = null,
  val selectedSwatch: AppThemeSwatch = AppThemeSwatch.CHARCOAL,
  val customIconBitmap: Bitmap? = null,
  val iconCropZoom: Float = 1f,
  val isCropDialogVisible: Boolean = false,
  val isSettingsExpanded: Boolean = false,
  val fullscreen: Boolean = false,
  val pullToRefresh: Boolean = true,
  val allowExternalLinks: Boolean = false,
  val orientation: ScreenOrientation = ScreenOrientation.PORTRAIT,
  val isBuilding: Boolean = false,
  val buildProgress: Float = 0f,
  @param:StringRes val buildStepRes: Int? = null,
  val artifact: BuildArtifact? = null,
  val hasConfirmedOwnership: Boolean = false,
  val isConsentDialogVisible: Boolean = false,
  val historyItems: List<BuildHistoryItem> = emptyList(),
  val isOfflineNoticeVisible: Boolean = false,
)

sealed interface UiMessage {
  data class Resource(@param:StringRes val resId: Int) : UiMessage
}

class SiteToAppViewModel(application: Application) : AndroidViewModel(application) {
  private val preferencesRepo = PreferencesRepository(application.applicationContext)
  private val apkBuilder = ApkBuilder(application.applicationContext)

  private val _uiState = MutableStateFlow(BuilderUiState())
  val uiState: StateFlow<BuilderUiState> = _uiState.asStateFlow()

  private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 4)
  val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

  init {
    viewModelScope.launch {
      preferencesRepo.isDarkMode.collect { dark ->
        _uiState.update { it.copy(isDarkMode = dark) }
      }
    }
    viewModelScope.launch {
      preferencesRepo.hasConfirmedOwnership.collect { confirmed ->
        _uiState.update { it.copy(hasConfirmedOwnership = confirmed) }
      }
    }
    viewModelScope.launch {
      preferencesRepo.buildHistory.collect { items ->
        _uiState.update { it.copy(historyItems = items) }
      }
    }
    refreshConnectivityStatus()
  }

  fun refreshConnectivityStatus() {
    val online = NetworkStatusHelper.isOnline(getApplication())
    _uiState.update { it.copy(isOfflineNoticeVisible = !online) }
  }

  fun navigateTo(page: AppPage) {
    _uiState.update { it.copy(currentPage = page) }
  }

  fun navigateBackToBuilder() {
    _uiState.update { it.copy(currentPage = AppPage.BUILDER) }
  }

  fun toggleDarkMode() {
    val target = !_uiState.value.isDarkMode
    _uiState.update { it.copy(isDarkMode = target) }
    viewModelScope.launch { preferencesRepo.setDarkMode(target) }
  }

  fun onAppNameChange(value: String) {
    _uiState.update {
      it.copy(
        appName = value.take(40),
        appNameErrorRes = null,
      )
    }
  }

  fun onSiteUrlChange(value: String) {
    _uiState.update {
      it.copy(
        siteUrl = value,
        siteUrlErrorRes = null,
      )
    }
  }

  fun onSwatchSelected(swatch: AppThemeSwatch) {
    _uiState.update { it.copy(selectedSwatch = swatch) }
  }

  fun onIconPicked(uri: Uri) {
    viewModelScope.launch(Dispatchers.IO) {
      val bitmap = apkBuilder.decodePickedIcon(uri)
      if (bitmap != null) {
        _uiState.update {
          it.copy(
            customIconBitmap = bitmap,
            iconCropZoom = 1f,
            isCropDialogVisible = true,
          )
        }
      } else {
        _messages.tryEmit(UiMessage.Resource(R.string.icon_error))
      }
    }
  }

  fun setCropDialogVisible(visible: Boolean) {
    _uiState.update { it.copy(isCropDialogVisible = visible) }
  }

  fun onIconCropZoomChange(zoom: Float) {
    _uiState.update { it.copy(iconCropZoom = zoom.coerceIn(1f, 2.2f)) }
  }

  fun onClearCustomIcon() {
    _uiState.update {
      it.copy(
        customIconBitmap = null,
        iconCropZoom = 1f,
        isCropDialogVisible = false,
      )
    }
  }

  fun toggleSettingsExpanded() {
    _uiState.update { it.copy(isSettingsExpanded = !it.isSettingsExpanded) }
  }

  fun onFullscreenChanged(enabled: Boolean) {
    _uiState.update { it.copy(fullscreen = enabled) }
  }

  fun onPullToRefreshChanged(enabled: Boolean) {
    _uiState.update { it.copy(pullToRefresh = enabled) }
  }

  fun onAllowExternalLinksChanged(enabled: Boolean) {
    _uiState.update { it.copy(allowExternalLinks = enabled) }
  }

  fun onOrientationSelected(orientation: ScreenOrientation) {
    _uiState.update { it.copy(orientation = orientation) }
  }

  fun loadHistoryItem(item: BuildHistoryItem) {
    _uiState.update {
      it.copy(
        currentPage = AppPage.BUILDER,
        appName = item.appName,
        siteUrl = item.siteUrl,
        selectedSwatch = AppThemeSwatch.fromHex(item.swatchHex),
        fullscreen = item.fullscreen,
        pullToRefresh = item.pullToRefresh,
        allowExternalLinks = item.allowExternalLinks,
        orientation = ScreenOrientation.fromName(item.orientationName),
        appNameErrorRes = null,
        siteUrlErrorRes = null,
      )
    }
    _messages.tryEmit(UiMessage.Resource(R.string.history_loaded_notice))
  }

  fun deleteHistoryItem(id: String) {
    viewModelScope.launch { preferencesRepo.deleteHistoryItem(id) }
  }

  fun clearHistory() {
    viewModelScope.launch { preferencesRepo.clearHistory() }
  }

  fun dismissConsentDialog() {
    _uiState.update { it.copy(isConsentDialogVisible = false) }
  }

  fun confirmOwnershipAndBuild() {
    _uiState.update {
      it.copy(
        hasConfirmedOwnership = true,
        isConsentDialogVisible = false,
      )
    }
    viewModelScope.launch {
      preferencesRepo.setOwnershipConfirmed(true)
      executeBuildInternal()
    }
  }

  fun buildAppApk() {
    val snapshot = _uiState.value
    if (snapshot.isBuilding) return

    refreshConnectivityStatus()

    val trimmedName = snapshot.appName.trim()
    val nameValidation = AppPolicyValidator.validateAppName(trimmedName)
    val nameError =
      when (nameValidation) {
        AppNameValidationResult.Valid -> null
        AppNameValidationResult.Empty -> R.string.error_app_name_empty
        AppNameValidationResult.TooShortOrInvalid -> R.string.error_app_name_short
        AppNameValidationResult.BlockedMisleading -> R.string.error_misleading_app
      }

    val urlResult = UrlValidator.validate(snapshot.siteUrl)
    val urlError =
      when (urlResult) {
        is UrlValidationResult.Valid -> {
          if (AppPolicyValidator.isMisleading(trimmedName, urlResult.host)) {
            R.string.error_misleading_app
          } else {
            null
          }
        }
        UrlValidationResult.Empty -> R.string.error_site_url_empty
        UrlValidationResult.Invalid -> R.string.error_site_url_invalid
      }

    if (nameError != null || urlError != null || urlResult !is UrlValidationResult.Valid) {
      _uiState.update {
        it.copy(
          appNameErrorRes = nameError,
          siteUrlErrorRes = urlError,
        )
      }
      return
    }

    if (!snapshot.hasConfirmedOwnership) {
      _uiState.update {
        it.copy(
          siteUrl = urlResult.normalizedUrl,
          isConsentDialogVisible = true,
        )
      }
      return
    }

    viewModelScope.launch { executeBuildInternal() }
  }

  private suspend fun executeBuildInternal() {
    val snapshot = _uiState.value
    if (snapshot.isBuilding) return

    val trimmedName = snapshot.appName.trim()
    val urlResult = UrlValidator.validate(snapshot.siteUrl)
    if (urlResult !is UrlValidationResult.Valid) return

    _uiState.update {
      it.copy(
        siteUrl = urlResult.normalizedUrl,
        isBuilding = true,
        buildProgress = 0.08f,
        buildStepRes = R.string.build_step_prepare,
        artifact = null,
      )
    }

    try {
      val identity = preferencesRepo.allocateProjectIdentity(urlResult.host)
      val input =
        BuildConfigInput(
          appName = trimmedName,
          siteUrl = urlResult.normalizedUrl,
          swatch = snapshot.selectedSwatch,
          fullscreen = snapshot.fullscreen,
          pullToRefresh = snapshot.pullToRefresh,
          allowExternalLinks = snapshot.allowExternalLinks,
          orientation = snapshot.orientation,
          identity = identity,
        )
      val artifact =
        apkBuilder.buildApk(
          config = input,
          customIconBitmap = snapshot.customIconBitmap,
          cropZoom = snapshot.iconCropZoom,
        ) { progress, stepRes ->
          _uiState.update {
            it.copy(
              buildProgress = progress,
              buildStepRes = stepRes,
            )
          }
        }
      preferencesRepo.addHistoryItem(
        BuildHistoryItem(
          id = UUID.randomUUID().toString(),
          appName = trimmedName,
          siteUrl = urlResult.normalizedUrl,
          swatchHex = snapshot.selectedSwatch.hex,
          packageName = artifact.packageName,
          versionCode = artifact.versionCode,
          fileName = artifact.fileName,
          sizeKb = artifact.sizeKb,
          timestampMillis = System.currentTimeMillis(),
          fullscreen = snapshot.fullscreen,
          pullToRefresh = snapshot.pullToRefresh,
          allowExternalLinks = snapshot.allowExternalLinks,
          orientationName = snapshot.orientation.name,
        )
      )
      _uiState.update {
        it.copy(
          isBuilding = false,
          buildProgress = 1f,
          buildStepRes = null,
          artifact = artifact,
        )
      }
    } catch (e: Exception) {
      Log.e(TAG, "APK build failed", e)
      _uiState.update {
        it.copy(
          isBuilding = false,
          buildProgress = 0f,
          buildStepRes = null,
        )
      }
      _messages.tryEmit(UiMessage.Resource(R.string.build_error))
    }
  }

  fun saveArtifactToUri(destinationUri: Uri) {
    val artifact = _uiState.value.artifact ?: return
    viewModelScope.launch {
      val success =
        withContext(Dispatchers.IO) {
          try {
            val sourceFile = File(artifact.absolutePath)
            if (!sourceFile.exists()) return@withContext false
            val resolver = getApplication<Application>().contentResolver
            resolver.openOutputStream(destinationUri)?.use { out ->
              FileInputStream(sourceFile).use { input ->
                input.copyTo(out)
              }
            } != null
          } catch (e: Exception) {
            Log.e(TAG, "Saving APK failed", e)
            false
          }
        }
      _messages.tryEmit(
        UiMessage.Resource(if (success) R.string.saved_success else R.string.saved_error)
      )
    }
  }

  companion object {
    private const val TAG = "SiteToAppViewModel"
  }
}
