package com.example.data

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.security.Signature
import java.util.zip.CRC32
import java.util.zip.Deflater

/**
 * Aligned APK ZIP builder + pure-Kotlin APK Signature Scheme v2 signer (AOSP spec).
 * Guarantees 4-byte alignment for uncompressed entries (required for resources.arsc on Android 11+)
 * and produces APKs verified by Google's official apksigner.
 */
object ApkV2Signer {
  private const val CHUNK_SIZE_BYTES = 1024 * 1024 // 1 MiB
  private const val SIG_RSA_PKCS1_V15_SHA256 = 0x0103
  private const val APK_SIG_SCHEME_V2_BLOCK_ID = 0x7109871a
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
      val compressedData =
        if (entry.stored) {
          entry.data
        } else {
          deflateRaw(entry.data)
        }
      val method = if (entry.stored) 0 else 8
      val localOffset = section1.size()

      // Calculate extra field padding to align STORED entry data to 4-byte boundary
      val headerBaseLen = 30 + nameBytes.size
      val extraLen =
        if (entry.stored) {
          val rem = (localOffset + headerBaseLen) % 4
          if (rem == 0) 0 else 4 - rem
        } else {
          0
        }

      val lfh = ByteBuffer.allocate(30).order(ByteOrder.LITTLE_ENDIAN)
      lfh.putInt(0x04034b50) // Local file header signature
      lfh.putShort(20) // Version needed
      lfh.putShort(0) // General purpose bit flag
      lfh.putShort(method.toShort())
      lfh.putShort(0) // Mod time
      lfh.putShort(0x5421) // Mod date (stable)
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
      cdfh.putInt(0x02014b50) // Central directory header signature
      cdfh.putShort(20) // Version made by
      cdfh.putShort(20) // Version needed
      cdfh.putShort(0) // General purpose bit flag
      cdfh.putShort(rec.method.toShort())
      cdfh.putShort(0) // Mod time
      cdfh.putShort(0x5421) // Mod date
      cdfh.putInt(rec.crc.toInt())
      cdfh.putInt(rec.compressedSize)
      cdfh.putInt(rec.uncompressedSize)
      cdfh.putShort(rec.nameBytes.size.toShort())
      cdfh.putShort(0) // Extra len
      cdfh.putShort(0) // Comment len
      cdfh.putShort(0) // Disk start
      cdfh.putShort(0) // Internal attrs
      cdfh.putInt(0) // External attrs
      cdfh.putInt(rec.localHeaderOffset)
      cdOut.write(cdfh.array())
      cdOut.write(rec.nameBytes)
    }
    val cdBytes = cdOut.toByteArray()

    // 3. Build EOCD (with cdOffset pointing to start of APK Signing Block for digest computation)
    val eocdForDigest = buildEocd(cdEntries.size, cdBytes.size, cdOffset)

    // 4. Compute APK v2 content digest over [section1, cdBytes, eocdForDigest]
    val rootDigest = computeChunkedSha256(listOf(section1Bytes, cdBytes, eocdForDigest))

    // 5. Assemble v2 signer block
    val digestPair = lengthPrefixed(u32Le(SIG_RSA_PKCS1_V15_SHA256) + lengthPrefixed(rootDigest))
    val digestsSeq = lengthPrefixed(digestPair)
    val certsSeq = lengthPrefixed(lengthPrefixed(identity.certificateDer))
    val additionalAttrs = lengthPrefixed(ByteArray(0))
    val signedData = digestsSeq + certsSeq + additionalAttrs

    val sig = Signature.getInstance("SHA256withRSA")
    sig.initSign(identity.privateKey)
    sig.update(signedData)
    val signatureBytes = sig.sign()

    val sigPair = lengthPrefixed(u32Le(SIG_RSA_PKCS1_V15_SHA256) + lengthPrefixed(signatureBytes))
    val signaturesSeq = lengthPrefixed(sigPair)
    val pubKeySpki = identity.publicKey.encoded

    val signerBytes = lengthPrefixed(signedData) + signaturesSeq + lengthPrefixed(pubKeySpki)
    val v2Value = lengthPrefixed(lengthPrefixed(signerBytes))

    // 6. Wrap into APK Signing Block
    val idValuePairLen = 4L + v2Value.size.toLong() // id(4) + value
    val pairsSize = 8L + idValuePairLen
    val blockSizeField = pairsSize + 8L + APK_SIG_BLOCK_MAGIC.size.toLong() // size_2 + magic

    val signingBlock = ByteBuffer.allocate((8L + blockSizeField).toInt()).order(ByteOrder.LITTLE_ENDIAN)
    signingBlock.putLong(blockSizeField)
    signingBlock.putLong(idValuePairLen)
    signingBlock.putInt(APK_SIG_SCHEME_V2_BLOCK_ID)
    signingBlock.put(v2Value)
    signingBlock.putLong(blockSizeField)
    signingBlock.put(APK_SIG_BLOCK_MAGIC)
    val signingBlockBytes = signingBlock.array()

    // 7. Write final EOCD with shifted cdOffset
    val finalEocd = buildEocd(cdEntries.size, cdBytes.size, cdOffset + signingBlockBytes.size)

    val finalOut = ByteArrayOutputStream(
      section1Bytes.size + signingBlockBytes.size + cdBytes.size + finalEocd.size
    )
    finalOut.write(section1Bytes)
    finalOut.write(signingBlockBytes)
    finalOut.write(cdBytes)
    finalOut.write(finalEocd)
    return finalOut.toByteArray()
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
    buf.putShort(0) // Disk number
    buf.putShort(0) // Disk with CD
    buf.putShort(entryCount.toShort())
    buf.putShort(entryCount.toShort())
    buf.putInt(cdSize)
    buf.putInt(cdOffset)
    buf.putShort(0) // Comment length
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
