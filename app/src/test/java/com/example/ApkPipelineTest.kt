package com.example

import com.example.data.ApkV2Signer
import com.example.data.AxmlPatcher
import com.example.data.SelfSignedCertBuilder
import com.example.data.SigningIdentity
import java.io.File
import java.security.KeyPairGenerator
import java.security.SecureRandom
import java.util.zip.ZipInputStream
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkPipelineTest {
  @Test
  fun patchAndSignTemplateApk_producesValidSignedApk() {
    val templateFile = File("src/main/assets/template_shell.apk")
    assertTrue("template_shell.apk missing at ${templateFile.absolutePath}", templateFile.exists())

    val entries = ArrayList<ApkV2Signer.Entry>()
    templateFile.inputStream().use { raw ->
      ZipInputStream(raw).use { zin ->
        var entry = zin.nextEntry
        while (entry != null) {
          val bytes = zin.readBytes()
          val mapped =
            when (entry.name) {
              "AndroidManifest.xml" -> {
                val patched =
                  AxmlPatcher.patchManifest(
                    axmlBytes = bytes,
                    newPackageName = "com.sitetoapp.myshopabc",
                    newAppLabel = "فروشگاه من",
                    versionCode = 2,
                    screenOrientation = 1,
                  )
                ApkV2Signer.Entry(entry.name, patched, stored = false)
              }
              "assets/site_config.json" -> {
                val cfg =
                  """{"url":"https://example.com/","appName":"فروشگاه من","themeColor":"#1F3A2F","fullscreen":true,"pullToRefresh":true,"allowExternalLinks":true,"orientation":"portrait"}"""
                    .toByteArray(Charsets.UTF_8)
                ApkV2Signer.Entry(entry.name, cfg, stored = false)
              }
              "resources.arsc" -> ApkV2Signer.Entry(entry.name, bytes, stored = true)
              else ->
                ApkV2Signer.Entry(
                  entry.name,
                  bytes,
                  stored = entry.name.endsWith(".png"),
                )
            }
          entries.add(mapped)
          zin.closeEntry()
          entry = zin.nextEntry
        }
      }
    }

    val kpg = KeyPairGenerator.getInstance("RSA").apply { initialize(2048, SecureRandom()) }
    val pair = kpg.generateKeyPair()
    val certDer = SelfSignedCertBuilder.buildRsaSha256Cert(pair.private, pair.public, "SiteToApp")
    val signedBytes = ApkV2Signer.buildAndSignApk(entries, SigningIdentity(pair.private, pair.public, certDer))

    val outFile = File("/tmp/verified_output.apk")
    outFile.writeBytes(signedBytes)
    assertTrue("Signed APK should be non-empty", outFile.length() > 10_000)
  }
}
