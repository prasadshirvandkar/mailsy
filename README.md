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

## Burners for other apps

Another app, such as the Drift browser, can ask Mailsy for a fresh burner. Mailsy asks you first. It then returns **only the address**, labelled with what it's for (usually the site). The password and token stay in Mailsy, and the mail, verification codes included, arrives in Mailsy's inbox.

- **Android:** start `app.mailsy.action.NEW_BURNER` for a result, with an optional `app.mailsy.extra.LABEL`. The answer is `RESULT_OK` with `app.mailsy.extra.ADDRESS`, or `RESULT_CANCELED`. Callers on Android 11+ declare the action under `<queries>`. Requests not started for a result are turned away. (`handoff/BurnerRequestActivity.kt`)
- **iOS:** open `mailsy://x-callback-url/new-burner?label=…&x-source=…&x-success=…&x-cancel=…`. Mailsy opens `x-success` with `address=…` added, or `x-cancel`. Answers go only to app URL schemes, never to `http(s)`. Callers list `mailsy` under `LSApplicationQueriesSchemes`. (`Views/BurnerRequestView.swift`)
