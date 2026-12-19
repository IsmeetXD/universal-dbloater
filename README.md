<div align="center">
  <img src="docs/images/app_icon.svg" width="96" height="96" alt="UAD Android Logo" />
  <h1>Universal Android Debloater (UAD Android)</h1>
  <p>
    A native, rootless-first Android debloater built in <strong>Kotlin</strong>, <strong>Jetpack Compose</strong>, and <strong>Material 3 Expressive</strong>, inspired by <a href="https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation/">Universal Android Debloater Next Generation (UAD-ng)</a>.
  </p>
</div>

Scan system and OEM packages directly on your phone, see clearly **what is safe to remove** vs. **what must not be removed**, and perform reversible user-0 (`--user 0`) operations without a PC.

---

## Demo Walkthrough

<div align="center">
  <img src="docs/images/demo.gif" width="320" alt="UAD Android Demo Walkthrough" />
</div>

1. **Enable Developer Options & USB Debugging:** Go to **Settings → About phone** and tap **Build number** 7 times, then open **Settings → System → Developer options** and enable **USB debugging** (and **Wireless debugging** for rootless setup).
2. **Start Shizuku:** Open **Shizuku** and start it via Wireless Debugging (or ADB).
3. **Debloat Safely:** Open **UAD Android**, tap **Authorize** to grant Shizuku permission, select your vendor on the **Home** tab (or use **Review Safe Bloatware** in **Explorer**) to disable or uninstall safe-to-remove apps.

---

## Screenshots

| Home Dashboard | Package Explorer | Package Detail Sheet | Settings & Guardrails |
| :---: | :---: | :---: | :---: |
| <img src="docs/images/dashboard.png" width="210" alt="Home Dashboard" /> | <img src="docs/images/explorer.png" width="210" alt="Package Explorer" /> | <img src="docs/images/detail_sheet.png" width="210" alt="Package Detail Sheet" /> | <img src="docs/images/settings.png" width="210" alt="Settings" /> |

---

## Features

- **Clear Safety Classification (`uad_lists.json`)**
  - **Safe to Remove (`Recommended`):** Carrier bloat, OEM duplicates, telemetry, and pre-installed sponsor apps.
  - **Caution (`Advanced`):** Optional OEM/OS features with clear descriptions.
  - **Risky (`Expert`):** Core-adjacent services; requires explicit confirmation.
  - **Do Not Remove (`Unsafe`):** Critical system components (e.g., `SystemUI`, Telephony, Settings). Locked by default and excluded from batch selection unless **Danger Zone** is unlocked in Settings.
  - **Unknown (`Unlisted`):** Packages not present in `uad_lists.json`.
- **Rootless-First Execution**
  - **Shizuku (Primary):** Uses Shizuku `UserService` (`IShellService.aidl`) to execute `pm uninstall --user 0`, `pm disable-user --user 0`, `pm enable`, and `cmd package install-existing`.
  - **Root (`su`) Fallback:** Automatic fallback on rooted devices.
  - **Read-Only Mode:** Browse, search, and inspect all installed/debloated packages even before connecting a backend.
- **Package Explorer & Detail Sheet**
  - Instant search by app label or `package.id`, filter chips for Safety Tier, Status (`Enabled`, `Disabled`, `Uninstalled`), and Origin (`OEM`, `Carrier`, `Google`, `AOSP`, `Misc`).
  - Long-press multi-select with `HorizontalFloatingToolbar` for batch Disable, Uninstall, and Restore.
  - Detail bottom sheet with plain-English descriptions, safety verdict banners, and `dependencies` / `neededBy` chips.
- **Snapshots & OTA List Sync**
  - Automatic timestamped JSON snapshot before batch debloat operations.
  - Manual snapshot creation, JSON import/export via Android Storage Access Framework, and one-tap restore.
  - Bundled offline `app/src/main/assets/uad_lists.json` plus optional **Check for List Updates** in Settings.

---

## Tech Stack

- **Language:** Kotlin (AGP 9.1.1 built-in Kotlin, JVM 17)
- **UI:** Jetpack Compose, Material 3 Expressive (`MaterialExpressiveTheme`, `MotionScheme.expressive()`, `LoadingIndicator`, `HorizontalFloatingToolbar`)
- **Architecture:** MVVM + Unidirectional Data Flow (`StateFlow`)
- **Persistence & Serialization:** `kotlinx.serialization`, `androidx.datastore:datastore-preferences`
- **Privileged Execution:** `dev.rikka.shizuku:api` & `dev.rikka.shizuku:provider` (v13.1.5)

---

## Project Structure

```text
app/src/main/
├── aidl/com/uad/android/data/shell/
│   └── IShellService.aidl
├── assets/
│   └── uad_lists.json
├── java/com/uad/android/
│   ├── MainActivity.kt
│   ├── UadApplication.kt
│   ├── data/
│   │   ├── model/        # PackageInfoModel, SafetyTier, UadListEntry, SnapshotModel
│   │   ├── repository/   # UadListRepository, PackageRepository, SnapshotRepository, PreferencesRepository
│   │   └── shell/        # ShellExecutor, ShizukuShellExecutor, ShizukuUserService, RootShellExecutor, DemoMockExecutor
│   └── ui/
│       ├── MainViewModel.kt
│       ├── components/   # ExpressiveGearIcon, SafetyBadge, PackageRow, PackageDetailSheet
│       ├── navigation/   # UadNavHost
│       ├── screens/      # DashboardScreen, ExplorerScreen, SnapshotsScreen, SettingsScreen
│       └── theme/        # Color, Type, Theme
└── res/                  # Adaptive "Expressive Gear" launcher icon & resources
```

---

## Build & Test

### Prerequisites
- Android SDK (`compileSdk = 36`, `minSdk = 26`)
- JDK 17+ (built with Gradle 9.3.1 wrapper)

### Run Unit Tests
```bash
./gradlew testDebugUnitTest
```

### Build Debug APK
```bash
./gradlew assembleDebug
```
The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

### Build Release APK (Minified with R8)
Generate a signing keystore once (`app/release.jks` is gitignored), then build:
```bash
keytool -genkeypair -v -keystore app/release.jks -alias uad -keyalg RSA -keysize 2048 -validity 10000
./gradlew assembleRelease
```

### Run Instrumented UI Tests
```bash
./gradlew connectedDebugAndroidTest
```

### Install on Connected Device / Emulator
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.uad.android/.MainActivity
```

---

## License & Credits

- Safety classifications sourced from [Universal Android Debloater Next Generation (UAD-ng)](https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation/).
- Product specification in [PRD.md](PRD.md).
