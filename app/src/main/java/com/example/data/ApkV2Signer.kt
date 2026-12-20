package com.example.data

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.security.Signature
import java.util.zip.CRC32
import java.util.zip.Deflater

/**
 * Aligned APK ZIP builder + pure-Kotlin APK Signature Scheme v2 & v3 signer (AOSP spec).
 * Guarantees 4-byte alignment for uncompressed entries (required for resources.arsc on Android 11+)
 * and signs with BOTH v2 (Android 7+) and v3 (Android 9+) schemes verified by apksigner.
 */
object ApkV2Signer {
  private const val CHUNK_SIZE_BYTES = 1024 * 1024 // 1 MiB
  private const val SIG_RSA_PKCS1_V15_SHA256 = 0x0103
  private const val APK_SIG_SCHEME_V2_BLOCK_ID = 0x7109871a
  private const val APK_SIG_SCHEME_V3_BLOCK_ID = 0xf05368c0.toInt()
  private const val V3_MIN_SDK = 28
  private const val V3_MAX_SDK = Int.MAX_VALUE
  private val APK_SIG_BLOCK_MAGIC = "APK Sig Block 42".toByteArray(Charsets.US_ASCII)

  data class Entry(
    val name: String,
    val data: ByteArray,
    val stored: Boolean,
  )

  fun buildAndSignApk(
    entries: List<Entry>,
    identity: SigningIdentity,
  ): ByteArray {
    // 1. Write ZIP local entries (with 4-byte alignment for STORED entries)
    val section1 = ByteArrayOutputStream()
    val cdEntries = ArrayList<CdRecord>(entries.size)

    for (entry in entries) {
      val nameBytes = entry.name.toByteArray(Charsets.UTF_8)
      val crc = CRC32().apply { update(entry.data) }.value
      val compressedData = if (entry.stored) entry.data else deflateRaw(entry.data)
      val method = if (entry.stored) 0 else 8
      val localOffset = section1.size()

      val headerBaseLen = 30 + nameBytes.size
      val extraLen =
        if (entry.stored) {
          val rem = (localOffset + headerBaseLen) % 4
          if (rem == 0) 0 else 4 - rem
        } else {
          0
        }

      val lfh = ByteBuffer.allocate(30).order(ByteOrder.LITTLE_ENDIAN)
      lfh.putInt(0x04034b50)
      lfh.putShort(20)
      lfh.putShort(0)
      lfh.putShort(method.toShort())
      lfh.putShort(0)
      lfh.putShort(0x5421)
      lfh.putInt(crc.toInt())
      lfh.putInt(compressedData.size)
      lfh.putInt(entry.data.size)
      lfh.putShort(nameBytes.size.toShort())
      lfh.putShort(extraLen.toShort())

      section1.write(lfh.array())
      section1.write(nameBytes)
      if (extraLen > 0) section1.write(ByteArray(extraLen))
      section1.write(compressedData)

      cdEntries.add(
        CdRecord(
          nameBytes = nameBytes,
          method = method,
          crc = crc,
          compressedSize = compressedData.size,
          uncompressedSize = entry.data.size,
          localHeaderOffset = localOffset,
        )
      )
    }

    val section1Bytes = section1.toByteArray()
    val cdOffset = section1Bytes.size

    // 2. Write Central Directory
    val cdOut = ByteArrayOutputStream()
    for (rec in cdEntries) {
      val cdfh = ByteBuffer.allocate(46).order(ByteOrder.LITTLE_ENDIAN)
      cdfh.putInt(0x02014b50)
      cdfh.putShort(20)
      cdfh.putShort(20)
      cdfh.putShort(0)
      cdfh.putShort(rec.method.toShort())
      cdfh.putShort(0)
      cdfh.putShort(0x5421)
      cdfh.putInt(rec.crc.toInt())
      cdfh.putInt(rec.compressedSize)
      cdfh.putInt(rec.uncompressedSize)
      cdfh.putShort(rec.nameBytes.size.toShort())
      cdfh.putShort(0)
      cdfh.putShort(0)
      cdfh.putShort(0)
      cdfh.putShort(0)
      cdfh.putInt(0)
      cdfh.putInt(rec.localHeaderOffset)
      cdOut.write(cdfh.array())
      cdOut.write(rec.nameBytes)
    }
    val cdBytes = cdOut.toByteArray()

    // 3. Build EOCD pointing cdOffset to APK Signing Block start for digest computation
    val eocdForDigest = buildEocd(cdEntries.size, cdBytes.size, cdOffset)

    // 4. Compute shared APK v2/v3 chunked SHA-256 content digest
    val rootDigest = computeChunkedSha256(listOf(section1Bytes, cdBytes, eocdForDigest))
    val digestPair = lengthPrefixed(u32Le(SIG_RSA_PKCS1_V15_SHA256) + lengthPrefixed(rootDigest))
    val digestsSeq = lengthPrefixed(digestPair)
    val certsSeq = lengthPrefixed(lengthPrefixed(identity.certificateDer))
    val pubKeySpki = identity.publicKey.encoded

    // 5. Build APK Signature Scheme v2 value
    val v2SignedData = digestsSeq + certsSeq + lengthPrefixed(ByteArray(0))
    val v2Signature = signRsaSha256(v2SignedData, identity)
    val v2SignaturesSeq = lengthPrefixed(lengthPrefixed(u32Le(SIG_RSA_PKCS1_V15_SHA256) + lengthPrefixed(v2Signature)))
    val v2Signer = lengthPrefixed(v2SignedData) + v2SignaturesSeq + lengthPrefixed(pubKeySpki)
    val v2Value = lengthPrefixed(lengthPrefixed(v2Signer))

    // 6. Build APK Signature Scheme v3 value
    val v3SignedData =
      digestsSeq +
        certsSeq +
        u32Le(V3_MIN_SDK) +
        u32Le(V3_MAX_SDK) +
        lengthPrefixed(ByteArray(0))
    val v3Signature = signRsaSha256(v3SignedData, identity)
    val v3SignaturesSeq = lengthPrefixed(lengthPrefixed(u32Le(SIG_RSA_PKCS1_V15_SHA256) + lengthPrefixed(v3Signature)))
    val v3Signer =
      lengthPrefixed(v3SignedData) +
        u32Le(V3_MIN_SDK) +
        u32Le(V3_MAX_SDK) +
        v3SignaturesSeq +
        lengthPrefixed(pubKeySpki)
    val v3Value = lengthPrefixed(lengthPrefixed(v3Signer))

    // 7. Wrap both v2 and v3 pairs into APK Signing Block
    val v2Pair = idValuePair(APK_SIG_SCHEME_V2_BLOCK_ID, v2Value)
    val v3Pair = idValuePair(APK_SIG_SCHEME_V3_BLOCK_ID, v3Value)
    val pairsBytes = v2Pair + v3Pair
    val blockSizeField = pairsBytes.size.toLong() + 8L + APK_SIG_BLOCK_MAGIC.size.toLong()

    val signingBlock = ByteBuffer.allocate((8L + blockSizeField).toInt()).order(ByteOrder.LITTLE_ENDIAN)
    signingBlock.putLong(blockSizeField)
    signingBlock.put(pairsBytes)
    signingBlock.putLong(blockSizeField)
    signingBlock.put(APK_SIG_BLOCK_MAGIC)
    val signingBlockBytes = signingBlock.array()

    // 8. Final EOCD with shifted cdOffset
    val finalEocd = buildEocd(cdEntries.size, cdBytes.size, cdOffset + signingBlockBytes.size)

    val finalOut =
      ByteArrayOutputStream(
        section1Bytes.size + signingBlockBytes.size + cdBytes.size + finalEocd.size
      )
    finalOut.write(section1Bytes)
    finalOut.write(signingBlockBytes)
    finalOut.write(cdBytes)
    finalOut.write(finalEocd)
    return finalOut.toByteArray()
  }

  private fun idValuePair(id: Int, value: ByteArray): ByteArray {
    val pairLen = 4L + value.size.toLong()
    val buf = ByteBuffer.allocate(8 + 4 + value.size).order(ByteOrder.LITTLE_ENDIAN)
    buf.putLong(pairLen)
    buf.putInt(id)
    buf.put(value)
    return buf.array()
  }

  private fun signRsaSha256(data: ByteArray, identity: SigningIdentity): ByteArray {
    val sig = Signature.getInstance("SHA256withRSA")
    sig.initSign(identity.privateKey)
    sig.update(data)
    return sig.sign()
  }

  private fun computeChunkedSha256(sections: List<ByteArray>): ByteArray {
    val chunkDigests = ArrayList<ByteArray>()
    val md = MessageDigest.getInstance("SHA-256")
    val header = ByteArray(5)

    for (section in sections) {
      var offset = 0
      while (offset < section.size) {
        val len = minOf(CHUNK_SIZE_BYTES, section.size - offset)
        header[0] = 0xa5.toByte()
        writeU32Le(header, 1, len)
        md.reset()
        md.update(header)
        md.update(section, offset, len)
        chunkDigests.add(md.digest())
        offset += len
      }
    }

    md.reset()
    header[0] = 0x5a.toByte()
    writeU32Le(header, 1, chunkDigests.size)
    md.update(header)
    for (digest in chunkDigests) {
      md.update(digest)
    }
    return md.digest()
  }

  private fun buildEocd(entryCount: Int, cdSize: Int, cdOffset: Int): ByteArray {
    val buf = ByteBuffer.allocate(22).order(ByteOrder.LITTLE_ENDIAN)
    buf.putInt(0x06054b50)
    buf.putShort(0)
    buf.putShort(0)
    buf.putShort(entryCount.toShort())
    buf.putShort(entryCount.toShort())
    buf.putInt(cdSize)
    buf.putInt(cdOffset)
    buf.putShort(0)
    return buf.array()
  }

  private fun deflateRaw(data: ByteArray): ByteArray {
    val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, true)
    deflater.setInput(data)
    deflater.finish()
    val out = ByteArrayOutputStream(data.size)
    val buf = ByteArray(4096)
    while (!deflater.finished()) {
      val count = deflater.deflate(buf)
      if (count > 0) out.write(buf, 0, count)
    }
    deflater.end()
    return out.toByteArray()
  }

  private fun u32Le(value: Int): ByteArray {
    val out = ByteArray(4)
    writeU32Le(out, 0, value)
    return out
  }

  private fun writeU32Le(target: ByteArray, offset: Int, value: Int) {
    target[offset] = (value and 0xFF).toByte()
    target[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    target[offset + 2] = ((value ushr 16) and 0xFF).toByte()
    target[offset + 3] = ((value ushr 24) and 0xFF).toByte()
  }

  private fun lengthPrefixed(data: ByteArray): ByteArray = u32Le(data.size) + data

  private data class CdRecord(
    val nameBytes: ByteArray,
    val method: Int,
    val crc: Long,
    val compressedSize: Int,
    val uncompressedSize: Int,
    val localHeaderOffset: Int,
  )
}
