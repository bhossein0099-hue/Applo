package com.example.data

import android.content.Context
import java.io.ByteArrayOutputStream
import java.io.File
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class SigningIdentity(
  val privateKey: PrivateKey,
  val publicKey: PublicKey,
  val certificateDer: ByteArray,
)

/**
 * Generates and persists a private RSA-2048 signing identity in internal app storage
 * so every APK exported by the user shares the same signature and supports seamless updates.
 */
class SigningKeyManager(private val context: Context) {

  fun getOrCreateSigningIdentity(): SigningIdentity {
    val dir = File(context.filesDir, "signing").apply { mkdirs() }
    val privFile = File(dir, "signer.pk8")
    val pubFile = File(dir, "signer.pub")
    val certFile = File(dir, "signer.der")

    if (privFile.exists() && pubFile.exists() && certFile.exists()) {
      return try {
        val kf = KeyFactory.getInstance("RSA")
        val priv = kf.generatePrivate(PKCS8EncodedKeySpec(privFile.readBytes()))
        val pub = kf.generatePublic(X509EncodedKeySpec(pubFile.readBytes()))
        val cert = certFile.readBytes()
        SigningIdentity(priv, pub, cert)
      } catch (_: Exception) {
        generateAndSave(privFile, pubFile, certFile)
      }
    }

    return generateAndSave(privFile, pubFile, certFile)
  }

  private fun generateAndSave(
    privFile: File,
    pubFile: File,
    certFile: File,
  ): SigningIdentity {
    val kpg = KeyPairGenerator.getInstance("RSA")
    kpg.initialize(2048, SecureRandom())
    val pair = kpg.generateKeyPair()
    val certDer = SelfSignedCertBuilder.buildRsaSha256Cert(pair.private, pair.public, "SiteToApp")

    privFile.writeBytes(pair.private.encoded)
    pubFile.writeBytes(pair.public.encoded)
    certFile.writeBytes(certDer)
    return SigningIdentity(pair.private, pair.public, certDer)
  }
}

/**
 * Pure-Kotlin ASN.1 DER X.509 v3 self-signed certificate builder (zero external dependencies).
 */
internal object SelfSignedCertBuilder {
  // OID 1.2.840.113549.1.1.11 (sha256WithRSAEncryption)
  private val OID_SHA256_WITH_RSA =
    byteArrayOf(
      0x06, 0x09, 0x2A, 0x86.toByte(), 0x48, 0x86.toByte(), 0xF7.toByte(), 0x0D, 0x01, 0x01, 0x0B,
    )
  // OID 2.5.4.3 (commonName)
  private val OID_COMMON_NAME = byteArrayOf(0x06, 0x03, 0x55, 0x04, 0x03)

  fun buildRsaSha256Cert(
    privateKey: PrivateKey,
    publicKey: PublicKey,
    commonName: String,
  ): ByteArray {
    val algId = seq(OID_SHA256_WITH_RSA, byteArrayOf(0x05, 0x00))
    val serialBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
    serialBytes[0] = (serialBytes[0].toInt() and 0x7F).toByte()
    if (serialBytes[0].toInt() == 0) serialBytes[0] = 0x01
    val serial = der(0x02, serialBytes)

    val version = der(0xA0, der(0x02, byteArrayOf(0x02))) // v3
    val name = seq(der(0x31, seq(OID_COMMON_NAME, der(0x0C, commonName.toByteArray(Charsets.UTF_8)))))

    val now = System.currentTimeMillis() - 86_400_000L // 1 day back for clock skew tolerance
    val expiry = now + 25L * 365L * 86_400_000L
    val validity = seq(asn1Time(now), asn1Time(expiry))

    val spki = publicKey.encoded
    val tbsCert = seq(version, serial, algId, name, validity, name, spki)

    val signer = Signature.getInstance("SHA256withRSA")
    signer.initSign(privateKey)
    signer.update(tbsCert)
    val sigValue = signer.sign()
    val sigBitString = der(0x03, byteArrayOf(0x00) + sigValue)

    return seq(tbsCert, algId, sigBitString)
  }

  private fun asn1Time(timeMillis: Long): ByteArray {
    val fmt = SimpleDateFormat("yyyyMMddHHmmss'Z'", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }
    return der(0x18, fmt.format(Date(timeMillis)).toByteArray(Charsets.US_ASCII))
  }

  private fun seq(vararg parts: ByteArray): ByteArray {
    val out = ByteArrayOutputStream()
    parts.forEach { out.write(it) }
    return der(0x30, out.toByteArray())
  }

  private fun der(tag: Int, content: ByteArray): ByteArray {
    val out = ByteArrayOutputStream()
    out.write(tag)
    val len = content.size
    when {
      len < 0x80 -> out.write(len)
      len <= 0xFF -> {
        out.write(0x81)
        out.write(len)
      }
      len <= 0xFFFF -> {
        out.write(0x82)
        out.write((len ushr 8) and 0xFF)
        out.write(len and 0xFF)
      }
      else -> {
        val lenBytes = BigInteger.valueOf(len.toLong()).toByteArray()
        val trimmed = if (lenBytes[0].toInt() == 0) lenBytes.copyOfRange(1, lenBytes.size) else lenBytes
        out.write(0x80 or trimmed.size)
        out.write(trimmed)
      }
    }
    out.write(content)
    return out.toByteArray()
  }
}
