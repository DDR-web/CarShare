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
- **QR Code & 6-Character Group Pairing**: Create a car group in seconds and invite other drivers via QR code (powered by Google Code Scanner — **no camera permission required**) or 6-character code.
- **Multi-Group Isolation on One Firebase**: Host multiple independent cars/families on the same free Firebase project. Strict [Firestore Security Rules](firestore.rules) isolate each group (`groups/{groupId}`) so members can only read and write their own car's data.
- **Fuel & EV Battery Tracking**: Interactive touch/drag **Analog Fuel Gauge** for petrol/diesel cars and animated **Battery** selector for EVs, with crisp hardware haptic feedback.
- **Smart Car Location Tracking**:
  - **Booking GPS mode**: Shows *"Home Garage"* when no booking is active; automatically updates the shared location from the active driver's GPS during their booking and detects when parked near the group's configured Home Garage (1 km geofence).
  - **Bluetooth Smart Tag mode**: Optional BLE proximity detection (Samsung SmartTag, Tile, Google Find My Device, or custom Bluetooth name/MAC).
- **Background Booking Notifications**: Alerts other drivers when a new booking is created, even when the app is closed — without requiring Firebase Blaze or Cloud Functions.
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
    └── bookings/{bookingId}          # All bookings scoped strictly to parent group members
```

- **Zero secrets in source code**: `app/google-services.json`, `.firebaserc`, and personal home coordinates are never committed.
- **Local vs. synced state**: Bookings, fuel/battery, car location, driver names, vehicle model, propulsion type, and optional Home Garage coordinates sync across the group via Firestore. Theme, language, profile photo/avatar, and Smart Tag preferences stay private on each device.
- **Zero enumeration**: Listing `groups` or `invites` is explicitly denied in [firestore.rules](firestore.rules); a device can only join a group by presenting an exact valid 6-character invite code.

---

## Setup Guide: Bring Your Own Firebase (Free Spark Plan)

This repository intentionally omits `app/google-services.json` and does not publish a prebuilt APK: because Android compiles `google-services.json` directly into the APK at build time, building locally guarantees your app connects exclusively to **your own** free Firebase project and keeps your quota and data completely private.

Follow these steps to connect your own Firebase project and build your APK in ~5 minutes:

### Prerequisites
- Android Studio (or JDK 17 + Android SDK 36)
- Node.js (for `npx firebase-tools`)
- A Google account for [Firebase Console](https://console.firebase.google.com/)

### Step 1 — Create a Firebase Project
1. Open the [Firebase Console](https://console.firebase.google.com/) and create a new project (the default **Spark** free plan is all you need — no billing account required).
2. *(Optional)* Keep Google Analytics enabled if you want Firebase Crashlytics.

### Step 2 — Register the Android App & Download `google-services.json`
1. In your Firebase project, add an **Android app** with package name:
   ```text
   com.carshare.app
   ```
   *(If you prefer a different package name, update `applicationId` in `app/build.gradle.kts` to match.)*
2. Download the generated `google-services.json` and place it at:
   ```text
   app/google-services.json
   ```
   *(See [app/google-services.json.example](app/google-services.json.example) for the expected location and format. This file is gitignored.)*

### Step 3 — Deploy Firestore Database, Security Rules & Anonymous Auth
From the repository root, log in with the Firebase CLI and deploy the included [firebase.json](firebase.json), [firestore.rules](firestore.rules), and [firestore.indexes.json](firestore.indexes.json):

```bash
npx -y firebase-tools@latest login
npx -y firebase-tools@latest use <YOUR_FIREBASE_PROJECT_ID>
npx -y firebase-tools@latest deploy --only firestore,auth
```

> **Note:** `firebase.json` defaults Firestore to `europe-west8` (Milan). Feel free to change `"location"` in `firebase.json` before deploying to pick the region closest to you (e.g., `us-central1`, `eur3`, `asia-southeast1`).
>
> Alternatively, you can enable **Authentication → Anonymous** and create a **(default) Standard** Firestore database directly in the Firebase Console, then paste the contents of `firestore.rules` into **Firestore → Rules**.

### Step 4 — Build & Install
```bash
# Run unit tests and Android Lint
./gradlew testDebugUnitTest lintDebug

# Build debug APK
./gradlew assembleDebug

# Or install directly on a connected Android device via ADB
./gradlew installDebug
```

The built APK will be located at `app/build/outputs/apk/debug/app-debug.apk`.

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

## AI-Assisted Development

This project was designed and developed with the assistance of AI coding agents (used for code generation, refactoring, unit tests, Firestore Security Rules authoring, and documentation), with architecture choices, testing on real devices, and final review directed by the repository author.

---

## License

Released under the [MIT License](LICENSE).
