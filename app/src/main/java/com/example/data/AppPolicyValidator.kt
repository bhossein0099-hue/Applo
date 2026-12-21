package com.example.data

import java.util.Locale

sealed interface AppNameValidationResult {
  data object Valid : AppNameValidationResult

  data object Empty : AppNameValidationResult

  data object TooShortOrInvalid : AppNameValidationResult

  data object BlockedMisleading : AppNameValidationResult
}

/**
 * Policy guard preventing misleading, banking, payment, or phishing look-alike app names
 * and validating minimum app name quality for Myket store compliance.
 */
object AppPolicyValidator {
  private val blockedTerms =
    listOf(
      "بانک",
      "همراه بانک",
      "همراه‌بانک",
      "موبایل بانک",
      "شاپرک",
      "پرداخت",
      "درگاه",
      "به‌پرداخت",
      "به پرداخت",
      "آسان پرداخت",
      "زرین‌پال",
      "زرین پال",
      "بلوبانک",
      "بلو بانک",
      "سهام عدالت",
      "عدالت سهام",
      "سامانه ثنا",
      "ثنا قوه",
      "بانک ملت",
      "بانک ملی",
      "بانک صادرات",
      "بانک تجارت",
      "بانک پاسارگاد",
      "بانک سامان",
      "بانک پارسیان",
      "بانک کشاورزی",
      "بانک سپه",
      "بانک رفاه",
      "بانک مسکن",
      "بانک آینده",
      "بانک دی",
      "bank",
      "shaparak",
      "behpardakht",
      "asanpardakht",
      "zarinpal",
      "idpay",
      "nextpay",
      "payir",
      "blubank",
      "mellat",
      "melli",
      "saderat",
      "tejarat",
      "pasargad",
      "parsian",
      "keshavarzi",
      "sepah",
      "paypal",
      "binance",
      "trustwallet",
      "metamask",
      "ebanking",
      "internetbank",
    )

  fun validateAppName(rawName: String): AppNameValidationResult {
    val trimmed = rawName.trim()
    if (trimmed.isEmpty()) return AppNameValidationResult.Empty
    if (trimmed.length < 2 || trimmed.none { it.isLetterOrDigit() }) {
      return AppNameValidationResult.TooShortOrInvalid
    }
    if (isMisleading(trimmed, "")) {
      return AppNameValidationResult.BlockedMisleading
    }
    return AppNameValidationResult.Valid
  }

  fun isMisleading(appName: String, host: String): Boolean {
    val normalizedName = appName.lowercase(Locale.ROOT).replace('\u200c', ' ')
    val normalizedHost = host.lowercase(Locale.ROOT)
    val compactName = normalizedName.replace(" ", "")

    return blockedTerms.any { term ->
      val cleanTerm = term.lowercase(Locale.ROOT).replace('\u200c', ' ')
      val compactTerm = cleanTerm.replace(" ", "")
      if (cleanTerm.length <= 4 && cleanTerm.all { it.code < 128 }) {
        // Match short English tokens strictly on word/segment boundaries to avoid false positives
        val regex = Regex("(^|[^a-z0-9])${Regex.escape(cleanTerm)}([^a-z0-9]|$)")
        regex.containsMatchIn(normalizedName) || regex.containsMatchIn(normalizedHost)
      } else {
        normalizedName.contains(cleanTerm) ||
          compactName.contains(compactTerm) ||
          normalizedHost.contains(compactTerm)
      }
    }
  }
}
