# DualCalculator

**DualCalculator** is an all-in-one Android utility built with **Kotlin** and **Jetpack Compose (Material 3 Expressive)** by **[BlueTEXT.in](https://bluetext.in)** (`in.bluetext.dualcalculator`).

---

## Features

### 🧮 Multi-Session Calculator
- Independent tabs (`Calc 1`, `Calc 2`, `+` new sessions, long-press to rename/delete)
- Full persistence across restarts (sessions, variables, and history via `CalculatorStorage`)
- Two-column **landscape layout** with flexible keypad, scientific row, and variable chips
- Hardware keyboard support (`FocusRequester` + `onPreviewKeyEvent`)
- History & Export dialog with combined `Σ`, CSV export, and share

### 🔒 Private Locker (Vault)
- Hidden behind a secret calculator trigger code (`=`) and pull-down gesture on the keypad
- Password, optional decoy (panic) password, biometric/device lock, and auto-lock settings
- **Compose `LockerHomeScreen`** mirroring Files:
  - 2-row category tile grid (`All`, `Photos`, `Videos`, `Music`, `Files`, `Contacts`, `Notes`, `Recycle Bin`)
  - Auto-collapsing header & search bar on scroll for a full-screen gallery/file experience
  - **Locker Storage** card comparing Locker usage vs device free space
  - Soft-delete **Recycle Bin** with **Restore** and **Empty Bin**
  - **Contacts** (zero-permission `ACTION_PICK` phone import, Call/SMS/Copy/Export vCard, multi-select checkboxes, full contact detail card)
  - **Notes & Passwords** (save private notes, text/messages, or masked passwords with show/hide eye toggle)

### 📁 Files Manager
- **Quick Access** & **Phone** storage tabs with breadcrumbs, search, sort sheet (Asc/Desc), multi-select, and Recycle Bin
- Image and video thumbnail previews

### 🧰 Tools Hub & Games
- 85-tool catalog in `ToolRegistry.kt` (60 routed across Image Studio, PDF Tools, Archive Tools, Device Tools, Text/Extra Tools, Quick Tools, and Finance/Unit Calculators; 25 scheduled in later phases with a clear "Coming soon" dialog)
- **Image Studio:** off-main-thread sampled decoding, EXIF orientation fix, Resize (aspect ratio lock + 40 MP memory guard), Filters (`None`, `B&W`, `Sepia`, `Invert`), format convert (`JPEG`/`PNG`/`WEBP`), and MediaStore saving on API 29+
- Built-in **Games** section

---

## Tech Stack
- **Language:** Kotlin
- **UI:** Jetpack Compose, Material 3 Expressive
- **Min / Target / Compile SDK:** `24` / `37` / `37`
- **Current Version:** `1.0.6` (`versionCode = 7`)
- **Tests:** JVM unit tests (`./gradlew :app:assembleDebug testDebugUnitTest`)

---

## Building
```bash
./gradlew :app:assembleDebug testDebugUnitTest
```
Signed release artifacts live in `app/release/` (`app-release.aab`, `app-release.apk`).

---

## License
© 2026 BlueTEXT.in. All rights reserved.
