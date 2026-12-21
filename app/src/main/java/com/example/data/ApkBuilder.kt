package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.util.Log
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Builds a real, installable, v2-signed Android APK file directly on-device
 * by patching the bundled WebView shell template APK with user branding and config.
 */
class ApkBuilder(private val context: Context) {
  private val keyManager = SigningKeyManager(context)

  suspend fun buildApk(
    config: BuildConfigInput,
    customIconBitmap: Bitmap?,
    cropZoom: Float = 1f,
    onProgress: suspend (progress: Float, stepRes: Int) -> Unit,
  ): BuildArtifact =
    withContext(Dispatchers.IO) {
      onProgress(0.18f, R.string.build_step_prepare)
      delay(180)

      val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
      // Clear stale temporary exports to keep cache lean
      exportDir.listFiles()?.filter { it.isFile }?.forEach { it.delete() }

      val slug = config.identity.packageName.substringAfterLast('.').ifEmpty { "webapp" }
      val fileName = "app.site.$slug.apk"
      val outFile = File(exportDir, fileName)

      onProgress(0.42f, R.string.build_step_icons)
      val iconMaster =
        if (customIconBitmap != null) {
          centerCropSquare(customIconBitmap, 512, cropZoom)
        } else {
          renderDefaultIconBitmap(config.appName, config.swatch.hex, 512)
        }

      val densityIcons = HashMap<String, ByteArray>()
      val densities = listOf("mdpi" to 48, "hdpi" to 72, "xhdpi" to 96, "xxhdpi" to 144, "xxxhdpi" to 192)
      for ((bucket, px) in densities) {
        val sq = Bitmap.createScaledBitmap(iconMaster, px, px, true)
        val rd = cropCircle(sq)
        densityIcons["res/mipmap-$bucket-v4/ic_launcher.png"] = bitmapToPngBytes(sq)
        densityIcons["res/mipmap-$bucket-v4/ic_launcher_round.png"] = bitmapToPngBytes(rd)
        if (sq !== iconMaster) sq.recycle()
        rd.recycle()
      }
      if (customIconBitmap == null) {
        iconMaster.recycle()
      }

      onProgress(0.68f, R.string.build_step_code)
      val orientationInt =
        when (config.orientation) {
          ScreenOrientation.PORTRAIT -> 1
          ScreenOrientation.LANDSCAPE -> 0
          ScreenOrientation.AUTO -> -1
        }
      val siteConfigJson = buildSiteConfigJson(config).toByteArray(Charsets.UTF_8)
      val apkEntries = ArrayList<ApkV2Signer.Entry>()

      context.assets.open("template_shell.apk").use { raw ->
        ZipInputStream(raw).use { zin ->
          var entry = zin.nextEntry
          while (entry != null) {
            val name = entry.name
            val rawBytes = zin.readBytes()
            val mapped =
              when {
                name == "AndroidManifest.xml" -> {
                  val patched =
                    AxmlPatcher.patchManifest(
                      axmlBytes = rawBytes,
                      newPackageName = config.identity.packageName,
                      newAppLabel = config.appName,
                      versionCode = config.identity.versionCode,
                      screenOrientation = orientationInt,
                    )
                  ApkV2Signer.Entry(name = name, data = patched, stored = false)
                }
                name == "assets/site_config.json" -> {
                  ApkV2Signer.Entry(name = name, data = siteConfigJson, stored = false)
                }
                name in densityIcons -> {
                  ApkV2Signer.Entry(name = name, data = densityIcons.getValue(name), stored = true)
                }
                name == "resources.arsc" -> {
                  ApkV2Signer.Entry(name = name, data = rawBytes, stored = true)
                }
                else -> {
                  ApkV2Signer.Entry(name = name, data = rawBytes, stored = false)
                }
              }
            apkEntries.add(mapped)
            zin.closeEntry()
            entry = zin.nextEntry
          }
        }
      }

      onProgress(0.88f, R.string.build_step_sign)
      val identity = keyManager.getOrCreateSigningIdentity()
      val signedApkBytes = ApkV2Signer.buildAndSignApk(apkEntries, identity)
      outFile.writeBytes(signedApkBytes)

      onProgress(1f, R.string.build_ready_format)
      delay(140)

      BuildArtifact(
        fileName = fileName,
        absolutePath = outFile.absolutePath,
        sizeBytes = outFile.length(),
        packageName = config.identity.packageName,
        versionCode = config.identity.versionCode,
      )
    }

  fun decodePickedIcon(uri: Uri): Bitmap? =
    try {
      context.contentResolver.openInputStream(uri)?.use { stream ->
        val raw = BitmapFactory.decodeStream(stream) ?: return null
        val cropped = centerCropSquare(raw, 512)
        if (cropped !== raw) raw.recycle()
        cropped
      }
    } catch (e: Exception) {
      Log.w(TAG, "Failed to decode picked icon", e)
      null
    }

  private fun buildSiteConfigJson(config: BuildConfigInput): String =
    buildString {
      append('{')
      append("\"url\":\"").append(jsonEscape(config.siteUrl)).append("\",")
      append("\"appName\":\"").append(jsonEscape(config.appName)).append("\",")
      append("\"themeColor\":\"").append(config.swatch.hex).append("\",")
      append("\"fullscreen\":").append(config.fullscreen).append(',')
      append("\"pullToRefresh\":").append(config.pullToRefresh).append(',')
      append("\"allowExternalLinks\":").append(config.allowExternalLinks).append(',')
      append("\"orientation\":\"").append(config.orientation.manifestValue).append("\"")
      append('}')
    }

  private fun jsonEscape(value: String): String =
    buildString(value.length) {
      value.forEach { ch ->
        when (ch) {
          '\\' -> append("\\\\")
          '"' -> append("\\\"")
          '\n' -> append("\\n")
          '\r' -> append("\\r")
          '\t' -> append("\\t")
          else -> append(ch)
        }
      }
    }

  private fun renderDefaultIconBitmap(appName: String, hexColor: String, sizePx: Int): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    val bgPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor(hexColor)
        style = Paint.Style.FILL
      }
    canvas.drawRect(RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), bgPaint)

    val letter = firstDisplayLetter(appName)
    val typeface =
      ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT_BOLD
    val textPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = sizePx * 0.48f
        textAlign = Paint.Align.CENTER
        this.typeface = Typeface.create(typeface, Typeface.BOLD)
      }
    val bounds = Rect()
    textPaint.getTextBounds(letter, 0, letter.length, bounds)
    canvas.drawText(letter, sizePx / 2f, sizePx / 2f - bounds.exactCenterY(), textPaint)
    return bmp
  }

  private fun centerCropSquare(source: Bitmap, targetSize: Int, zoom: Float = 1f): Bitmap {
    val safeZoom = zoom.coerceIn(1f, 2.5f)
    val baseSide = minOf(source.width, source.height)
    val side = (baseSide / safeZoom).toInt().coerceAtLeast(1)
    val x = ((source.width - side) / 2).coerceAtLeast(0)
    val y = ((source.height - side) / 2).coerceAtLeast(0)
    val square =
      if (source.width == side && source.height == side && x == 0 && y == 0) {
        source
      } else {
        Bitmap.createBitmap(source, x, y, side, side)
      }
    val scaled = Bitmap.createScaledBitmap(square, targetSize, targetSize, true)
    if (square !== source && square !== scaled) square.recycle()
    return scaled
  }

  private fun cropCircle(source: Bitmap): Bitmap {
    val size = minOf(source.width, source.height)
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val path = Path().apply { addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW) }
    canvas.clipPath(path)
    canvas.drawBitmap(source, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    return out
  }

  private fun bitmapToPngBytes(bitmap: Bitmap): ByteArray {
    val out = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    return out.toByteArray()
  }

  companion object {
    private const val TAG = "ApkBuilder"

    fun firstDisplayLetter(appName: String): String {
      val trimmed = appName.trim()
      if (trimmed.isEmpty()) return "ا"
      val firstCodePoint = trimmed.codePointAt(0)
      val firstChar = String(Character.toChars(firstCodePoint))
      return firstChar.uppercase(Locale.getDefault())
    }
  }
}
