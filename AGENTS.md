# AGENTS.md — DualCalculator Handoff

## Completed on Personal Laptop (Compose Enabled & Verified Offline)
Both `./gradlew :app:assembleDebug` (online) and `./gradlew :app:assembleDebug --offline` succeeded cleanly.

### Gradle & Dependencies Updated
- **`settings.gradle.kts`**: Replaced corporate Artifactory entries with `google()`, `mavenCentral()`, and `gradlePluginPortal()`.
- **`gradle/libs.versions.toml`**:
  - `agp = "9.5.3"`, `kotlin = "2.2.10"` (plugin `kotlin-compose`)
  - `activityCompose = "1.10.1"`, `composeBom = "2025.12.00"` (`ui`, `ui-graphics`, `ui-tooling`, `ui-tooling-preview`, `material3`, `material-icons-extended`)
  - `media3 = "1.5.1"` (`media3-exoplayer`, `media3-ui`)
  - `coil = "3.0.4"` (`coil-compose`)
  - `navigationCompose = "2.8.5"` (`navigation-compose`)
  - `lifecycleViewmodelCompose = "2.8.7"` (`lifecycle-viewmodel-compose`)
  - *(Pinned to versions compatible with `compileSdk 37.0` and Kotlin `2.2.10`; `compose-bom:2026.12.00` and `coil 3.7.0` required `compileSdk 37.1+` / Kotlin `2.5.0`.)*
- **`build.gradle.kts`**: Added `alias(libs.plugins.kotlin.compose) apply false`.
- **`app/build.gradle.kts`**: Applied `alias(libs.plugins.kotlin.compose)`, enabled `buildFeatures { viewBinding = true; compose = true }`, and added all Compose, icons, Media3, Coil, Navigation, and Lifecycle dependencies.

### New Compose Files Added
- `app/src/main/java/in/bluetext/dualcalculator/ui/theme/DualCalcTheme.kt`: Deep-teal M3 Expressive color palette (`DualCalcColors`) and rounded shapes. *(Uses `MaterialTheme` because `MaterialExpressiveTheme` / `MotionScheme` are still `internal` in the `2025.12.00` BOM's `material3`.)*
- `app/src/main/java/in/bluetext/dualcalculator/ui/MainScreen.kt`: `MainCalculatorScreen` composable (top toolbar `Calc 1 | Calc 2 | + | History | ⋮`, rounded ad slot, pale mint display card, `[A] [B] [C] [D] [STO]` variables row, 5×4 keypad, 4-tab bottom navigation) + `@Preview`.

## How to Continue on Work Laptop
1. **Pull the latest repo** (including Git LFS):
   ```powershell
   git pull origin master
   git lfs pull
   ```
2. **Extract the offline Gradle cache** (contains `androidx.compose*`, `androidx.media3`, `io.coil-kt.coil3`, `androidx.navigation`, `androidx.lifecycle`, and `androidx.activity`):
   ```powershell
   Expand-Archive -Path .\offline-gradle-cache.zip -DestinationPath "$env:USERPROFILE\.gradle\caches\modules-2\files-2.1" -Force
   ```
3. **Always build offline** on the work laptop because the corporate proxy blocks `plugins.gradle.org`:
   ```powershell
   .\gradlew :app:assembleDebug --offline
   ```
4. **Next coding step**: Wire `MainCalculatorScreen` (in `ui/MainScreen.kt`) into `MainActivity.kt` preserving all existing calculator logic, sessions, variables, history, AdMob banner (via `AndroidView` inside the `adSlot` lambda), and 4-tab bottom navigation.
