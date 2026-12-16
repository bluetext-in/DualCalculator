<div align="center">
  <img src="playstore-assets/feature_banner.jpg" alt="DualCalculator Hero Banner" width="100%" />

  # DualCalculator by BlueText
  **A fast, Material 3 Expressive dual-pane & multi-session calculator for shopkeepers, students, and everyday counters.**

  [![Live Web & Windows PWA](https://img.shields.io/badge/Web%20%26%20Windows%20PWA-dualcalculator.app.bluetext.in-005C55?style=for-the-badge)](https://dualcalculator.app.bluetext.in/)
  [![Latest Release](https://img.shields.io/github/v/release/bluetext-in/DualCalculator?style=for-the-badge&color=0F766E)](https://github.com/bluetext-in/DualCalculator/releases)
  [![Android](https://img.shields.io/badge/Android-API%2024%2B-15803D?style=for-the-badge)](https://github.com/bluetext-in/DualCalculator/releases/latest)
</div>

---

## Screenshots

| Main Calculator | Variables & Store (`STO`) | Sessions & 22 Tools Drawer | Full-Screen Tool Page |
| :---: | :---: | :---: | :---: |
| <img src="playstore-assets/screen_1_main.png" width="210" alt="Main Calculator" /> | <img src="playstore-assets/screen_2_variables.png" width="210" alt="Variables & Store" /> | <img src="playstore-assets/screen_3_drawer.png" width="210" alt="Drawer" /> | <img src="playstore-assets/screen_4_tool.png" width="210" alt="Tool Page" /> |

---

## Why DualCalculator?

- **Multi-Session & Dual-Pane**: Run multiple independent calculator sessions (`Calc 1`, `Calc 2`, …) with swipeable tabs on phones and side-by-side split view on tablets/desktops.
- **Shared Variables & `STO`**: Store any result into `A`, `B`, `C`, `D`, or custom named variables with optional notes, and reuse them across any session.
- **22 Built-in Tools (Android & Web Parity)**: Full-screen tool pages with 4 tailored templates (**Finance**, **Converter**, **Health**, **Math**), live emoji & mood feedback, **Save to History**, and **Insert to Calc**.
- **Master History & CSV Export**: Filterable receipt-style history across all sessions with multi-select delete, copy, share, and CSV export.
- **Keyboard, Mouse & Gamepad Ready**: Full hardware keyboard shortcuts, D-pad/joystick navigation, and high-contrast focus rings.
- **Offline-First**: Works 100% offline on Android and as an installable Web/Windows PWA.

---

## 22 Built-in Tools

| Category | Tools |
| :--- | :--- |
| **Finance & Business** | GST Tax & Margin, Loan & EMI, Mortgage, Simple & Compound Interest, Discount & Percentage, Profit & Margin, Unit Price, Salary & Hourly Pay, SIP Calculator, ROI Calculator, Inflation Calculator, Credit Card Payoff |
| **Converters & Everyday** | Currency Converter (offline reference rates), Unit Converter, Date & Age, Tip & Bill Splitter, Fuel Cost, Electricity Bill |
| **Health & Fitness** | BMI Calculator, BMR & TDEE |
| **Math** | Quadratic Solver, Aspect Ratio |

---

## Build & Test

### Android
```bash
./gradlew assembleDebug testDebugUnitTest
```

### Web / Windows PWA
Open [web/index.html](web/index.html) or run the Node parity tests:
```bash
node web/test-tools.mjs
```

---

<div align="center">
  Built by <a href="https://bluetext.in">BlueText</a> · <a href="https://dualcalculator.app.bluetext.in/">Launch Web App</a> · <a href="https://github.com/bluetext-in/DualCalculator/releases">Download APK / AAB</a>
</div>
