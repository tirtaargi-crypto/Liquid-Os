# LiquidOS 1.0.0 — by DanRey

Hybrid Liquid Glass visual engine for Android (Kotlin + Jetpack Compose).

## Build
Requires Android Studio Ladybug+ (or JDK 17 + Android SDK 35 + Gradle 8.9).

1. Open this folder in Android Studio and let Gradle sync (it creates the wrapper jar), or run `gradle wrapper --gradle-version 8.9` once.
2. `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`
3. minSdk 26, targetSdk 35. Best experience on Android 13+ (AGSL) / 12+ (window blur).

## What it really does
- You pick installed apps. While the engine runs and a picked app is in front, LiquidOS shows
  (a) a non-touchable glass frame (tint film + lit rim) and (b) a small draggable dock with a Stop button.
- Android does not let one app restyle another app's internal UI; LiquidOS does not claim to.
- Real backdrop blur is used only behind the dock (cross-window blur, Android 12+ when the device allows it).
- The AGSL shader styles LiquidOS' own surfaces; it paints a lit-glass material, it does not refract app content.

## Permissions (all explained in Settings → Overlay permissions)
Display over other apps · Usage access (foreground detection only) · Notifications (foreground service).
No INTERNET permission, no accessibility service, no screen capture, `allowBackup=false`.
