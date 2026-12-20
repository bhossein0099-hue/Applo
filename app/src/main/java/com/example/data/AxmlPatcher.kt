package com.example.data

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Minimal, standards-compliant Android Binary XML (AXML) patcher.
 * Safely rebuilds the string pool to replace the placeholder package name and app label,
 * and updates integer attributes (versionCode, screenOrientation) without corrupting offsets.
 */
object AxmlPatcher {
  private const val CHUNK_STRING_POOL = 0x0001
  private const val CHUNK_XML_FILE = 0x0003
  private const val CHUNK_START_ELEMENT = 0x0102
  private const val FLAG_UTF8 = 1 shl 8
  private const val TYPE_INT_DEC = 0x10

  const val PLACEHOLDER_PACKAGE = "com.sitetoapp.shell.p0000000"
  const val PLACEHOLDER_LABEL = "SITE_TO_APP_LABEL_PLACEHOLDER"

  fun patchManifest(
    axmlBytes: ByteArray,
    newPackageName: String,
    newAppLabel: String,
    versionCode: Int,
    screenOrientation: Int,
  ): ByteArray {
    val src = ByteBuffer.wrap(axmlBytes).order(ByteOrder.LITTLE_ENDIAN)
    val fileType = src.getShort(0).toInt() and 0xFFFF
    val fileHeaderSize = src.getShort(2).toInt() and 0xFFFF
    require(fileType == CHUNK_XML_FILE) { "Invalid AXML header type: $fileType" }

    // Parse String Pool chunk immediately following file header
    val spOffset = fileHeaderSize
    val spType = src.getShort(spOffset).toInt() and 0xFFFF
    val spHeaderSize = src.getShort(spOffset + 2).toInt() and 0xFFFF
    val spChunkSize = src.getInt(spOffset + 4)
    require(spType == CHUNK_STRING_POOL) { "Expected string pool chunk at offset $spOffset" }

    val stringCount = src.getInt(spOffset + 8)
    val styleCount = src.getInt(spOffset + 12)
    val flags = src.getInt(spOffset + 16)
    val stringsStart = src.getInt(spOffset + 20)
    val stylesStart = src.getInt(spOffset + 24)
    val isUtf8 = (flags and FLAG_UTF8) != 0

    // Read existing strings
    val strings = ArrayList<String>(stringCount)
    val offsetsBase = spOffset + spHeaderSize
    val dataBase = spOffset + stringsStart
    for (i in 0 until stringCount) {
      val strRel = src.getInt(offsetsBase + i * 4)
      val pos = dataBase + strRel
      val value = if (isUtf8) readUtf8String(axmlBytes, pos) else readUtf16String(src, pos)
      strings.add(value)
    }

    // Apply replacements
    val updatedStrings =
      strings.map { s ->
        when (s) {
          PLACEHOLDER_PACKAGE -> newPackageName
          PLACEHOLDER_LABEL -> newAppLabel
          else -> s
        }
      }

    // Preserve styles blob verbatim if present
    val stylesBlob =
      if (styleCount > 0 && stylesStart > 0) {
        val start = spOffset + stylesStart
        val end = spOffset + spChunkSize
        axmlBytes.copyOfRange(start, end)
      } else {
        ByteArray(0)
      }

    // Preserve style offsets table verbatim if present
    val styleOffsetsBytes =
      if (styleCount > 0) {
        val start = spOffset + spHeaderSize + stringCount * 4
        val end = start + styleCount * 4
        axmlBytes.copyOfRange(start, end)
      } else {
        ByteArray(0)
      }

    // Rebuild string pool chunk
    val newPoolBytes = buildStringPool(updatedStrings, isUtf8, styleCount, styleOffsetsBytes, stylesBlob)

    // Copy tail chunks (resource map + XML tree) and patch attributes in START_ELEMENT chunks
    val tailStart = spOffset + spChunkSize
    val tailBytes = axmlBytes.copyOfRange(tailStart, axmlBytes.size)
    val tailBuf = ByteBuffer.wrap(tailBytes).order(ByteOrder.LITTLE_ENDIAN)

    var cursor = 0
    while (cursor + 8 <= tailBytes.size) {
      val cType = tailBuf.getShort(cursor).toInt() and 0xFFFF
      val cHeaderSize = tailBuf.getShort(cursor + 2).toInt() and 0xFFFF
      val cSize = tailBuf.getInt(cursor + 4)
      if (cSize <= 0 || cursor + cSize > tailBytes.size) break

      if (cType == CHUNK_START_ELEMENT) {
        val attrStart = tailBuf.getShort(cursor + cHeaderSize + 8).toInt() and 0xFFFF
        val attrSize = tailBuf.getShort(cursor + cHeaderSize + 10).toInt() and 0xFFFF
        val attrCount = tailBuf.getShort(cursor + cHeaderSize + 12).toInt() and 0xFFFF
        val attrsBase = cursor + cHeaderSize + attrStart

        for (i in 0 until attrCount) {
          val aOff = attrsBase + i * attrSize
          val nameIdx = tailBuf.getInt(aOff + 4)
          val attrName = if (nameIdx in updatedStrings.indices) updatedStrings[nameIdx] else ""
          val dataType = tailBytes[aOff + 15].toInt() and 0xFF
          if (attrName == "versionCode" && dataType == TYPE_INT_DEC) {
            tailBuf.putInt(aOff + 16, versionCode)
          } else if (attrName == "screenOrientation" && dataType == TYPE_INT_DEC) {
            tailBuf.putInt(aOff + 16, screenOrientation)
          }
        }
      }
      cursor += cSize
    }

    val totalSize = fileHeaderSize + newPoolBytes.size + tailBytes.size
    val out = ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN)
    out.putShort(CHUNK_XML_FILE.toShort())
    out.putShort(fileHeaderSize.toShort())
    out.putInt(totalSize)
    out.put(newPoolBytes)
    out.put(tailBytes)
    return out.array()
  }

  private fun readUtf16String(buf: ByteBuffer, pos: Int): String {
    var offset = pos
    var len = buf.getShort(offset).toInt() and 0xFFFF
    offset += 2
    if ((len and 0x8000) != 0) {
      val low = buf.getShort(offset).toInt() and 0xFFFF
      offset += 2
      len = ((len and 0x7FFF) shl 16) or low
    }
    val chars = CharArray(len) { idx -> (buf.getShort(offset + idx * 2).toInt() and 0xFFFF).toChar() }
    return String(chars)
  }

  private fun readUtf8String(bytes: ByteArray, pos: Int): String {
    var offset = pos
    // Skip UTF-16 char length (1 or 2 bytes)
    var charLen = bytes[offset++].toInt() and 0xFF
    if ((charLen and 0x80) != 0) offset++
    // Read UTF-8 byte length (1 or 2 bytes)
    var byteLen = bytes[offset++].toInt() and 0xFF
    if ((byteLen and 0x80) != 0) {
      val low = bytes[offset++].toInt() and 0xFF
      byteLen = ((byteLen and 0x7F) shl 8) or low
    }
    return String(bytes, offset, byteLen, Charsets.UTF_8)
  }

  private fun buildStringPool(
    strings: List<String>,
    isUtf8: Boolean,
    styleCount: Int,
    styleOffsetsBytes: ByteArray,
    stylesBlob: ByteArray,
  ): ByteArray {
    val offsets = IntArray(strings.size)
    val stringData = ByteArrayOutputStream()

    for (i in strings.indices) {
      offsets[i] = stringData.size()
      val s = strings[i]
      if (isUtf8) {
        val utf8 = s.toByteArray(Charsets.UTF_8)
        writeUtf8Len(stringData, s.length)
        writeUtf8Len(stringData, utf8.size)
        stringData.write(utf8)
        stringData.write(0)
      } else {
        writeUtf16Len(stringData, s.length)
        for (ch in s) {
          val code = ch.code
          stringData.write(code and 0xFF)
          stringData.write((code ushr 8) and 0xFF)
        }
        stringData.write(0)
        stringData.write(0)
      }
    }

    // Pad string data to 4-byte boundary
    while (stringData.size() % 4 != 0) {
      stringData.write(0)
    }

    val stringBytes = stringData.toByteArray()
    val headerSize = 28
    val stringsStart = headerSize + strings.size * 4 + styleOffsetsBytes.size
    val stylesStart = if (styleCount > 0 && stylesBlob.isNotEmpty()) stringsStart + stringBytes.size else 0
    val rawChunkSize = stringsStart + stringBytes.size + stylesBlob.size
    val paddedChunkSize = (rawChunkSize + 3) and 3.inv()

    val out = ByteBuffer.allocate(paddedChunkSize).order(ByteOrder.LITTLE_ENDIAN)
    out.putShort(CHUNK_STRING_POOL.toShort())
    out.putShort(headerSize.toShort())
    out.putInt(paddedChunkSize)
    out.putInt(strings.size)
    out.putInt(styleCount)
    out.putInt(if (isUtf8) FLAG_UTF8 else 0)
    out.putInt(stringsStart)
    out.putInt(stylesStart)
    offsets.forEach { out.putInt(it) }
    out.put(styleOffsetsBytes)
    out.put(stringBytes)
    out.put(stylesBlob)
    return out.array()
  }

  private fun writeUtf16Len(out: ByteArrayOutputStream, len: Int) {
    if (len >= 0x8000) {
      val hi = ((len ushr 16) and 0x7FFF) or 0x8000
      val lo = len and 0xFFFF
      out.write(hi and 0xFF)
      out.write((hi ushr 8) and 0xFF)
      out.write(lo and 0xFF)
      out.write((lo ushr 8) and 0xFF)
    } else {
      out.write(len and 0xFF)
      out.write((len ushr 8) and 0xFF)
    }
  }

  private fun writeUtf8Len(out: ByteArrayOutputStream, len: Int) {
    if (len >= 0x80) {
      out.write(((len ushr 8) and 0x7F) or 0x80)
      out.write(len and 0xFF)
    } else {
      out.write(len and 0xFF)
    }
  }
}
