# ALS Theme Switcher — IntelliJ Plugin

## Goal
An IntelliJ/Android Studio plugin that reads the MacBook's ambient light sensor
and automatically switches the IDE theme between dark and light.

## Architecture
- A bundled native Swift binary reads the ALS via IOKit (`AppleLMUController`)
- The plugin shells out to that binary via `ProcessBuilder` on a polling interval
- `LafManager` is used to switch themes on the JVM/EDT side

## Key Classes to Build

### Native
- `als-reader.swift` — Swift CLI in `src/main/resources/natives/`
  - Reads ALS via `IOServiceGetMatchingService("AppleLMUController")`
  - Prints integer lux value to stdout, exits
  - Compile: `swiftc als-reader.swift -o als-reader`

### Settings
- `AlsSettings` — `PersistentStateComponent<AlsSettings.State>` (application-level)
  - `State` data class: `lightTheme`, `darkTheme`, `threshold`, `hysteresis`, `pollIntervalSeconds`
  - Defaults: "Islands Light", "Islands Dark", threshold 150, hysteresis 25, poll 30s
- `AlsSettingsConfigurable` — `Configurable` for the Settings UI panel
  - Combo boxes for light/dark theme (populated from `LafManager.installedLookAndFeels`)
  - Spinner/field for threshold value
  - Spinner/field for hysteresis band (switch to light at `threshold + hysteresis`, switch to dark at `threshold - hysteresis`)
  - Spinner/field for poll interval
  - Registered under Settings → Tools → ALS Theme Switcher

### Core
- `AlsThemeService` — `@Service(Service.Level.APP)` that polls the binary and calls `LafManager`
  - Extracts bundled `als-reader` binary from JAR to temp dir, makes executable
  - Coroutine timer polls every N seconds (from settings)
  - Reads lux value, applies hysteresis logic using thresholds from `AlsSettings`
  - Switches theme on EDT via `LafManager`
- `AlsStartupActivity` — `ProjectActivity` that ensures `AlsThemeService` is initialised

### plugin.xml registrations
- `<applicationService>` for `AlsSettings`
- `<applicationService>` for `AlsThemeService`
- `<applicationConfigurable>` for `AlsSettingsConfigurable` under `tools` groupId
- `<postStartupActivity>` for `AlsStartupActivity`
- Remove: `MyToolWindowFactory`, `MyBundle`, `MyProjectService`, template test files

## Tech
- Kotlin + IntelliJ Platform Plugin SDK
- Gradle (from JetBrains plugin template)
- Swift native binary for IOKit ALS access
- Target: personal use on Intel MacBook Pro, no Marketplace publishing needed

## Hysteresis Logic
Given a configured `threshold` (T) and `hysteresis band` (H):
- Switch to **light** theme when lux >= T + H
- Switch to **dark** theme when lux <= T - H
- **No switch** when lux is between (T - H) and (T + H) — keeps current theme

This dead zone prevents rapid toggling when ambient light hovers near the boundary.

## Implementation Order
1. Swift binary (`als-reader.swift`)
2. `AlsSettings` + `AlsSettingsConfigurable` (settings persistence & UI)
3. `AlsThemeService` (polling + theme switching)
4. `AlsStartupActivity` (bootstrap)
5. `plugin.xml` wiring + template cleanup