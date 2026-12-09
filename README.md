# Mailsy (iOS & Android — Kotlin Multiplatform)

A disposable email client for **iOS (SwiftUI)** and **Android (Jetpack Compose)** powered by **Kotlin Multiplatform**, styled with the **Tide** design system to match `design/Mailsy_Tide_1–5.png`.

## Architecture

```
mailsy/
  shared/       Kotlin Multiplatform (models, MailProvider, FakeMailProvider, MailTmProvider, OtpCodeDetector, InboxViewModel)
  androidApp/   Jetpack Compose (Material 3 1.5.0, Tide theme, all 5 screens)
  iosApp/       SwiftUI (Tide theme, SKIE AsyncSequence, all 5 screens, XcodeGen project.yml)
  design/       Reference screenshots (Mailsy_Tide_1–5.png)
```

## Library Versions (`gradle/libs.versions.toml`)
- **Kotlin**: `2.4.10` · **AGP**: `9.1.1` · **Gradle**: `9.3.1`
- **SKIE**: `0.10.16`
- **Ktor**: `3.6.2` · **kotlinx.serialization**: `1.13.0` · **Coroutines**: `1.11.0`
- **Koin**: `4.2.2` · **SQLDelight**: `2.3.2`
- **Compose**: `1.11.4` · **Material 3**: `1.5.0`

## Run on Android
```bash
./gradlew :shared:testDebugUnitTest :androidApp:assembleDebug
```
Or open the `mailsy/` root folder in **Android Studio** and run `androidApp`.

## Run on iOS (macOS + Xcode)
```bash
cd iosApp
brew install xcodegen   # if not installed
xcodegen generate
open Mailsy.xcodeproj
```

## Switching Between Sample Data & Live `mail.tm`
By default, the app launches with `FakeMailProvider` populated with the exact sample accounts and verification code (`482 910`) from the Tide screenshots. Toggle **"Use live mail.tm server"** in **Settings** to create real disposable addresses and receive live emails via `https://api.mail.tm`.
