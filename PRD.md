# Product Requirements Document (PRD): Universal Android Debloater (Android)

**Version:** 1.0  
**Target Platform:** Android (API 26+ / Android 8.0+, optimized for Android 12–16)  
**Tech Stack:** 100% Kotlin, Jetpack Compose, Material 3 Expressive  
**Inspiration:** [Universal Android Debloater Next Generation (UAD-ng)](https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation/)  
**Design Skill:** [material-expressive-skill](https://github.com/asimawdah/material-expressive-skill)

---

## 1. Executive Summary

**Universal Android Debloater (UAD Android)** is a native, rootless-first Android application built in **Kotlin** and **Jetpack Compose** with **Material 3 Expressive** design. Unlike desktop-only tools such as UAD-ng that require a PC and USB cable, UAD Android runs directly on the user's phone (via **Shizuku**, **Local Wireless ADB**, or **Root**), scans installed system packages, and clearly tells the user **what is safe to remove** and **what must not be removed** using the community-vetted `uad_lists.json` database.

---

## 2. Problem Statement

1. **PC Dependency:** UAD-ng is a desktop Rust GUI requiring a computer, ADB setup, and USB debugging. Most users want to debloat directly on their phone.
2. **Fear of Bricking / Bootloops:** Users don't know which `com.*` system packages are harmless carrier/OEM bloatware vs. critical OS components.
3. **Outdated / Cluttered UIs:** Existing on-device package managers look dated, lack clear "Safe vs. Do Not Remove" guardrails, and don't leverage modern Material 3 Expressive clarity and motion.

---

## 3. Goals & Non-Goals

### Goals
- **Clear Safety Guidance:** Prominently classify every package into **Safe to Remove** vs. **Do Not Remove** tiers with plain-English descriptions.
- **Rootless-First Execution:** Work without root using **Shizuku** (primary) or **on-device Wireless ADB** (Android 11+), with optional **Root (`su`)** fallback.
- **Reversible Operations:** Use `pm uninstall --user 0` and `pm disable-user` so packages can be restored (`cmd package install-existing` / `pm enable`) without factory resets.
- **Material 3 Expressive UI:** Use `MaterialExpressiveTheme`, `MotionScheme.expressive()`, expressive shapes, and purposeful visual hierarchy—keeping dense package lists clean and scannable.
- **Fast-Build MVP Architecture:** Clean single-module (or feature-packaged) Kotlin/Compose architecture ready for rapid implementation.

### Non-Goals
- Flashing custom ROMs, modifying `/system` partitions directly, or unlocking bootloaders.
- Replacing a full-featured app store or APK installer.

---

## 4. Visual Identity, Theme & App Icon

### 4.1 App Icon / Logo ("Expressive Gear")
- **Motif:** A **Gear** icon rendered in the **Material 3 Expressive** geometric style (matching the provided Sky-Blue & Deep-Teal expressive reference):
  - **Background (`ic_launcher_background`):** Soft Sky Blue (`#A3CEFF` / `#9ECBFF`) squircle/adaptive layer.
  - **Foreground (`ic_launcher_foreground`):** Deep Ocean Teal (`#006B94` / `#00709A`) **expressive 10-point scalloped gear** with soft rounded teeth and a clean circular center cutout (inspired by the scalloped badge in the reference artwork).
  - **Monochrome (`ic_launcher_monochrome`):** Single-color vector for Android 13+ themed icons.

### 4.2 Material 3 Expressive Theme (`material-expressive-skill`)
- **Theme Wrapper:** `MaterialExpressiveTheme` with `MotionScheme.expressive()` (spring-based physics for card expansion, filter chip transitions, and batch action toolbars).
- **Color System:**
  - **Brand / Default Expressive Palette** (derived from the icon):
    - `primary`: `#006B94` (Deep Ocean Teal)
    - `onPrimary`: `#FFFFFF`
    - `primaryContainer`: `#A3CEFF` (Soft Sky Blue)
    - `onPrimaryContainer`: `#001E2F`
    - `secondaryContainer`: `#CFE5FF`
    - `surface` / `surfaceContainer`: Clean tonal neutrals (`#F7FAFF` light / `#0E1419` dark)
  - **Dynamic Color Option:** Toggleable Material You (`dynamicLightColorScheme` / `dynamicDarkColorScheme` on Android 12+), defaulting to or offering the Brand Expressive Sky-Teal theme.
- **Semantic Safety Colors (High-Contrast, Accessible):**
  - **Safe to Remove (`Recommended`):** Emerald / Teal-Green (`#1B873F` / container `#D3F8DF`)
  - **Caution (`Advanced`):** Amber (`#B26A00` / container `#FFE8C2`)
  - **Risky (`Expert`):** Deep Orange (`#C64700` / container `#FFDBD0`)
  - **Do Not Remove (`Unsafe`):** Crimson Error (`#BA1A1A` / container `#FFDAD6`)
  - **Unlisted (`Unknown`):** Neutral Slate (`#5E6770` / container `#E2E8F0`)
- **Expressive Component Usage (Purposeful Restraint):**
  - Use `LargeFlexibleTopAppBar` for the main dashboard/explorer header.
  - Use `LoadingIndicator` (M3 Expressive morphing shape) during package scanning and batch operations.
  - Use a `HorizontalFloatingToolbar` (or expressive `SplitButton` + FAB) when packages are multi-selected for batch **Uninstall**, **Disable**, or **Restore**.
  - Keep individual package list rows **clean, flat, and scannable**—reserve expressive shape morphing and spring expansion for selected cards, safety banners, and action sheets.

---

## 5. Safety Classification System ("Safe to Remove" vs. "Don't Remove")

Data source: Synced & bundled **`uad_lists.json`** from [UAD-ng](https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation).

| Tier | UI Badge | Meaning | Default Action / Guardrail |
| :--- | :--- | :--- | :--- |
| **`Recommended`** | **Safe to Remove** | Carrier bloat, OEM duplicates, telemetry, pre-installed sponsor apps. Zero impact on OS stability. | Allowed with single-tap or batch selection. Highlighted in "Quick Clean". |
| **`Advanced`** | **Caution** | Minor/optional OS features (e.g., edge panels, lockscreen effects, device sharing). | Allowed with clear feature-loss warning in detail sheet. |
| **`Expert`** | **Risky** | Core-adjacent services & framework dependencies. | Requires explicit confirmation dialog explaining potential breakage. |
| **`Unsafe`** | **Do Not Remove** | Critical system packages (SystemUI, Dialer, Bluetooth/Wi-Fi HALs, Keyguard). Removing causes **bootloops** or loss of core phone functions. | **Locked by default.** Cannot be batch-selected. Unlocking requires enabling "Danger Zone" in Settings + double confirmation. |
| **`Unlisted`** | **Unknown** | Packages not present in `uad_lists.json` (e.g., user-installed apps or new OEM packages). | Hidden from "Safe" filters; shown with caution notice. |

---

## 6. Core Features & User Flows

### 6.1 Onboarding & Execution Backend Setup
- Detects available privilege backends in order:
  1. **Shizuku** (Recommended): Checks if Shizuku is installed, running, and authorized; one-tap permission request.
  2. **Wireless ADB (Local)**: Built-in pairing flow for Android 11+ (optional phase 2 if Shizuku is not used).
  3. **Root (`su`)**: Automatic fallback if device is rooted.
- If no backend is active, displays an expressive setup card with direct "Install/Open Shizuku" and "How it works" steps.

### 6.2 Safety Dashboard (Home)
- **Hero Summary Card:** Shows device model, Android version, active backend (Shizuku/Root), and counts for:
  - **Safe to Remove** (`Recommended` packages currently installed)
  - **Protected / Do Not Remove** (`Unsafe` packages safeguarded)
  - **Already Removed / Disabled** (count of user-debloated packages)
- **One-Tap "Review Safe Bloatware" CTA:** Filters directly to installed `Recommended` packages so beginners never accidentally touch `Unsafe` items.

### 6.3 Package Explorer (Main List)
- **Incremental Search:** Instant filtering by app name or `package.id` (e.g., `com.samsung.android.bixby`).
- **Filter Chips (Expressive Horizontal Row):**
  - Safety Tier: `All`, `Safe (Recommended)`, `Caution (Advanced)`, `Risky (Expert)`, `Do Not Remove (Unsafe)`, `Unknown`
  - Status: `Installed`, `Disabled`, `Uninstalled`
  - Origin/OEM: `OEM`, `Carrier`, `Google`, `AOSP`, `Misc`
- **List Item Design:**
  - App Icon + App Label + `package.id`
  - High-clarity **Safety Pill** (`Safe to Remove` / `Do Not Remove` / `Caution` / `Risky`)
  - Quick status indicator (`Enabled` / `Disabled` / `Uninstalled`)

### 6.4 Package Detail Bottom Sheet
- Plain-English **Description** from `uad_lists.json`.
- **Safety Verdict Banner:** Explicitly states *"Safe to remove — removing this will not affect system stability"* OR *"Do not remove — critical system component; removal may cause a bootloop"*.
- **Dependencies / Needed By:** Lists related packages if specified in `uad_lists.json`.
- **Actions:**
  - **Uninstall (User 0)** (`pm uninstall --user 0 <pkg>`) — reversible via Restore.
  - **Disable** (`pm disable-user --user 0 <pkg>`) — reversible via Enable.
  - **Restore / Enable** (`cmd package install-existing <pkg>` / `pm enable <pkg>`).

### 6.5 Snapshots (Backup & Restore)
- **Auto-Snapshot:** Automatically saves a timestamped snapshot before any batch debloat operation.
- **Manual Export / Import:** Save/load `.json` snapshots of uninstalled/disabled packages to restore selections after an OTA system update or migrate to a new phone.

### 6.6 Database Sync & Offline Support
- Bundles a verified snapshot of `uad_lists.json` inside `assets/` for 100% offline use out of the box.
- Optional "Check for List Updates" button in Settings to fetch the latest `uad_lists.json` from UAD-ng GitHub releases/raw repo and cache it locally.

---

## 7. Technical Architecture (Kotlin + Jetpack Compose)

### 7.1 Tech Stack
- **Language:** Kotlin 2.x
- **UI:** Jetpack Compose BOM (with `androidx.compose.material3` Expressive APIs), Material Icons Extended, Adaptive/Edge-to-Edge (`enableEdgeToEdge()`).
- **Architecture:** Clean MVVM + Unidirectional Data Flow (UDF) with `StateFlow`.
- **Concurrency:** Kotlin Coroutines & Flow (`Dispatchers.IO` for `PackageManager` & Shizuku shell execution).
- **DI:** Hilt (or lightweight manual/Koin container for fast build).
- **Persistence:**
  - `kotlinx.serialization` for parsing `uad_lists.json` and Snapshot JSON files.
  - `androidx.datastore:datastore-preferences` for user settings (theme mode, "Unlock Expert/Unsafe" toggle, last sync timestamp).
- **Privilege / Shell Execution:**
  - `dev.rikka.shizuku:api` & `dev.rikka.shizuku:provider` (Shizuku SDK)
  - `IPackageManager` / `pm` & `cmd package` command runner abstraction (`ShellExecutor` interface with `ShizukuExecutor`, `RootExecutor`, `DemoMockExecutor` for UI previews/testing).

### 7.2 Project Structure (Fast-Build Single Module)
```text
app/src/main/java/com/uad/android/
├── MainActivity.kt
├── UadApplication.kt
├── data/
│   ├── model/
│   │   ├── PackageInfoModel.kt      # Installed app + UAD metadata + SafetyTier
│   │   ├── SafetyTier.kt            # RECOMMENDED, ADVANCED, EXPERT, UNSAFE, UNLISTED
│   │   ├── UadListEntry.kt          # kotlinx.serialization model for uad_lists.json
│   │   └── SnapshotModel.kt         # Backup/restore snapshot schema
│   ├── repository/
│   │   ├── UadListRepository.kt     # Loads bundled/cached uad_lists.json
│   │   ├── PackageRepository.kt     # Queries PackageManager (incl. MATCH_UNINSTALLED_PACKAGES)
│   │   └── SnapshotRepository.kt    # Export/Import JSON snapshots
│   └── shell/
│       ├── ShellExecutor.kt         # Interface: uninstall, disable, enable, restore
│       ├── ShizukuShellExecutor.kt  # Shizuku UserService / IPackageManager
│       └── RootShellExecutor.kt     # su fallback
├── ui/
│   ├── theme/
│   │   ├── Color.kt                 # Sky-Blue & Deep-Teal + Safety semantic colors
│   │   ├── Type.kt                  # Expressive typography scale
│   │   └── Theme.kt                 # MaterialExpressiveTheme + MotionScheme.expressive()
│   ├── components/
│   │   ├── ExpressiveGearIcon.kt    # Reusable vector/canvas gear logo
│   │   ├── SafetyBadge.kt           # Safe to Remove / Do Not Remove pills
│   │   ├── PackageRow.kt            # Clean scannable row
│   │   └── PackageDetailSheet.kt    # ModalBottomSheet with verdict & actions
│   ├── screens/
│   │   ├── DashboardScreen.kt       # Safety overview + Shizuku status
│   │   ├── ExplorerScreen.kt        # Search, filter chips, batch FloatingToolbar
│   │   ├── SnapshotsScreen.kt       # Backup/Restore history
│   │   └── SettingsScreen.kt        # Theme, Danger Zone lock, List sync
│   └── navigation/
│       └── UadNavHost.kt
└── res/
    └── drawable/
        ├── ic_launcher_background.xml  # Soft Sky Blue (#A3CEFF)
        └── ic_launcher_foreground.xml  # Deep Teal (#006B94) Expressive Gear
```

---

## 8. Fast-Build Implementation Plan

| Phase | Scope | Key Deliverables |
| :--- | :--- | :--- |
| **Phase 1: Foundation & Theme** | Gradle setup, `MaterialExpressiveTheme`, Sky-Teal Gear Adaptive Icon, `uad_lists.json` parser. | Compilable Android app with Expressive theme, Gear launcher icon, and bundled UAD list. |
| **Phase 2: Package Scanner & UI** | `PackageRepository` (including uninstalled-for-user-0 packages), Dashboard, Explorer, Search/Filters, Detail Sheet. | Full read-only browser showing **Safe to Remove** vs **Do Not Remove** for every app on the phone. |
| **Phase 3: Shizuku & Root Execution** | `ShizukuShellExecutor` + `RootShellExecutor`, batch selection + `HorizontalFloatingToolbar`, safety confirmations. | Working Uninstall, Disable, and Restore operations with `Unsafe` lock guardrails. |
| **Phase 4: Snapshots & Polish** | Auto-snapshot before batch actions, JSON export/import, OTA list sync, edge-to-edge & motion polish. | Production-ready APK. |

---

## 9. Success Metrics & Safety Guarantees
- **Zero accidental `Unsafe` removals:** `Unsafe` packages cannot be batch-selected and require explicit opt-in + double confirmation.
- **100% Reversible Actions:** Every uninstall/disable uses user-0 semantics (`--user 0`) and is logged in a restoreable snapshot.
- **Fast Cold Start:** Bundled `uad_lists.json` parses in < 300ms on background dispatcher with `LoadingIndicator` feedback.
