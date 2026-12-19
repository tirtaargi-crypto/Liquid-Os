# Test report (what was and was NOT run)

Authoring sandbox had no access to dl.google.com / services.gradle.org, so **no Gradle sync, no compile,
no APK, no device or emulator run happened.** Nothing below claims otherwise.

Run:
- XML well-formedness of manifest and all resources: pass.
- Bracket/paren balance of all 28 Kotlin files: pass.
- `kotlinc 2.0.21` parse of all sources without Android/Compose classpath: no syntax errors found; the remaining
  ~2,100 diagnostics are unresolved-reference cascades from the missing classpath and are not informative.
- Manual review of permissions, lifecycle (service start/stop, overlay removal in onDestroy, screen-off pause).

Not run (must be done in Android Studio): Gradle sync, compile, lint, AGSL shader compile on a real Android 13+ device,
overlay on a real device, navigation/profile persistence/restart tests, performance profiling.
Expect to fix a handful of compile errors on first build (imports/API nits) — they could not be surfaced here.
