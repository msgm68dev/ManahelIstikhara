# استخاره مناهل — نسخه سازگار با AndroidIDE قدیمی

این نسخه برای محیط Gradle 6.1.1 و Java 8 تنظیم شده است:
- Android Gradle Plugin 4.0.2
- compileSdk 30 و Build Tools 30.0.3
- targetSdk 28

مراحل:
1. پوشه ManahelIstikhara را در AndroidIDE باز کنید.
2. از ریشه پروژه (جایی که settings.gradle است) اجرا کنید:
   `gradle wrapper --gradle-version 6.1.1`
3. سپس APK را از AndroidIDE بسازید یا اجرا کنید:
   `./gradlew :app:assembleRelease`

اگر SDK درخواست شد، Android SDK Platform 30 و Build Tools 30.0.3 را نصب کنید.
از همان keystore قبلی برای امضای نسخه‌ها استفاده کنید و فایل کلید و رمزهای آن را نگه دارید.
