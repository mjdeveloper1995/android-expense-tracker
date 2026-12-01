<div align="center">

# 💸 Pocket Ledger

**An offline-first expense tracker for Android, built with Kotlin, Jetpack Compose, Room, Hilt and Clean Architecture.**

[![CI](https://github.com/mjdeveloper1995/android-expense-tracker/actions/workflows/ci.yml/badge.svg)](https://github.com/mjdeveloper1995/android-expense-tracker/actions/workflows/ci.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Min SDK](https://img.shields.io/badge/minSdk-26-3DDC84?logo=android&logoColor=white)
![License](https://img.shields.io/badge/license-MIT-7c3aed)

</div>

<p align="center">
  <img src="docs/screenshots/showcase.png" alt="Pocket Ledger screens: dashboard with charts, transactions with search, add transaction, monthly budgets, dark mode" width="100%"/>
</p>

Track what you spend and earn, see where the money goes, and set monthly budgets. No account, no network, no tracking: everything lives in a local Room database and the UI updates itself from reactive `Flow`s.

## ✨ Features

| | Feature |
| :---: | --- |
| 📊 | **Dashboard**: monthly balance, income vs spent, savings rate, animated donut by category and a 6-month trend chart (both drawn by hand on a Compose `Canvas`) |
| 🧾 | **Transactions**: grouped by day with daily totals, search by note or category, expense/income filter, swipe to delete with **Undo** |
| ➕ | **Add / edit** in seconds: amount with validation, category grid, date picker (no future dates), note |
| 🎯 | **Budgets** per category: progress bars turn amber at 80 % and red when you go over, sorted by urgency |
| 💱 | INR (with lakh/crore grouping: ₹12,34,567), USD, EUR, GBP |
| 🌗 | Light, dark or system theme, edge-to-edge |
| 📤 | **Export to CSV** through the share sheet (spreadsheet formula injection is neutralised) |
| 🧪 | **Demo data**: six months of realistic samples in one tap, so you can explore right away |

## 📱 Screens

| Dashboard | Transactions | Add | Budgets | Dark | Settings |
| :---: | :---: | :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/01_dashboard.png" width="140"/> | <img src="docs/screenshots/02_transactions.png" width="140"/> | <img src="docs/screenshots/03_add_transaction.png" width="140"/> | <img src="docs/screenshots/04_budgets.png" width="140"/> | <img src="docs/screenshots/05_dashboard_dark.png" width="140"/> | <img src="docs/screenshots/07_settings_dark.png" width="140"/> |

<details>
<summary>▶️ Quick tour (GIF)</summary>
<p align="center"><img src="docs/screenshots/demo.gif" width="300"/></p>
</details>

Screenshots are rendered from the real composables with [Roborazzi](https://github.com/takahirom/roborazzi) on the JVM (`./gradlew :app:recordRoborazziDebug`), so they always match the code.

## 🏗️ Architecture

Clean Architecture split into Gradle modules. Feature modules never see each other or the database; they talk to repository **interfaces** in `core:domain`.

```mermaid
graph TD
    app[":app<br/>MainActivity · NavHost · bottom bar"]
    subgraph features
        dashboard[":feature:dashboard"]
        transactions[":feature:transactions"]
        budgets[":feature:budgets"]
        settings[":feature:settings"]
    end
    designsystem[":core:designsystem<br/>theme · charts · components"]
    data[":core:data<br/>repositories · DataStore · demo data"]
    database[":core:database<br/>Room entities · DAOs"]
    domain[":core:domain<br/>repository contracts · money · summaries · CSV"]
    model[":core:model<br/>pure Kotlin models"]

    app --> features
    app --> data
    features --> designsystem
    features --> domain
    designsystem --> domain
    data --> domain
    data --> database
    database --> model
    domain --> model
```

| Layer | What's inside |
| --- | --- |
| **UI** | Jetpack Compose + Material 3. Each screen is a stateless `XxxScreen(state, callbacks)` plus a thin `XxxRoute` that wires the `@HiltViewModel`. One-off events (snackbars, share sheet) go through a `Channel`. |
| **State** | `StateFlow` built with `combine` / `flatMapLatest` and `stateIn(WhileSubscribed(5s))`. UI state mapping is a pure function, reused by previews and screenshot tests. |
| **Domain** | Plain Kotlin/JVM: repository interfaces, `LedgerMath`, `BudgetMath`, `EntryGrouping`, `MoneyFormatter`, `AmountParser`, `CsvExporter`. Money is always `Long` minor units, never `Double`. |
| **Data** | Room (foreign keys, indices, exported schema, `@Upsert`, `@Relation`), DataStore Preferences, an injectable `java.time.Clock` so "today" is testable. |
| **Build** | Version catalog + convention plugins in `build-logic/`, KSP, type-safe Navigation Compose routes, R8 for release (≈ 2 MB APK). |

## 🧪 Tests

46 tests, all on the JVM, run on every push by GitHub Actions:

- **Domain** (plain JUnit): money formatting incl. Indian grouping, amount parsing, monthly summaries, budget health, day grouping, CSV escaping
- **Database** (Robolectric + in-memory Room): ordering, inclusive date ranges, Flow re-emission, foreign keys, upserts
- **ViewModels** (fakes + Turbine): dashboard month navigation, editor validation and editing, search/filter, delete + undo, budgets, settings export
- **Screenshots** (Roborazzi): every screen renders in light and dark

```bash
./gradlew testDebugUnitTest      # everything
./gradlew :app:lintDebug
```

## 🚀 Getting started

Requirements: Android Studio (latest stable) or JDK 17+ with the Android SDK.

```bash
git clone https://github.com/mjdeveloper1995/android-expense-tracker.git
cd android-expense-tracker
./gradlew :app:installDebug
```

Open the app and tap **Load demo data** to explore with six months of sample transactions.

## 🧰 Tech stack

Kotlin 2.4 · Jetpack Compose (BOM 2026.11) · Material 3 · Navigation Compose (type-safe) · Hilt · Room · DataStore · Coroutines & Flow · kotlinx.serialization · JUnit · Turbine · Robolectric · Roborazzi · GitHub Actions

## 👋 Need an app like this?

I'm **Mayur Jain**, a Senior Mobile Developer with 10+ years of building Android (Kotlin, Java) and Flutter apps that real people use every day.

- 🌐 [mayur-bio.web.app](https://mayur-bio.web.app)
- 💼 [LinkedIn](https://www.linkedin.com/in/mayurjain-mobile)
- ✉️ mjdeveloper.ind@gmail.com

Also see: [Flutter Realtime Chat](https://github.com/mjdeveloper1995/flutter-realtime-chat), a production-style Flutter + Firebase chat app.

## 📄 License

[MIT](LICENSE)
