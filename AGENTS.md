# AGENTS.md — DualCalculator Handoff

## Completed
- **`settings.gradle.kts`**: Uses `google()`, `mavenCentral()`, and `gradlePluginPortal()`.
- **`gradle/libs.versions.toml`**: Added Compose BOM `2025.12.00`, `activityCompose = "1.10.1"`, `kotlin = "2.2.10"` (`kotlin-compose`), `media3 = "1.5.1"`, `coil = "3.0.4"`, `navigationCompose = "2.8.5"`, `lifecycleViewmodelCompose = "2.8.7"`.
- **`build.gradle.kts` & `app/build.gradle.kts`**: Applied `kotlin-compose`, enabled `compose = true` + `viewBinding = true`.
- **New Compose Files Added**:
  - `app/src/main/java/in/bluetext/dualcalculator/ui/theme/DualCalcTheme.kt`
  - `app/src/main/java/in/bluetext/dualcalculator/ui/MainScreen.kt`
- **`offline-gradle-cache.tar.gz` (`619.49 MiB`)**: Pulled and extracted cleanly into `~/.gradle/caches/modules-2/files-2.1/` on the macOS work laptop. All Kotlin & AGP classpath artifacts (`kotlin-stdlib:2.3.21`, `compose-compiler-gradle-plugin:2.2.10`, etc.) are confirmed present!

## ONE Remaining Step on Windows Personal Laptop
Because `offline-gradle-cache.tar.gz` only contained `files-2.1/` (without Gradle's `metadata-*` index folder), `--offline` on macOS cannot yet map those extracted files to their repositories.

### Exact Commands for Agent on Windows Personal Laptop
1. Pack ONLY the `metadata-*` folder(s) from `%USERPROFILE%\.gradle\caches\modules-2`:
   ```powershell
   $meta = Get-ChildItem "$env:USERPROFILE\.gradle\caches\modules-2" -Directory -Filter "metadata-*" | Select-Object -ExpandProperty Name
   tar -czf offline-gradle-metadata.tar.gz -C "$env:USERPROFILE\.gradle\caches\modules-2" $meta
   ```
2. Commit and push `offline-gradle-metadata.tar.gz` via Git LFS:
   ```powershell
   git add offline-gradle-metadata.tar.gz
   git commit -m "Add Gradle modules-2 metadata index for offline builds"
   git push origin master
   ```

## How to Finish on macOS Work Laptop (After Pulling)
```bash
git pull origin master
git lfs pull
tar -xzf ./offline-gradle-metadata.tar.gz -C "$HOME/.gradle/caches/modules-2"
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew :app:assembleDebug --offline
```
**Next coding step after build passes:** Wire `MainCalculatorScreen` (`ui/MainScreen.kt`) into `MainActivity.kt` preserving all existing calculator logic, sessions, variables, history, AdMob banner (via `AndroidView` inside the `adSlot` lambda), and 4-tab bottom navigation.
