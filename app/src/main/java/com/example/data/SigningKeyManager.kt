package com.example.data

import android.content.Context
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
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
 * with an RFC 5280 compliant X.509 v3 self-signed certificate so every exported APK
 * verifies cleanly under both APK Signature Scheme v2 and v3 and supports updates.
 */
class SigningKeyManager(private val context: Context) {

  fun getOrCreateSigningIdentity(): SigningIdentity {
    val dir = File(context.filesDir, "signing").apply { mkdirs() }
    val privFile = File(dir, "signer.pk8")
    val pubFile = File(dir, "signer.pub")
    val certFile = File(dir, "signer_rfc5280.der")

    if (privFile.exists() && pubFile.exists()) {
      try {
        val kf = KeyFactory.getInstance("RSA")
        val priv = kf.generatePrivate(PKCS8EncodedKeySpec(privFile.readBytes()))
        val pub = kf.generatePublic(X509EncodedKeySpec(pubFile.readBytes()))
        val certBytes =
          if (certFile.exists()) {
            certFile.readBytes().also { validateX509(it) }
          } else {
            // Re-issue RFC 5280 compliant cert using the exact same RSA keypair to preserve update compatibility
            SelfSignedCertBuilder.buildRsaSha256Cert(priv, pub, "SiteToApp").also {
              validateX509(it)
              certFile.writeBytes(it)
            }
          }
        return SigningIdentity(priv, pub, certBytes)
      } catch (_: Exception) {
        return generateAndSave(privFile, pubFile, certFile)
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
    validateX509(certDer)

    privFile.writeBytes(pair.private.encoded)
    pubFile.writeBytes(pair.public.encoded)
    certFile.writeBytes(certDer)
    return SigningIdentity(pair.private, pair.public, certDer)
  }

  private fun validateX509(der: ByteArray) {
    CertificateFactory.getInstance("X.509").generateCertificate(ByteArrayInputStream(der))
  }
}

/**
 * Pure-Kotlin RFC 5280 compliant ASN.1 DER X.509 v3 self-signed certificate builder.
 * Uses UTCTime (0x17) for dates before 2050 and includes BasicConstraints, KeyUsage,
 * and SubjectKeyIdentifier extensions.
 */
internal object SelfSignedCertBuilder {
  // 1.2.840.113549.1.1.11 (sha256WithRSAEncryption)
  private val OID_SHA256_WITH_RSA =
    byteArrayOf(0x06, 0x09, 0x2A, 0x86.toByte(), 0x48, 0x86.toByte(), 0xF7.toByte(), 0x0D, 0x01, 0x01, 0x0B)
  // 2.5.4.3 (commonName)
  private val OID_COMMON_NAME = byteArrayOf(0x06, 0x03, 0x55, 0x04, 0x03)
  // 2.5.4.10 (organizationName)
  private val OID_ORG_NAME = byteArrayOf(0x06, 0x03, 0x55, 0x04, 0x0A)
  // 2.5.29.19 (basicConstraints)
  private val OID_BASIC_CONSTRAINTS = byteArrayOf(0x06, 0x03, 0x55, 0x1D, 0x13)
  // 2.5.29.15 (keyUsage)
  private val OID_KEY_USAGE = byteArrayOf(0x06, 0x03, 0x55, 0x1D, 0x0F)
  // 2.5.29.14 (subjectKeyIdentifier)
  private val OID_SKI = byteArrayOf(0x06, 0x03, 0x55, 0x1D, 0x0E)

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
    val name =
      seq(
        der(0x31, seq(OID_COMMON_NAME, der(0x0C, commonName.toByteArray(Charsets.UTF_8)))),
        der(0x31, seq(OID_ORG_NAME, der(0x0C, commonName.toByteArray(Charsets.UTF_8)))),
      )

    // 1 day back for clock skew, 20 years forward (strictly before 2050 -> valid UTCTime)
    val now = System.currentTimeMillis() - 86_400_000L
    val expiry = now + 20L * 365L * 86_400_000L
    val validity = seq(asn1UtcTime(now), asn1UtcTime(expiry))

    val spki = publicKey.encoded

    // X.509 v3 Extensions
    val basicConstraints = seq(OID_BASIC_CONSTRAINTS, der(0x04, seq())) // cA = false
    val keyUsage =
      seq(
        OID_KEY_USAGE,
        der(0x01, byteArrayOf(0xFF.toByte())), // critical = true
        der(0x04, der(0x03, byteArrayOf(0x07, 0x80.toByte()))), // digitalSignature (bit 0)
      )
    val skiHash = MessageDigest.getInstance("SHA-1").digest(spki)
    val ski = seq(OID_SKI, der(0x04, der(0x04, skiHash)))
    val extensions = der(0xA3, seq(basicConstraints, keyUsage, ski))

    val tbsCert = seq(version, serial, algId, name, validity, name, spki, extensions)

    val signer = Signature.getInstance("SHA256withRSA")
    signer.initSign(privateKey)
    signer.update(tbsCert)
    val sigValue = signer.sign()
    val sigBitString = der(0x03, byteArrayOf(0x00) + sigValue)

    return seq(tbsCert, algId, sigBitString)
  }

  private fun asn1UtcTime(timeMillis: Long): ByteArray {
    val fmt = SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }
    return der(0x17, fmt.format(Date(timeMillis)).toByteArray(Charsets.US_ASCII))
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
