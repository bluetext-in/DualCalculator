# AGENTS.md — Rules for AI agents working on DualCalculator

## 1. Before any task
- Read this file, then the files you will change. Do not rely on README.md (it is outdated).
- Ask before: design/UI changes, adding/removing a dependency, changing minSdk/targetSdk,
  adding/removing permissions, deleting code, renaming tool IDs.

## 2. Tool catalog (single source of truth)
- core/tools/registry/ToolRegistry.kt is the ONLY list of tools.
- Every tool has exactly one status: LIVE, PLACEHOLDER, NEEDS_LIBRARY, HIDDEN.
- LIVE only if: registered + routed + built + opened on a device/emulator with a real file.
- Tool IDs: use the exact style already in ToolRegistry.kt. Never introduce a second style.
  Never rename an existing ID (breaks Pinned/Recent).
- Unknown or unrouted IDs must open a "Coming soon" screen. Never fall through to another tool.
- New routeIds must be added to ToolRoutes.kt; ToolRoutesTest enforces it.

## 3. Dependencies
- Default: Kotlin + Android SDK + existing AndroidX only.
- Any new library needs approval. Allowed licenses: Apache-2.0, MIT, BSD, EPL-2.0.
  Never AGPL/GPL (e.g., iText, MuPDF).
- Reject Java libraries that use java.awt, javax.imageio or StAX (not on Android).
- Do not commit Gradle caches, release APK/AAB, fullcode.txt, .idea/ or secrets.

## 4. Files, memory, threads
- Read via the system pickers (OpenDocument / OpenMultipleDocuments). No new storage permissions.
- Save via MediaStore (Pictures/Downloads) or CreateDocument. Never write File paths to public folders.
- All file, bitmap and PDF work runs off the main thread (Dispatchers.IO), with a progress state.
- Stream large files; never readBytes() a whole file. Decode bitmaps with sampling.
  Respect EXIF orientation.
- PDF: PdfRenderer/PdfDocument work on API 24+. Android 15 PdfRenderer features must be gated:
  SDK_INT >= 35, or SDK_INT >= 31 && SdkExtensions.getExtensionVersion(S) >= 13.

## 5. Verification (required before saying "done")
- Run: ./gradlew :app:assembleDebug testDebugUnitTest — paste the real result.
- New pure-Kotlin logic (PDF writer, TIFF writer, parsers) needs JVM unit tests.
- Never say "verified", "working" or "pushed" without command output that proves it.
- Device test comes before commit when the change affects UI.
- Pre-approved commits are conditional: if ANY listed PASS criterion is unmet or skipped, do not commit; report and stop.

## 6. Git
- Always run git with `PATH="/opt/homebrew/bin:/usr/local/bin:$PATH"` (git-lfs hooks).
- Before claiming "pushed": run git status and git log origin/master..HEAD.
  Report uncommitted, untracked and unpushed items separately, and ask what to commit.

## 7. Report format (every task)
- Files changed · What was verified (command + result) · What was NOT verified · Risks · Next step.

## 8. Known issues (fix before adding tools)
1. [FIXED in 4af1e84] Dead code after `return` in `MainActivity.onCreate` removed; extracted `MainActivityAdSlot.kt` and `MainToolRouter.kt`.
2. [FIXED in a96a713, 353d793] Compose ad slot uses R.string.admob_banner_unit_id (debug = test ID); MobileAds init once; load result logged under tag DCAds.
3. [FIXED in 86f9bcf] Unknown tool IDs open GST.
4. Release build has isMinifyEnabled = false.
5. MANAGE_EXTERNAL_STORAGE / READ_MEDIA_* need review against Play policy.
6. README.md was refreshed in `ddab6bf` (re-check tool/game counts before the next Play Store release).
7. [FIXED in 4af1e84] Dead XML/branch code in `MainActivity` removed (`ToolsAndSheets.kt` trimmed to enums; `CalculatorPaneController.kt` deleted).
8. Two different 'Coming soon' dialogs: ToolsScreen infoTool (Compose M3, Pin Tool) and MainActivity fallback (appcompat, OK). Unify later.
9. img.filters offers only None/B&W/Sepia/Invert.
10. img_to_pdf (ImagesToPdfTool) still uses File writes to public Downloads, runs on the main thread and decodes full-size images. Fix later.
11. [FIXED in b1f964d] Hardware key events crashed MainActivity (primaryPane lateinit).
12. [FIXED in 339a88b] Compose calculator ignores hardware keyboard input (keys are guarded, not handled).
13. [FIXED in a48e079] Landscape calculator layout updated to proportional adaptive layout across portrait and landscape.
14. No User Messaging Platform consent flow. Needs approval (new dependency) before serving ads in Europe/UK.
15. Never load production ad units on emulators or test devices; debug builds must use the test ID.
16. DCAds Log.i/Log.w lines also ship in release builds (harmless; review before launch).
17. Debug banner fails on emulator-5558 with code=0 'Unable to obtain a JavascriptEngine'; Test Ad rendering is unverified until tested on a physical device.

## 9. Current status & architecture snapshot (2026-12-31)
- **Version:** `versionCode = 9`, `versionName = "1.0.8"` (`minSdk = 24`, `targetSdk = 37`). Last committed release bump is `8cc04c1`; signed 1.0.7 (`versionCode 8`) release was tagged/pushed in `3a62ba8`.
- **Codebase convention:** All **243** Kotlin files under `app/src/main/java/` are **`<= 200` lines** (`0` files over 200 lines; max is `DualCalcTheme.kt` at 200 lines). Keep new and edited files under 200 lines by splitting into cohesive sibling files in the same package (`internal` extension functions, `*Consts.kt`, `*Paints.kt`, `*Models.kt`).
- **Completed refactor (`4af1e84`):**
  - Removed dead legacy XML/unused code from `MainActivity.kt`, `VaultActivity.kt`, `GamesActivity.kt`, and `ToolsAndSheets.kt`; deleted unused `CalculatorPaneController.kt`.
  - Split Calculator host/UI (`ComposeCalculatorHost.kt`, `MainScreen.kt`), Tools (`ToolsScreen.kt`, `ToolActivity.kt`, `Quick/Pdf/Image/Extra/Device/ArchiveToolsActivity.kt`, `MediaToolsActivity.kt`, `VariablesActivity.kt`, `CalculatorSheets.kt`), Files (`FilesHomeScreen.kt`), Vault/Locker (`VaultActivity.kt`, `LockerHomeScreen.kt`), core math/storage/registry (`ToolMath.kt`, `ExpressionEvaluator.kt`, `VaultStorage.kt`, `ToolRegistry.kt`), Games Hub (`GamesActivity.kt`), `GameAudioEngine.kt`, and all 25 game views under `games/`.
  - Routed Vault decoy mode to Compose `LockerHomeScreen` (`onUnlocked(isDecoy = true)`) and updated Vault pickers to bump `lockerVersion.intValue++`.
- **Games Center (`GamesCatalog.kt` & `GamesLauncher.kt`):**
  - **27 live cataloged games** across Board (6), Puzzle (6), Sort (1), Word (4), Card (1), Arcade (9).
  - **6 built & wired engines not yet listed in `GamesCatalog.kt`:** `BREAKER` (`BrickBreakerSpecView`), `SKYHOP` (`AsteroidsFieldView`), `REFLEX` (`ArrowDuelView`), `SNAKE` (`SnakeView`), `SWAT` (`SwatView`), `MEMORY` (`MemoryView`).
- **Vault security:** Never enter, guess, capture, echo, or reset the user's locker password.
- **Last verified (`4af1e84`):**
  - `:app:assembleDebug :app:testDebugUnitTest` → `Build finished successfully.` (`62 PASSED`).
  - `:app:installDebug` + smoke test on `emulator-5554` (`APP_PID=8607`): Calc `5+5=10`, Tools (`60 ready · 25 soon`), Files, `GamesActivity`, and `Wood Block` launched with `LOGCAT_EXIT=0 FATAL_COUNT=0`.
- **Still unverified / next candidates:**
  - Verify unlocked `VaultActivity` flows, decoy mode, import/restore, and security dialog on device (user enters password locally).
  - Smoke-test remaining 24+ split games (including landscape) and verify AdMob Test Ad rendering on a physical device.
  - Decide whether to add the 6 uncataloged game engines to `GamesCatalog.kt` (33 total games).
  - Fix remaining §8 items (`isMinifyEnabled = false`, Play policy permission review, UMP consent, `ImagesToPdfTool`, unifying "Coming soon" dialogs).
