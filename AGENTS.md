# AGENTS.md — DualCalculator Handoff (Personal Laptop Setup)

This file tells Android Studio / coding agents on the personal laptop what to do next to complete the **Jetpack Compose + Material 3 Expressive** migration.

## Current State (Clean & Buildable Offline)
- Project compiles cleanly with `./gradlew :app:assembleDebug --offline` (AGP `9.5.3`, ViewBinding, Material `1.10.0`).
- **Completed UI updates:**
  - `app/src/main/res/values/colors.xml` & `themes.xml`: M3 Expressive deep-teal palette (`#006A60`, `#F7FBF8`, `#EBF5F0`, `#FFAEA6`, `#ECEAE6`, `#D4EAE2`) and rounded key shapes.
  - `app/src/main/res/layout/activity_main.xml`: Reordered to match the target mockup — top toolbar (`Calc 1 | Calc 2 | + | History | ⋮`), rounded `adContainer` slot (`bg_ad_slot.xml`) below the toolbar, pale mint display card, `[A] [B] [C] [D]` variables row, 5×4 keypad, and 4-tab bottom navigation (`Calculator | Tools | Games | More` with `bg_nav_pill.xml`).
  - `app/src/main/java/in/bluetext/dualcalculator/GamesActivity.kt`: Catalog cleaned to 27 unique, accurately named games (one per real engine); warm cream M3 Expressive Game Center with featured hero carousel, category pills, 2-column Library grid, search, favorites, Profile tab, and once-a-day 1.2s tap-to-skip intro.
- **Why Compose wasn't enabled on the work laptop:**
  - A corporate proxy/firewall intercepted `plugins.gradle.org` and returned HTML instead of `compose-compiler-gradle-plugin-2.2.10.pom`.
  - Gradle files were reverted to stay clean and buildable offline.

## Next Steps on Personal Laptop (Unrestricted Network)
1. **Add `gradlePluginPortal()`** to `pluginManagement.repositories` in `settings.gradle.kts`.
2. **Update `gradle/libs.versions.toml`**:
   - Add `kotlin = "2.2.10"`, `activityCompose = "1.10.1"`, `composeBom = "2025.05.01"` (or latest stable supporting `androidx.compose.material3` 1.4.0+/1.5.0-alpha).
   - Add Compose libraries (`androidx-activity-compose`, `androidx-compose-bom`, `androidx-compose-ui`, `androidx-compose-ui-graphics`, `androidx-compose-ui-tooling-preview`, `androidx-compose-material3`).
   - Add plugin `kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }`.
3. **Update `build.gradle.kts`**: add `alias(libs.plugins.kotlin.compose) apply false`.
4. **Update `app/build.gradle.kts`**:
   - Apply `alias(libs.plugins.kotlin.compose)`.
   - Set `buildFeatures { viewBinding = true; compose = true }`.
   - Add the Compose dependencies.
5. **Run `./gradlew :app:assembleDebug` once while online** to cache all Compose artifacts into `~/.gradle/caches`.
6. **Test `./gradlew :app:assembleDebug --offline`** to verify offline builds work cleanly.
7. **Migrate `MainActivity` screen** to Jetpack Compose using `MaterialExpressiveTheme` (preserving all existing calculator logic, sessions, variables, history, AdMob banner, and 4-tab bottom navigation).
