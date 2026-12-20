package com.example.data

import android.content.Context
import android.graphics.Bitmap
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
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class AndroidProjectZipGenerator(private val context: Context) {

  suspend fun generateProjectZip(
    config: BuildConfigInput,
    customIconBitmap: Bitmap?,
    onProgress: suspend (progress: Float, stepRes: Int) -> Unit,
  ): BuildArtifact =
    withContext(Dispatchers.IO) {
      onProgress(0.18f, R.string.build_step_prepare)
      delay(220)

      val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
      // Clear stale temporary exports to keep cache lean
      exportDir.listFiles()?.filter { it.isFile && it.name.endsWith(".zip") }?.forEach { it.delete() }

      val slug =
        config.identity.packageName.substringAfterLast('.').ifEmpty { "webapp" }
      val fileName = "${slug}-v${config.identity.versionCode}-android-project.zip"
      val outFile = File(exportDir, fileName)
      val pkgPath = config.identity.packageName.replace('.', '/')
      val rootFolder = "$slug-android-app/"

      onProgress(0.45f, R.string.build_step_icons)
      val iconMaster =
        if (customIconBitmap != null) {
          centerCropSquare(customIconBitmap, 512)
        } else {
          renderDefaultIconBitmap(config.appName, config.swatch.hex, 512)
        }
      val emblemBytes = bitmapToPngBytes(centerCropSquare(iconMaster, 384))
      delay(220)

      onProgress(0.72f, R.string.build_step_code)
      val fontBytes = readBundledVazirmatnFont()
      delay(180)

      onProgress(0.88f, R.string.build_step_zip)
      ZipOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { zip ->
        // Root project config
        zip.putText("${rootFolder}settings.gradle.kts", AndroidProjectTemplates.settingsGradle(config.appName))
        zip.putText("${rootFolder}build.gradle.kts", AndroidProjectTemplates.rootBuildGradle())
        zip.putText("${rootFolder}gradle.properties", AndroidProjectTemplates.gradleProperties())
        zip.putText("${rootFolder}app/build.gradle.kts", AndroidProjectTemplates.appBuildGradle(config))
        zip.putText("${rootFolder}app/proguard-rules.pro", AndroidProjectTemplates.proguardRules())
        zip.putText("${rootFolder}app-config.json", AndroidProjectTemplates.appConfigJson(config))
        zip.putText("${rootFolder}GUIDE_FA.md", AndroidProjectTemplates.guideFa(config))
        zip.putText("${rootFolder}README.md", AndroidProjectTemplates.guideFa(config))
        zip.putText(
          "${rootFolder}.github/workflows/build-apk.yml",
          AndroidProjectTemplates.githubActionsWorkflow(),
        )

        // Manifest, source & resources
        zip.putText(
          "${rootFolder}app/src/main/AndroidManifest.xml",
          AndroidProjectTemplates.androidManifest(config),
        )
        zip.putText(
          "${rootFolder}app/src/main/java/$pkgPath/MainActivity.kt",
          AndroidProjectTemplates.mainActivityKotlin(config),
        )
        zip.putText(
          "${rootFolder}app/src/main/res/layout/activity_main.xml",
          AndroidProjectTemplates.layoutActivityMainXml(config),
        )
        zip.putText(
          "${rootFolder}app/src/main/res/values/strings.xml",
          AndroidProjectTemplates.stringsXml(config),
        )
        zip.putText(
          "${rootFolder}app/src/main/res/values/colors.xml",
          AndroidProjectTemplates.colorsXml(config),
        )
        zip.putText(
          "${rootFolder}app/src/main/res/values/themes.xml",
          AndroidProjectTemplates.themesXml(config),
        )

        // Bundled Vazirmatn font
        if (fontBytes != null) {
          zip.putBytes("${rootFolder}app/src/main/res/font/vazirmatn.ttf", fontBytes)
        }

        // Adaptive launcher icon XML & emblem
        zip.putText(
          "${rootFolder}app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml",
          AndroidProjectTemplates.adaptiveLauncherXml(),
        )
        zip.putText(
          "${rootFolder}app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml",
          AndroidProjectTemplates.adaptiveLauncherXml(),
        )
        zip.putText(
          "${rootFolder}app/src/main/res/drawable/ic_launcher_background.xml",
          AndroidProjectTemplates.launcherBackgroundXml(config.swatch.hex),
        )
        zip.putText(
          "${rootFolder}app/src/main/res/drawable/ic_launcher_foreground.xml",
          AndroidProjectTemplates.launcherForegroundXml(),
        )
        zip.putBytes(
          "${rootFolder}app/src/main/res/drawable/ic_launcher_emblem.png",
          emblemBytes,
        )

        // Raster mipmap densities (square + circular round)
        val densities = listOf("mdpi" to 48, "hdpi" to 72, "xhdpi" to 96, "xxhdpi" to 144, "xxxhdpi" to 192)
        for ((bucket, px) in densities) {
          val scaledSquare = Bitmap.createScaledBitmap(iconMaster, px, px, true)
          val scaledRound = cropCircle(scaledSquare)
          zip.putBytes(
            "${rootFolder}app/src/main/res/mipmap-$bucket/ic_launcher.png",
            bitmapToPngBytes(scaledSquare),
          )
          zip.putBytes(
            "${rootFolder}app/src/main/res/mipmap-$bucket/ic_launcher_round.png",
            bitmapToPngBytes(scaledRound),
          )
          if (scaledSquare !== iconMaster) scaledSquare.recycle()
          scaledRound.recycle()
        }
      }

      if (customIconBitmap == null) {
        iconMaster.recycle()
      }

      onProgress(1f, R.string.build_ready_format)
      delay(150)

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
        val raw = android.graphics.BitmapFactory.decodeStream(stream) ?: return null
        val cropped = centerCropSquare(raw, 512)
        if (cropped !== raw) raw.recycle()
        cropped
      }
    } catch (e: Exception) {
      Log.w(TAG, "Failed to decode picked icon", e)
      null
    }

  private fun readBundledVazirmatnFont(): ByteArray? =
    try {
      context.resources.openRawResource(R.font.vazirmatn).use { it.readBytes() }
    } catch (e: Exception) {
      Log.w(TAG, "Could not copy bundled Vazirmatn font", e)
      null
    }

  private fun renderDefaultIconBitmap(appName: String, hexColor: String, sizePx: Int): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    val bgPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor(hexColor)
        style = Paint.Style.FILL
      }
    val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
    canvas.drawRoundRect(rect, sizePx * 0.24f, sizePx * 0.24f, bgPaint)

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
    val centerX = sizePx / 2f
    val baseline = sizePx / 2f - bounds.exactCenterY()
    canvas.drawText(letter, centerX, baseline, textPaint)
    return bmp
  }

  private fun centerCropSquare(source: Bitmap, targetSize: Int): Bitmap {
    val side = minOf(source.width, source.height)
    val x = (source.width - side) / 2
    val y = (source.height - side) / 2
    val square =
      if (source.width == side && source.height == side) {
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
    val path =
      Path().apply {
        addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW)
      }
    canvas.clipPath(path)
    canvas.drawBitmap(source, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    return out
  }

  private fun bitmapToPngBytes(bitmap: Bitmap): ByteArray {
    val out = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    return out.toByteArray()
  }

  private fun ZipOutputStream.putText(entryName: String, content: String) {
    putBytes(entryName, content.toByteArray(Charsets.UTF_8))
  }

  private fun ZipOutputStream.putBytes(entryName: String, bytes: ByteArray) {
    putNextEntry(ZipEntry(entryName))
    write(bytes)
    closeEntry()
  }

  companion object {
    private const val TAG = "ProjectZipGenerator"

    fun firstDisplayLetter(appName: String): String {
      val trimmed = appName.trim()
      if (trimmed.isEmpty()) return "ا"
      val firstCodePoint = trimmed.codePointAt(0)
      val firstChar = String(Character.toChars(firstCodePoint))
      return firstChar.uppercase(Locale.getDefault())
    }
  }
}
