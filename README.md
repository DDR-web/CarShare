<div align="center">

<img src="docs/logo.png" width="128" height="128" alt="CarShare Logo" />

# CarShare

**Real-time shared car Android app built with Kotlin, Jetpack Compose & Firebase Spark**

[![License: MIT](https://img.shields.io/badge/license-MIT-10B981?style=flat-square)](LICENSE)
[![Language: Kotlin](https://img.shields.io/badge/language-Kotlin-7F52FF?style=flat-square)](https://kotlinlang.org/)
[![UI: Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square)](https://developer.android.com/compose)
[![Backend: Firebase Spark](https://img.shields.io/badge/backend-Firebase%20Spark-FFCA28?style=flat-square&logoColor=black)](https://firebase.google.com/)
[![Platform: Android 8.0+](https://img.shields.io/badge/platform-Android%208.0%2B-3DDC84?style=flat-square)](https://www.android.com/)

</div>

---

**CarShare** is an open-source Android app for sharing a car among family members, siblings, roommates, or friends — with real-time bookings, interactive fuel/battery gauge, smart GPS / Bluetooth Smart Tag location tracking, background booking notifications, 4 custom themes, and instant QR-code group pairing.

It runs **100% on Firebase Spark (free tier, no credit card required)** using a **Bring Your Own Firebase (BYOF)** setup, and supports **multiple completely isolated car groups** on a single Firebase project.

---

## Screenshots

| Standard | Dark Blue | Yellow OLED | Princess | Analog Fuel Gauge |
| :---: | :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/theme_standard.jpg" width="175" alt="Standard Theme" /> | <img src="docs/screenshots/theme_dark_blue.jpg" width="175" alt="Dark Blue Theme" /> | <img src="docs/screenshots/theme_yellow_oled.jpg" width="175" alt="Yellow OLED Theme" /> | <img src="docs/screenshots/theme_princess.jpg" width="175" alt="Princess Theme" /> | <img src="docs/screenshots/fuel_gauge.jpg" width="175" alt="Analog Fuel Gauge" /> |

---

## Key Features

- **Real-Time Shared Schedule**: Continuous 1:1 horizontal date scroller, daily timeline with live "Now" indicator, color-coded driver pills, and midnight (`00:00`) booking support.
- **Usage Statistics & Leaderboard**: Interactive donut ring chart and per-driver usage bar chart showing hours driven, booking counts, and synced profile avatars/photos across Month, Year, and All Time filters.
- **QR Code & 6-Character Group Pairing**: Create a car group in seconds and invite other drivers via QR code (powered by Google Code Scanner — **no camera permission required**) or 6-character code.
- **Multi-Group Isolation on One Firebase**: Host multiple independent cars/families on the same free Firebase project. Strict [Firestore Security Rules](firestore.rules) isolate each group (`groups/{groupId}`) so members can only read and write their own car's data.
- **Fuel & EV Battery Tracking**: Interactive touch/drag **Analog Fuel Gauge** for petrol/diesel cars, animated **refueling/draining tank** and **charging/discharging battery** transitions with live deltas and crisp hardware haptic feedback.
- **In-App Auto-Updater**: Automatically checks GitHub Releases for newer versions (plus manual check in Settings), downloads updates with an animated car progress bar, and launches the Android installer while preserving your Firebase setup and data.
- **Smart Car Location Tracking**:
  - **Booking GPS mode**: Shows *"Home Garage"* when no booking is active; while the app is **open (foreground)** during the active driver's booking, it updates the shared location from that device's GPS and detects when parked near the group's configured Home Garage (1 km geofence). *(There is no background GPS tracking service; drivers can also save a spot manually with "Park here".)*
  - **Bluetooth Smart Tag mode**: Optional BLE proximity detection (Samsung SmartTag, Tile, Google Find My Device, or custom Bluetooth name/MAC).
- **Background Booking Notifications**: Alerts other drivers when a booking is **created, modified, or deleted**, even when the app is closed — without requiring Firebase Blaze or Cloud Functions. Uses a 1-read `lastBookingsUpdatedAt` marker plus incremental `updatedAt` delta queries to stay well within Firebase Spark's 50,000 free reads/day.
- **Personalization**: 4 themes (*Standard*, *Dark Blue*, *Yellow OLED*, *Princess*), Italian & English UI, custom gallery profile photo or 9 animal avatars, and selectable vehicle models.
- **Automatic Crash Diagnostics**: Integrated with Firebase Crashlytics (free on Spark).

---

## Architecture & Security Model

CarShare uses **Firebase Anonymous Authentication** invisibly in the background so users never face a login wall or OAuth/SHA-1 friction:

```text
Cloud Firestore
├── invites/{inviteCode}              # 6-char code -> { groupId } (get only, list DENIED)
└── groups/{groupId}                  # Shared car state (read/write ONLY for memberUids)
    ├── inviteCode, memberUids[]
    ├── users[], fuelLevel, carLocation
    ├── carModelId, propulsionType
    ├── homeLat, homeLon, homeAddressHint
    ├── bookings/{bookingId}          # All bookings scoped strictly to parent group members
    └── profiles/{profileId}          # Synced driver avatars & compact photo thumbnails
```

- **Zero secrets in source code**: `app/google-services.json`, `.firebaserc`, and personal home coordinates are never committed.
- **Local vs. synced state**: Bookings, fuel/battery, car location, driver names, vehicle model, propulsion type, and optional Home Garage coordinates sync across the group via Firestore. Theme, language, profile photo/avatar, and Smart Tag preferences stay private on each device.
- **Zero enumeration**: Listing `groups` or `invites` is explicitly denied in [firestore.rules](firestore.rules); a device can only join a group by presenting an exact valid 6-character invite code.
- **Owner-enforced booking permissions**: Updating or deleting a booking is restricted in [firestore.rules](firestore.rules) to the anonymous UID (`createdByUid`) that created it — not merely by driver name in the UI.
- **Invite rotation & device cleanup (20-device limit)**: Because authentication is anonymous, reinstalling the app registers a new device UID. The group owner can rotate the invite code (revoking the old one immediately) and remove old or unauthorized devices directly from **Settings → Show QR** (*Mostra QR*).

---

## Setup Guide: Bring Your Own Firebase (Free Spark Plan)

CarShare never embeds any shared or private Firebase credentials in its public releases. You can either **download the ready-to-install Universal APK** (no Android Studio needed!) or **build from source**.

### Step 1 — Create Your Own Free Firebase Project
1. Open the [Firebase Console](https://console.firebase.google.com/) and create a new project (the default **Spark** free plan is all you need — no credit card required).
2. Enable **Authentication → Sign-in method → Anonymous**.
3. Create a **(default) Standard** **Firestore Database** (pick a region close to you, e.g., `europe-west8`).
4. Paste the contents of [firestore.rules](firestore.rules) into **Firestore → Rules** and click **Publish** *(or deploy via CLI: `npx -y firebase-tools@latest deploy --only firestore,auth`)*.
5. Add an **Android app** with package name **`com.carshare.app`** and download your **`google-services.json`**.

### Step 2 — Install the App

#### Option A: Download the Universal APK (Fastest — No Coding Required)
1. Download **`CarShare-v2.1.0-universal.apk`** from the [GitHub Releases](https://github.com/DDR-web/CarShare/releases/latest) page and install it on your Android phone.
2. Transfer/download your own **`google-services.json`** onto your phone.
3. Open CarShare → tap **Import `google-services.json`** (or enter Project ID, App ID, and API Key manually) → done! The app connects exclusively to **your own** private Firebase project.

> **Why is this safe?** The Universal APK is compiled with `-PuniversalBuild=true` and contains **zero** embedded Firebase credentials, keys, or project IDs.

#### Option B: Build from Source (Developers)
1. Place your downloaded `google-services.json` at `app/google-services.json` *(gitignored; see [app/google-services.json.example](app/google-services.json.example))*.
2. Build or install with Gradle (JDK 17 + Android SDK 36):
   ```bash
   # Run unit tests and Android Lint
   ./gradlew testDebugUnitTest lintDebug

   # Build debug APK (auto-embeds your local app/google-services.json)
   ./gradlew assembleDebug

   # Or build a clean credential-free universal APK
   ./gradlew -PuniversalBuild=true assembleRelease

   # Or install directly on a connected Android device via ADB
   ./gradlew installDebug
   ```

---

## How to Use CarShare

1. **First phone (group creator)**:
   - Open CarShare and tap **Create a new car group** (*Crea nuovo gruppo auto*).
   - Enter the initial driver names, choose your car model and fuel/electric type, and tap **Create & start**.
   - Open **Settings → Show QR** (*Impostazioni → Mostra QR*) to display your group's QR code and 6-character invite code.
2. **Other drivers' phones**:
   - Open CarShare and tap **Join an existing car** (*Unisciti a un'auto esistente*).
   - Tap **Scan QR Code** (or type the 6-character invite code) and choose which driver uses this phone.
3. **Configure Home Garage (optional)**:
   - While parked at home, open **Settings → Set current GPS as Home** (*Imposta qui Garage di Casa*). Whenever the car is parked within 1 km of that location, CarShare automatically displays *"Home Garage"*.
4. **Hosting a second car for friends on the same Firebase**:
   - Simply install the same APK on their phones and have them tap **Create a new car group**. They receive their own unique `groupId` and invite code, completely isolated from yours.

---

## Adding Your Own Car Models

Vehicle models live in [VehicleCatalog.kt](app/src/main/java/com/example/data/vehicle/VehicleCatalog.kt). To add a new car:
1. Add a transparent PNG image to `app/src/main/res/drawable/` (e.g., `car_my_model.png`).
2. Add a new `VehicleModel` entry to `VehicleCatalog.AVAILABLE_VEHICLES`.

---

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material 3
- **Backend**: Firebase Authentication (Anonymous), Cloud Firestore (real-time listeners + offline cache), Firebase Crashlytics
- **QR & Location**: Google Play Services Code Scanner, ZXing Core, Fused Location Provider, Android BLE Scanner
- **Background Notifications**: `JobScheduler` + `AlarmManager` (Spark-compatible, no server required)

---

## Development Note

This project was designed and developed with the assistance of AI coding agents (used for code generation, refactoring, testing, Firestore Security Rules authoring, and documentation), with architecture choices, real-device testing on Android, and final review directed by the repository author.

---

## License

Released under the [MIT License](LICENSE).
