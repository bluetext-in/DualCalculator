# AGENTS.md — DualCalculator Handoff

## Completed on Personal Laptop (Compose Enabled)
- **`settings.gradle.kts`**: Replaced corporate Artifactory entries with `google()`, `mavenCentral()`, and `gradlePluginPortal()`.
- **`gradle/libs.versions.toml`**: Added Compose BOM `2025.12.00`, `activityCompose = "1.10.1"`, `kotlin = "2.2.10"` (`kotlin-compose`), `media3 = "1.5.1"`, `coil = "3.0.4"`, `navigationCompose = "2.8.5"`, `lifecycleViewmodelCompose = "2.8.7"`.
- **`build.gradle.kts` & `app/build.gradle.kts`**: Applied `kotlin-compose`, enabled `compose = true` + `viewBinding = true`.
- **New Compose Files Added**:
  - `app/src/main/java/in/bluetext/dualcalculator/ui/theme/DualCalcTheme.kt`
  - `app/src/main/java/in/bluetext/dualcalculator/ui/MainScreen.kt`

## ACTION REQUIRED on Windows Personal Laptop (Fix Incomplete Offline Cache)
The previous `offline-gradle-cache.zip` only included runtime UI libraries (`androidx.compose*`, `androidx.media3`, `coil`, `navigation`, `lifecycle`, `activity`) and used **Windows backslash (`\`) paths**, which caused two issues on the macOS work laptop:
1. Extraction permission errors on macOS `unzip`.
2. Missing **buildscript classpath** dependencies required by `--offline`:
   - `org.jetbrains.kotlin:kotlin-stdlib:2.3.21`
   - `org.jetbrains.kotlin:kotlin-reflect:2.3.21`
   - `org.jetbrains.kotlin:compose-compiler-gradle-plugin:2.2.10`
   - `org.jetbrains.kotlin:kotlin-gradle-plugin-api:2.2.10`
   - `org.jetbrains:annotations:13.0`
   - `com.android.tools.build:gradle:9.5.3` (and its transitive deps: `commons-io:2.16.1`, `org.ow2.asm:*:9.9`, `httpmime:4.5.6`, `bundletool:1.18.3`, `dagger:2.28.3`, `auto-value-annotations:1.6.2`, `error_prone_annotations:2.3.1`, `jose4j:0.9.5`, `slf4j-api:1.7.30`, `jdom2:2.0.6`, `javawriter:2.5.0`, `jsr305:3.0.2`, etc.)

### Exact Steps for Agent on Windows Personal Laptop
1. Run a clean online build to ensure **every** buildscript + runtime artifact is cached:
   ```powershell
   .\gradlew :app:assembleDebug
   ```
2. Verify offline works locally:
   ```powershell
   .\gradlew :app:assembleDebug --offline
   ```
3. **Create a COMPLETE, cross-platform `.tar.gz` archive (forward slashes `/`) of the ENTIRE `files-2.1` folder** — do NOT filter out `org.jetbrains.kotlin*` or `com.android.tools*`:
   ```powershell
   tar -czf offline-gradle-cache.tar.gz -C "$env:USERPROFILE\.gradle\caches\modules-2" files-2.1
   ```
4. Commit and push `offline-gradle-cache.tar.gz` via Git LFS (remove the old partial `offline-gradle-cache.zip` if replacing it):
   ```powershell
   git lfs track "*.tar.gz"
   git add .gitattributes offline-gradle-cache.tar.gz AGENTS.md
   git commit -m "Add complete offline-gradle-cache.tar.gz (incl. Kotlin & AGP classpath)"
   git push origin master
   ```
   *(Alternatively, upload `offline-gradle-cache.tar.gz` as a GitHub Release asset so it can be downloaded in one click via browser.)*

## How to Finish on macOS Work Laptop (After Pulling)
```bash
git pull origin master
git lfs pull
mkdir -p "$HOME/.gradle/caches/modules-2"
tar -xzf ./offline-gradle-cache.tar.gz -C "$HOME/.gradle/caches/modules-2"
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew :app:assembleDebug --offline
```
**Next coding step after build passes:** Wire `MainCalculatorScreen` (`ui/MainScreen.kt`) into `MainActivity.kt` preserving all existing calculator logic, sessions, variables, history, AdMob banner (via `AndroidView` inside the `adSlot` lambda), and 4-tab bottom navigation.
