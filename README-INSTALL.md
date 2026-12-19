# LiquidOS - Install APK

GitHub Actions now builds `:app:assembleDebug` and uploads `app-debug.apk` as the artifact `LiquidOS-installable-debug`.

This debug APK is automatically signed by the Android Gradle Plugin and is intended for device testing. Download the artifact from the completed GitHub Actions run, extract the ZIP artifact, then install `app-debug.apk`.

If Android reports an update/signature conflict, uninstall the previously installed LiquidOS build first. Uninstalling removes that app's local data.

For public distribution / Play Store, configure a private release keystore and build a properly signed release APK or AAB. Do not publish a debug APK.
