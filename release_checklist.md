# چک‌لیست انتشار در مایکت — تبدیل سایت به اپلیکیشن

- **شناسه بسته (applicationId):** `com.hosseinbarahimi.sitetoapp`
- **نسخه (versionName):** `1.0.0` (`versionCode = 1`)
- **حداقل اندروید (minSdk):** 24 (اندروید 7.0)
- **اندروید هدف (targetSdk):** 35 (اندروید 15)
- **نام توسعه‌دهنده:** `Hossein Barahimi`

---

## ۱. ساخت کلید امضای انتشار (Release Keystore)

> **هشدار امنیتی:** فایل `release.jks` و رمزهای عبور آن را در گیت یا مخزن عمومی قرار ندهید و حتماً از آن نسخهٔ پشتیبان امن تهیه کنید. برای انتشار همهٔ آپدیت‌های بعدی روی مایکت باید از همین کلید استفاده شود.

دستور ساخت کلید با `keytool`:

```bash
keytool -genkeypair -v \
  -keystore release.jks \
  -alias sitetoapp_release \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -dname "CN=Hossein Barahimi, OU=Mobile, O=SiteToApp, L=Tehran, ST=Tehran, C=IR"
```

---

## ۲. تنظیم رمزها در `gradle.properties` (بدون هاردکد در کد)

فایل `~/.gradle/gradle.properties` (خارج از مخزن) یا `gradle.properties` محلی را با مقادیر واقعی خود تکمیل کنید:

```properties
MYKET_STORE_FILE=/path/to/your/release.jks
MYKET_STORE_PASSWORD=YOUR_STRONG_STORE_PASSWORD
MYKET_KEY_ALIAS=sitetoapp_release
MYKET_KEY_PASSWORD=YOUR_STRONG_KEY_PASSWORD
```

---

## ۳. پیکربندی امضای v1 + v2 + v3 در `app/build.gradle.kts`

> **نکته:** در محیط AI Studio، تنظیمات `signingConfigs` مدیریت‌شدهٔ پلتفرم بدون تغییر باقی مانده است تا پیش‌نمایش و بیلد خودکار مختل نشود. هنگام ساخت APK نهایی برای انتشار در مایکت (روی سیستم خودتان یا در CI خصوصی)، بخش زیر را در `app/build.gradle.kts` فعال کنید:

```kotlin
import java.util.Properties

val myketStoreFile = providers.gradleProperty("MYKET_STORE_FILE").orNull
val myketStorePassword = providers.gradleProperty("MYKET_STORE_PASSWORD").orNull
val myketKeyAlias = providers.gradleProperty("MYKET_KEY_ALIAS").orNull
val myketKeyPassword = providers.gradleProperty("MYKET_KEY_PASSWORD").orNull

android {
    signingConfigs {
        if (
            !myketStoreFile.isNullOrBlank() &&
            !myketStorePassword.isNullOrBlank() &&
            !myketKeyAlias.isNullOrBlank() &&
            !myketKeyPassword.isNullOrBlank()
        ) {
            create("myketRelease") {
                storeFile = file(myketStoreFile)
                storePassword = myketStorePassword
                keyAlias = myketKeyAlias
                keyPassword = myketKeyPassword
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfigs.findByName("myketRelease")?.let {
                signingConfig = it
            }
        }
    }
}
```

---

## ۴. ساخت و بررسی امضای Release APK

```bash
./gradlew :app:assembleRelease
```

مسیر خروجی:
`app/build/outputs/apk/release/app-release.apk`

بررسی امضا (باید `v1`, `v2`, `v3` همگی `true` باشند):

```bash
$ANDROID_SDK_ROOT/build-tools/37.0.0/apksigner verify --verbose app/build/outputs/apk/release/app-release.apk
$ANDROID_SDK_ROOT/build-tools/37.0.0/zipalign -c -v 4 app/build/outputs/apk/release/app-release.apk
```

---

## ۵. مراحل آپلود در پنل توسعه‌دهندگان مایکت

1. وارد پنل توسعه‌دهندگان مایکت شوید (`developer.myket.ir`).
2. گزینهٔ **ثبت برنامه جدید** را انتخاب کنید و فایل `app-release.apk` را بارگذاری نمایید.
3. عنوان، توضیح کوتاه، توضیحات کامل، دسته‌بندی (**ابزارها**) و کلیدواژه‌ها را از فایل `store_listing.md` کپی و وارد کنید.
4. تصاویر گرافیکی را بارگذاری نمایید:
   - آیکون ۵۱۲×۵۱۲: `store_assets/icon_512x512.png`
   - بنر عریض ۱۰۲۴×۵۰۰: `store_assets/feature_graphic_1024x500.png`
   - حداقل ۲ تا ۵ اسکرین‌شات باکیفیت (پیشنهادها در `store_listing.md`)
5. آدرس ایمیل پشتیبانی را بررسی کنید (`bhossein0099@gmail.com` یا ایمیل عمومی اختصاصی شما).
6. متن سیاست حریم خصوصی (موجود در `store_listing.md` و داخل اپ) را ثبت کنید.
7. نوع دسترسی برنامه را **رایگان** یا مطابق سیاست خود تعیین کرده و درخواست بررسی را ارسال کنید.

---

## ۶. چک‌لیست نهایی قبل از ارسال

- [ ] شناسه بسته یکتا: `com.hosseinbarahimi.sitetoapp`
- [ ] نسخه: `versionCode = 1` و `versionName = "1.0.0"`
- [ ] `targetSdk = 35` و `minSdk = 24`
- [ ] `isMinifyEnabled = true` و `isShrinkResources = true` در بیلد `release`
- [ ] امضای `v1 + v2 + v3` با کلید اختصاصی انتشار (تأییدشده با `apksigner verify --verbose`)
- [ ] فقط مجوزهای `INTERNET` و `ACCESS_NETWORK_STATE` در `AndroidManifest.xml` (بدون `REQUEST_INSTALL_PACKAGES`، حافظه، پیامک، مخاطبین، موقعیت مکانی و مجوزهای خطرناک)
- [ ] `android:allowBackup="false"` و `android:usesCleartextTraffic="false"` و `network_security_config.xml` محدود به HTTPS
- [ ] `android:exported` به‌درستی روی همهٔ کامپوننت‌ها تنظیم شده (`MainActivity` = `true` و بدون سرویس مخفی/پس‌زمینه)
- [ ] فایل APK قالب خروجی (`template_shell.apk`) هم با `allowBackup="false"` و `usesCleartextTraffic="false"` و `network_security_config.xml` (فقط HTTPS) ساخته شده است
- [ ] بدون تبلیغ، ردیاب، آنالیتیکس یا کد بارگذاری پویا
- [ ] آیکون تطبیقی (foreground + background + monochrome)، آیکون `512x512` و بنر `1024x500` آماده است
- [ ] صفحات داخلی **درباره برنامه**، **حریم خصوصی**، **شرایط استفاده**، **راهنما** و **تاریخچه** فعال هستند
- [ ] چک‌باکس یک‌بارهٔ تأیید مالکیت سایت قبل از اولین ساخت نمایش داده می‌شود
- [ ] مسدودسازی نام/آدرس‌های گمراه‌کننده و بانکی فعال است
- [ ] ابزار برش و پیش‌نمایش مربعی و دایره‌ای آیکون تست شده است
- [ ] اجرای اولیه روی دستگاه واقعی بدون کرش و ANR، تست چرخش صفحه، باز شدن کیبورد (`adjustResize`)، دکمهٔ بازگشت و حالت آفلاین انجام شده است
- [ ] فونت وزیرمتن، لوگو و متن اسپلش `Made by Hossein Barahimi` بدون تغییر حفظ شده‌اند
