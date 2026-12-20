package com.example.data

import java.net.URI
import java.util.Locale

sealed interface UrlValidationResult {
  data class Valid(val normalizedUrl: String, val host: String) : UrlValidationResult

  data object Empty : UrlValidationResult

  data object Invalid : UrlValidationResult
}

object UrlValidator {
  private val hostRegex =
    Regex("^[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(?:\\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)+$")

  fun validate(rawInput: String): UrlValidationResult {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return UrlValidationResult.Empty
    if (trimmed.any { it.isWhitespace() }) return UrlValidationResult.Invalid

    val candidate =
      when {
        trimmed.startsWith("https://", ignoreCase = true) -> trimmed
        trimmed.startsWith("http://", ignoreCase = true) -> trimmed
        trimmed.contains("://") -> return UrlValidationResult.Invalid
        else -> "https://$trimmed"
      }

    return try {
      val uri = URI(candidate)
      val scheme = uri.scheme?.lowercase(Locale.ROOT)
      val host = uri.host?.lowercase(Locale.ROOT)
      if ((scheme != "https" && scheme != "http") || host.isNullOrBlank()) {
        return UrlValidationResult.Invalid
      }
      if (!hostRegex.matches(host)) {
        return UrlValidationResult.Invalid
      }
      val normalized =
        URI(
            scheme,
            uri.userInfo,
            host,
            uri.port,
            uri.rawPath?.takeIf { it.isNotEmpty() } ?: "/",
            uri.rawQuery,
            uri.rawFragment,
          )
          .toString()
      UrlValidationResult.Valid(normalizedUrl = normalized, host = host)
    } catch (_: Exception) {
      UrlValidationResult.Invalid
    }
  }
}
