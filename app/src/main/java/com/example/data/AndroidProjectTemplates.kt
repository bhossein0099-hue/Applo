package com.example.data

object AndroidProjectTemplates {
  fun escapeXml(value: String): String =
    buildString(value.length) {
      value.forEach { ch ->
        when (ch) {
          '&' -> append("&amp;")
          '<' -> append("&lt;")
          '>' -> append("&gt;")
          '"' -> append("&quot;")
          '\'' -> append("\\'")
          else -> append(ch)
        }
      }
    }

  fun escapeKotlinString(value: String): String =
    buildString(value.length) {
      value.forEach { ch ->
        when (ch) {
          '\\' -> append("\\\\")
          '"' -> append("\\\"")
          '$' -> append("\\$")
          '\n' -> append("\\n")
          '\r' -> append("\\r")
          else -> append(ch)
        }
      }
    }

  fun settingsGradle(appName: String): String {
    val cleanName = appName.replace(Regex("[\"\\\\\n\r]"), "").trim().ifEmpty { "SiteToApp" }
    return """
      pluginManagement {
          repositories {
              google()
              mavenCentral()
              gradlePluginPortal()
          }
      }
      dependencyResolutionManagement {
          repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
          repositories {
              google()
              mavenCentral()
          }
      }
      rootProject.name = "$cleanName"
      include(":app")
    """.trimIndent() + "\n"
  }

  fun rootBuildGradle(): String =
    """
      plugins {
          id("com.android.application") version "8.9.1" apply false
          id("org.jetbrains.kotlin.android") version "2.1.20" apply false
      }
    """.trimIndent() + "\n"

  fun gradleProperties(): String =
    """
      org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
      android.useAndroidX=true
      kotlin.code.style=official
      android.nonTransitiveRClass=true
    """.trimIndent() + "\n"

  fun appBuildGradle(config: BuildConfigInput): String =
    """
      plugins {
          id("com.android.application")
          id("org.jetbrains.kotlin.android")
      }

      android {
          namespace = "${config.identity.packageName}"
          compileSdk = 35

          defaultConfig {
              applicationId = "${config.identity.packageName}"
              minSdk = 24
              targetSdk = 35
              versionCode = ${config.identity.versionCode}
              versionName = "1.0.${config.identity.versionCode - 1}"
          }

          buildTypes {
              release {
                  isMinifyEnabled = true
                  proguardFiles(
                      getDefaultProguardFile("proguard-android-optimize.txt"),
                      "proguard-rules.pro"
                  )
              }
          }

          compileOptions {
              sourceCompatibility = JavaVersion.VERSION_17
              targetCompatibility = JavaVersion.VERSION_17
          }

          kotlinOptions {
              jvmTarget = "17"
          }
      }

      dependencies {
          implementation("androidx.core:core-ktx:1.15.0")
          implementation("androidx.appcompat:appcompat:1.7.0")
          implementation("androidx.activity:activity-ktx:1.10.1")
          implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
      }
    """.trimIndent() + "\n"

  fun androidManifest(config: BuildConfigInput): String =
    """
      <?xml version="1.0" encoding="utf-8"?>
      <manifest xmlns:android="http://schemas.android.com/apk/res/android">

          <uses-permission android:name="android.permission.INTERNET" />
          <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />

          <application
              android:allowBackup="true"
              android:icon="@mipmap/ic_launcher"
              android:label="@string/app_name"
              android:roundIcon="@mipmap/ic_launcher_round"
              android:supportsRtl="true"
              android:theme="@style/Theme.GeneratedApp"
              android:usesCleartextTraffic="false">
              <activity
                  android:name=".MainActivity"
                  android:configChanges="orientation|screenSize|keyboardHidden"
                  android:exported="true"
                  android:screenOrientation="${config.orientation.manifestValue}">
                  <intent-filter>
                      <action android:name="android.intent.action.MAIN" />
                      <category android:name="android.intent.category.LAUNCHER" />
                  </intent-filter>
              </activity>
          </application>
      </manifest>
    """.trimIndent() + "\n"

  fun stringsXml(config: BuildConfigInput): String =
    """
      <?xml version="1.0" encoding="utf-8"?>
      <resources>
          <string name="app_name">${escapeXml(config.appName)}</string>
          <string name="offline_title">اتصال اینترنت برقرار نیست</string>
          <string name="offline_message">برای نمایش محتوای سایت اینترنت لازم است. اتصال خود را بررسی کنید و دوباره تلاش کنید.</string>
          <string name="offline_retry">تلاش مجدد</string>
      </resources>
    """.trimIndent() + "\n"

  fun colorsXml(config: BuildConfigInput): String =
    """
      <?xml version="1.0" encoding="utf-8"?>
      <resources>
          <color name="brand_primary">${config.swatch.hex}</color>
          <color name="brand_surface">#F5F3EF</color>
          <color name="brand_on_surface">#25272B</color>
          <color name="brand_muted">#8A8A86</color>
      </resources>
    """.trimIndent() + "\n"

  fun themesXml(config: BuildConfigInput): String =
    """
      <?xml version="1.0" encoding="utf-8"?>
      <resources>
          <style name="Theme.GeneratedApp" parent="Theme.AppCompat.Light.NoActionBar">
              <item name="colorPrimary">@color/brand_primary</item>
              <item name="android:statusBarColor">${config.swatch.hex}</item>
              <item name="android:windowBackground">@color/brand_surface</item>
              <item name="android:fontFamily">@font/vazirmatn</item>
          </style>
      </resources>
    """.trimIndent() + "\n"

  fun adaptiveLauncherXml(): String =
    """
      <?xml version="1.0" encoding="utf-8"?>
      <adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
          <background android:drawable="@drawable/ic_launcher_background" />
          <foreground android:drawable="@drawable/ic_launcher_foreground" />
      </adaptive-icon>
    """.trimIndent() + "\n"

  fun launcherBackgroundXml(hexColor: String): String =
    """
      <?xml version="1.0" encoding="utf-8"?>
      <vector xmlns:android="http://schemas.android.com/apk/res/android"
          android:width="108dp"
          android:height="108dp"
          android:viewportWidth="108"
          android:viewportHeight="108">
          <path
              android:fillColor="$hexColor"
              android:pathData="M0,0h108v108h-108z" />
      </vector>
    """.trimIndent() + "\n"

  fun launcherForegroundXml(): String =
    """
      <?xml version="1.0" encoding="utf-8"?>
      <layer-list xmlns:android="http://schemas.android.com/apk/res/android">
          <item
              android:width="72dp"
              android:height="72dp"
              android:drawable="@drawable/ic_launcher_emblem"
              android:gravity="center" />
      </layer-list>
    """.trimIndent() + "\n"

  fun layoutActivityMainXml(config: BuildConfigInput): String {
    val webViewBlock =
      if (config.pullToRefresh) {
        """
          <androidx.swiperefreshlayout.widget.SwipeRefreshLayout
              android:id="@+id/swipeRefresh"
              android:layout_width="match_parent"
              android:layout_height="match_parent">

              <WebView
                  android:id="@+id/webView"
                  android:layout_width="match_parent"
                  android:layout_height="match_parent" />
          </androidx.swiperefreshlayout.widget.SwipeRefreshLayout>
        """.trimIndent()
      } else {
        """
          <WebView
              android:id="@+id/webView"
              android:layout_width="match_parent"
              android:layout_height="match_parent" />
        """.trimIndent()
      }

    return """
      <?xml version="1.0" encoding="utf-8"?>
      <FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
          android:id="@+id/rootContainer"
          android:layout_width="match_parent"
          android:layout_height="match_parent"
          android:background="@color/brand_surface"
          android:layoutDirection="rtl">

          $webViewBlock

          <ProgressBar
              android:id="@+id/progressBar"
              style="?android:attr/progressBarStyleHorizontal"
              android:layout_width="match_parent"
              android:layout_height="3dp"
              android:indeterminate="false"
              android:max="100"
              android:progressTint="@color/brand_primary"
              android:visibility="gone" />

          <LinearLayout
              android:id="@+id/offlineLayout"
              android:layout_width="match_parent"
              android:layout_height="match_parent"
              android:background="@color/brand_surface"
              android:gravity="center"
              android:orientation="vertical"
              android:padding="28dp"
              android:visibility="gone">

              <TextView
                  android:layout_width="wrap_content"
                  android:layout_height="wrap_content"
                  android:fontFamily="@font/vazirmatn"
                  android:text="@string/offline_title"
                  android:textColor="@color/brand_on_surface"
                  android:textSize="20sp"
                  android:textStyle="bold" />

              <TextView
                  android:layout_width="wrap_content"
                  android:layout_height="wrap_content"
                  android:layout_marginTop="10dp"
                  android:fontFamily="@font/vazirmatn"
                  android:gravity="center"
                  android:text="@string/offline_message"
                  android:textColor="@color/brand_muted"
                  android:textSize="14sp" />

              <Button
                  android:id="@+id/retryButton"
                  android:layout_width="wrap_content"
                  android:layout_height="48dp"
                  android:layout_marginTop="20dp"
                  android:backgroundTint="@color/brand_primary"
                  android:fontFamily="@font/vazirmatn"
                  android:paddingStart="28dp"
                  android:paddingEnd="28dp"
                  android:text="@string/offline_retry"
                  android:textColor="#FFFFFF" />
          </LinearLayout>
      </FrameLayout>
    """.trimIndent() + "\n"
  }

  fun mainActivityKotlin(config: BuildConfigInput): String {
    val escapedUrl = escapeKotlinString(config.siteUrl)
    val swipeInit =
      if (config.pullToRefresh) {
        """
          val swipeRefresh = findViewById<androidx.swiperefreshlayout.widget.SwipeRefreshLayout>(R.id.swipeRefresh)
          swipeRefresh.setColorSchemeColors(android.graphics.Color.parseColor("${config.swatch.hex}"))
          swipeRefresh.setOnRefreshListener {
              webView.reload()
          }
        """.trimIndent()
      } else {
        ""
      }

    val swipeStop =
      if (config.pullToRefresh) {
        "swipeRefresh.isRefreshing = false"
      } else {
        ""
      }

    val fullscreenBlock =
      if (config.fullscreen) {
        """
          WindowCompat.setDecorFitsSystemWindows(window, false)
          WindowInsetsControllerCompat(window, window.decorView).apply {
              hide(WindowInsetsCompat.Type.statusBars())
              systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
          }
        """.trimIndent()
      } else {
        """
          WindowCompat.setDecorFitsSystemWindows(window, true)
        """.trimIndent()
      }

    val externalLinksLogic =
      if (config.allowExternalLinks) {
        """
          val targetHost = request.url.host?.lowercase()
          val baseHost = Uri.parse(START_URL).host?.lowercase()
          if (targetHost != null && baseHost != null && targetHost != baseHost && !targetHost.endsWith(".${'$'}baseHost")) {
              return try {
                  startActivity(Intent(Intent.ACTION_VIEW, request.url))
                  true
              } catch (_: Exception) {
                  false
              }
          }
        """.trimIndent()
      } else {
        ""
      }

    return """
      package ${config.identity.packageName}

      import android.annotation.SuppressLint
      import android.content.Intent
      import android.graphics.Bitmap
      import android.net.Uri
      import android.os.Bundle
      import android.view.View
      import android.webkit.ValueCallback
      import android.webkit.WebChromeClient
      import android.webkit.WebResourceError
      import android.webkit.WebResourceRequest
      import android.webkit.WebSettings
      import android.webkit.WebView
      import android.webkit.WebViewClient
      import android.widget.Button
      import android.widget.LinearLayout
      import android.widget.ProgressBar
      import androidx.activity.OnBackPressedCallback
      import androidx.activity.result.contract.ActivityResultContracts
      import androidx.appcompat.app.AppCompatActivity
      import androidx.core.view.WindowCompat
      import androidx.core.view.WindowInsetsCompat
      import androidx.core.view.WindowInsetsControllerCompat

      class MainActivity : AppCompatActivity() {

          private lateinit var webView: WebView
          private lateinit var progressBar: ProgressBar
          private lateinit var offlineLayout: LinearLayout
          private var fileCallback: ValueCallback<Array<Uri>>? = null

          private val filePickerLauncher = registerForActivityResult(
              ActivityResultContracts.OpenMultipleDocuments()
          ) { uris ->
              fileCallback?.onReceiveValue(if (uris.isEmpty()) null else uris.toTypedArray())
              fileCallback = null
          }

          @SuppressLint("SetJavaScriptEnabled")
          override fun onCreate(savedInstanceState: Bundle?) {
              super.onCreate(savedInstanceState)
              setContentView(R.layout.activity_main)

              $fullscreenBlock

              webView = findViewById(R.id.webView)
              progressBar = findViewById(R.id.progressBar)
              offlineLayout = findViewById(R.id.offlineLayout)
              val retryButton = findViewById<Button>(R.id.retryButton)

              $swipeInit

              webView.settings.apply {
                  javaScriptEnabled = true
                  domStorageEnabled = true
                  loadWithOverviewMode = true
                  useWideViewPort = true
                  builtInZoomControls = false
                  displayZoomControls = false
                  mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
              }

              webView.webChromeClient = object : WebChromeClient() {
                  override fun onProgressChanged(view: WebView?, newProgress: Int) {
                      progressBar.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
                      progressBar.progress = newProgress
                  }

                  override fun onShowFileChooser(
                      webView: WebView?,
                      callback: ValueCallback<Array<Uri>>?,
                      params: FileChooserParams?
                  ): Boolean {
                      fileCallback?.onReceiveValue(null)
                      fileCallback = callback
                      filePickerLauncher.launch(arrayOf("*/*"))
                      return true
                  }
              }

              webView.webViewClient = object : WebViewClient() {
                  override fun shouldOverrideUrlLoading(
                      view: WebView?,
                      request: WebResourceRequest?
                  ): Boolean {
                      val uri = request?.url ?: return false
                      val scheme = uri.scheme?.lowercase() ?: return false
                      if (scheme != "http" && scheme != "https") {
                          return try {
                              startActivity(Intent(Intent.ACTION_VIEW, uri))
                              true
                          } catch (_: Exception) {
                              true
                          }
                      }
                      $externalLinksLogic
                      return false
                  }

                  override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                      offlineLayout.visibility = View.GONE
                  }

                  override fun onPageFinished(view: WebView?, url: String?) {
                      $swipeStop
                  }

                  override fun onReceivedError(
                      view: WebView?,
                      request: WebResourceRequest?,
                      error: WebResourceError?
                  ) {
                      if (request?.isForMainFrame == true) {
                          $swipeStop
                          offlineLayout.visibility = View.VISIBLE
                      }
                  }
              }

              retryButton.setOnClickListener {
                  offlineLayout.visibility = View.GONE
                  webView.loadUrl(webView.url ?: START_URL)
              }

              onBackPressedDispatcher.addCallback(
                  this,
                  object : OnBackPressedCallback(true) {
                      override fun handleOnBackPressed() {
                          if (webView.canGoBack()) {
                              webView.goBack()
                          } else {
                              finish()
                          }
                      }
                  }
              )

              if (savedInstanceState != null) {
                  webView.restoreState(savedInstanceState)
              } else {
                  webView.loadUrl(START_URL)
              }
          }

          override fun onSaveInstanceState(outState: Bundle) {
              super.onSaveInstanceState(outState)
              webView.saveState(outState)
          }

          companion object {
              private const val START_URL = "$escapedUrl"
          }
      }
    """.trimIndent() + "\n"
  }

  fun githubActionsWorkflow(): String =
    """
      name: Build Android APK

      on:
        push:
          branches: [ main, master ]
        workflow_dispatch:

      jobs:
        build:
          runs-on: ubuntu-latest
          steps:
            - name: Checkout repository
              uses: actions/checkout@v4

            - name: Set up JDK 17
              uses: actions/setup-java@v4
              with:
                java-version: '17'
                distribution: 'temurin'

            - name: Setup Gradle
              uses: gradle/actions/setup-gradle@v4
              with:
                gradle-version: '8.11.1'

            - name: Build Debug APK
              run: gradle assembleDebug

            - name: Upload APK artifact
              uses: actions/upload-artifact@v4
              with:
                name: app-debug-apk
                path: app/build/outputs/apk/debug/app-debug.apk
    """.trimIndent() + "\n"

  fun guideFa(config: BuildConfigInput): String =
    """
      # راهنمای تبدیل پروژه «${config.appName}» به فایل APK

      این پروژه شامل کد کامل اندروید (Kotlin + WebView) با فونت وزیرمتن، آیکون اختصاصی و رنگ انتخابی شماست.

      ## مشخصات خروجی
      - **نام اپ:** ${config.appName}
      - **آدرس سایت:** ${config.siteUrl}
      - **شناسه بسته (Package ID):** `${config.identity.packageName}`
      - **شماره نسخه (Version Code):** `${config.identity.versionCode}`
      - **رنگ اصلی:** `${config.swatch.hex}`
      - **تمام‌صفحه:** ${if (config.fullscreen) "فعال" else "غیرفعال"}
      - **کشیدن برای تازه‌سازی:** ${if (config.pullToRefresh) "فعال" else "غیرفعال"}
      - **اجازهٔ لینک‌های خارجی:** ${if (config.allowExternalLinks) "فعال" else "غیرفعال"}
      - **جهت صفحه:** ${config.orientation.manifestValue}

      ## روش اول: ساخت با Android Studio
      1. فایل ZIP را از حالت فشرده خارج کنید.
      2. در Android Studio گزینهٔ **Open** را بزنید و پوشهٔ پروژه را باز کنید.
      3. صبر کنید Gradle همگام‌سازی شود.
      4. از منوی **Build** گزینهٔ **Build Bundle(s) / APK(s) > Build APK(s)** را انتخاب کنید.

      ## روش دوم: ساخت آنلاین با GitHub Actions (بدون نصب نرم‌افزار)
      1. یک مخزن (Repository) جدید در GitHub بسازید و تمام فایل‌های این پروژه (شامل پوشهٔ `.github`) را آپلود کنید.
      2. وارد تب **Actions** شوید و اجرای **Build Android APK** را ببینید.
      3. پس از پایان ساخت، فایل `app-debug.apk` را از بخش **Artifacts** دانلود و نصب کنید.
    """.trimIndent() + "\n"

  fun appConfigJson(config: BuildConfigInput): String =
    """
      {
        "appName": "${escapeKotlinString(config.appName)}",
        "siteUrl": "${escapeKotlinString(config.siteUrl)}",
        "packageName": "${config.identity.packageName}",
        "versionCode": ${config.identity.versionCode},
        "themeColor": "${config.swatch.hex}",
        "fullscreen": ${config.fullscreen},
        "pullToRefresh": ${config.pullToRefresh},
        "allowExternalLinks": ${config.allowExternalLinks},
        "orientation": "${config.orientation.manifestValue}",
        "font": "Vazirmatn"
      }
    """.trimIndent() + "\n"

  fun proguardRules(): String =
    """
      -keepattributes *Annotation*
      -keepclassmembers class * {
          @android.webkit.JavascriptInterface <methods>;
      }
    """.trimIndent() + "\n"
}
