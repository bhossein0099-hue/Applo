package com.example

import com.example.data.AppNameValidationResult
import com.example.data.AppPolicyValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppPolicyValidatorTest {
  @Test
  fun validAppNamesPass() {
    assertEquals(AppNameValidationResult.Valid, AppPolicyValidator.validateAppName("فروشگاه من"))
    assertEquals(AppNameValidationResult.Valid, AppPolicyValidator.validateAppName("همیار دانشگاه"))
    assertEquals(AppNameValidationResult.Valid, AppPolicyValidator.validateAppName("My Shop"))
    assertFalse(AppPolicyValidator.isMisleading("فروشگاه من", "myshop.ir"))
    assertFalse(AppPolicyValidator.isMisleading("همیار دانشجو", "hamyar.tvu.ac.ir"))
  }

  @Test
  fun invalidShortOrEmptyNamesRejected() {
    assertEquals(AppNameValidationResult.Empty, AppPolicyValidator.validateAppName("   "))
    assertEquals(AppNameValidationResult.TooShortOrInvalid, AppPolicyValidator.validateAppName("ا"))
    assertEquals(AppNameValidationResult.TooShortOrInvalid, AppPolicyValidator.validateAppName("---"))
  }

  @Test
  fun misleadingBankingAndPaymentNamesAndDomainsBlocked() {
    assertEquals(
      AppNameValidationResult.BlockedMisleading,
      AppPolicyValidator.validateAppName("بانک ملت"),
    )
    assertEquals(
      AppNameValidationResult.BlockedMisleading,
      AppPolicyValidator.validateAppName("همراه‌بانک سریع"),
    )
    assertEquals(
      AppNameValidationResult.BlockedMisleading,
      AppPolicyValidator.validateAppName("درگاه پرداخت جدید"),
    )
    assertEquals(
      AppNameValidationResult.BlockedMisleading,
      AppPolicyValidator.validateAppName("My Bank App"),
    )
    assertTrue(AppPolicyValidator.isMisleading("پرداخت سریع", "example.com"))
    assertTrue(AppPolicyValidator.isMisleading("فروشگاه", "my-zarinpal.ir"))
    assertTrue(AppPolicyValidator.isMisleading("اپ جدید", "login.shaparak-portal.com"))
    assertTrue(AppPolicyValidator.isMisleading("سرویس", "ebanking.test.ir"))
  }
}
