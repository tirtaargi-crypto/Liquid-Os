# Architecture

Single Gradle module `:app`, packages mirror the requested module layout
(`app/ core/ engine/ data/ design/`). One module was chosen deliberately: fewer moving parts for a
project that could not be compiled in the authoring environment. Splitting into Gradle modules later is mechanical.

| Package | Responsibility |
|---|---|
| `app.dashboard / appselector / settings / about / permissions` | Compose screens |
| `core.appdetector` | `AppDetector` (launcher apps), `UiAnalyzer` (icon colour + category only), `ForegroundWatcher` (UsageStats) |
| `core.compatibility` | `CompatibilityEngine`: SUPPORTED / LIMITED / BLOCKED with a reason |
| `core.profilemanager` | `AppProfile`, JSON codec, `ProfileManager` |
| `core.sessionmanager` | `SessionManager` state flow (Idle / Running) |
| `core.performance` | `PerformanceManager`: device cap + `resolve(requested, snapshot)` fallback |
| `engine.shader / material / glassrenderer` | AGSL source, `GlassMaterial`, `Modifier.liquidGlass` (AGSL on 13+, Canvas otherwise) |
| `engine.overlay` | `OverlayController`, `GlassFrameView`, `GlassDockView`, `LiquidService` |
| `data.*` | DataStore (Preferences) + repositories; profiles stored as JSON in one key |
| `design.*` | Theme, glass components, floating nav bar |

## Overlay lifecycle
`Start` → permission gate → `LiquidService` (foreground, `specialUse`, START_NOT_STICKY) →
loop every ~1.2–1.8 s (paused while screen off): `ForegroundWatcher.poll()` → enabled profile + not BLOCKED →
`OverlayController.show()`, otherwise `hide()`. Stop from the dock, the notification, or Home. Losing a permission stops the service.

## Quality tiers
ULTRA: AGSL + dispersion/shimmer + 4 glow passes · BALANCED: AGSL static + 2 passes · LITE: Canvas gradients.
Caps: API<31 → LITE, API<33 → BALANCED, low-RAM or battery saver → LITE, memory class <256 MB → BALANCED.

## Repository audit (checked: availability + license only)
| Repo | HTTP | License | Decision |
|---|---|---|---|
| styropyr0/PrismalAGSL | 200 | MIT | Reference only; own shader written |
| YazanAesmael/JetOverlay | 200 | Apache-2.0 | Reference only; overlay uses plain WindowManager (no Compose-in-service lifecycle plumbing) |
| BuildItCode/LiquidGlass | 200 | none declared | Not used (no license = no reuse rights) |
| Abdullajon1881/LiquidGlass | 200 | not verified (API rate-limited) | Not used |
Source trees of these repos were **not** read in depth; no code was copied. Zero third-party UI libraries are bundled.

## Known limits
- Cannot detect a login/payment screen *inside* a selected app; apps that call `setHideOverlayWindows` hide the overlay themselves (Android 12+).
- Blocklist/keyword heuristics in `CompatibilityEngine` are conservative, not exhaustive.
- Dock position is not persisted across sessions.
