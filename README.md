<div align="center">

<h1>Aura</h1>

</div>

---

## Overview

Aura is an Android customisation app. It adds effects on top of your phone: an animation when you plug in, light around the screen's edge when a notification arrives, a dynamic island around the camera, a live wallpaper, a charging standby clock and more. Every effect runs offline from one foreground service, with no AI and no account.

Aura is built on the same structure and theme system as [Sessions](https://github.com/MohammadAliUstad/Sessions): the same toolchain, theme package, design tokens, dock, grouped settings and navigation motion.

---

## ✨ Key Features

### Charging
- **Charging Animations:** A full-screen animation when you plug in, in several styles, with your own colours, length and tap to dismiss.
- **Standby Clock:** A charging clock that can follow the animation while the phone charges.
- **Energy Ring:** A battery ring drawn around the camera cutout, with its own colour for a low battery.

### Notifications & Calls
- **Edge Lighting:** Light runs around the edge of the screen for notifications, calls or charging. Pick a style, thickness and length, use each app's own colour, or set a colour per app.
- **Dynamic Island:** A pill around the camera that shows media, charging, calls and notifications.
- **Call Themes:** A custom screen for incoming calls.

### Screen & Controls
- **Unlock Effect:** A shape burst, wave sweep or morph bloom when the screen turns on.
- **Volume Panel:** A custom volume panel in Tonal, Pill or Floating style, on either side of the screen.
- **Motion Gestures:** Actions you trigger by moving the phone.
- **Quick Settings Tile:** Turn effects on and off from the notification shade.

### Home Screen
- **Live Wallpaper:** A wallpaper that moves as you tilt the phone, with your own colours and density.
- **Battery Widget:** A battery ring for the home screen.

### Make It Yours
- **Themes:** The Sessions colour palettes, Light, Dark or System mode, AMOLED black and a choice of fonts.
- **Community Looks:** Browse built-in looks, plus community looks from the cloud when Firebase is set up.

---

## Technical Architecture

Aura runs every effect from one foreground service and draws them in Compose overlay windows, on the same structure and theme system as Sessions.

```text
Language:             Kotlin
UI Framework:         Jetpack Compose (Material 3)
Architecture:         MVVM
Dependency Injection: Koin
Preferences:          DataStore
Backend Services:     Firebase (Auth, Firestore), optional
Concurrency:          Kotlin Coroutines & Flow
Min / Target SDK:     33 (Android 13) / 37
```

### Project Layout

```text
com.aura.fx
├── di/               AuraApp + Koin modules
├── settings/         model (AuraSettings), datastore, repository, EffectsViewModel
├── theme/            ported from Sessions (palettes, AMOLED, fonts, tokens, reveal)
├── service/          AuraService (one foreground service for every effect), notification
│                     listener, motion gestures, tile, boot receiver
├── overlay/          Compose overlay windows + camera cutout geometry
├── effects/          the drawn effects (charging, edges, island, caller, standby, panel)
├── charging/         full-screen charging / standby activity
├── wallpaper/        live wallpaper service + renderer
├── widget/           battery ring widget
├── cloud/            Firestore: community looks (read-only in v1), built-in looks
├── auth/             Firebase auth (built, not used in v1)
├── navigation/       routes + NavHost
└── ui/               main (dock), effects, feature screens, store, settings, appearance, permissions
```

### Tech Stack

* **Kotlin** - Modern, concise, and safe programming language.
* **Jetpack Compose** - Declarative UI toolkit, also used to draw the overlay windows.
* **Material 3** - Latest Material Design system for beautiful, accessible UIs.
* **MVVM Architecture** - Separation of concerns for maintainable code.
* **DataStore** - Settings for every effect, stored on the device.
* **Koin** - Lightweight dependency injection.
* **Kotlinx Serialization** - Looks and settings as JSON.
* **Firebase** - Optional. Firestore serves community looks; sign-in is written but not shown in v1.
* **Coroutines & Flow** - Asynchronous programming made simple.

---

## Setup & Installation

### Prerequisites

* Android Studio (latest version recommended)
* JDK 11 or higher
* An Android 13 (API 33) or newer device. Most effects need overlay, notification and accessibility permissions, which the app asks for.

### Steps

1. **Clone the Repository**
```bash
git clone https://github.com/MohammadAliUstad/Aura.git
cd Aura
```

2. **Firebase Configuration (optional)**
* Aura builds and runs without Firebase.
* To switch on the community store, create a project in the [Firebase Console](https://console.firebase.google.com/) and place its `google-services.json` in the `app/` directory.
* Sign-in, backup, presets and sharing are written but not shown in v1. `WEB_CLIENT_ID` in `local.properties` is only needed once Google sign-in is switched on.
* Firestore rules are in [`firestore.rules`](firestore.rules).

3. **Build & Run**
* Open the project in Android Studio
* Sync Gradle files
* Select your target device
* Click Run ▶️

---

## 🤝 Contributing

Pull requests are welcome: fork the repo, make your change on a branch, and open a pull request against `main`.

---

## 📄 License

Aura is free and open source software, licensed under the **GNU General Public License v3.0 or later** (`GPL-3.0-or-later`). See [`LICENSE`](LICENSE) for the full text and [`NOTICE.md`](NOTICE.md) for the copyright notice and additional terms.

In short, you may use, study, modify and share the code. If you distribute a modified version, you must release its full source code under the same license and keep the copyright notices.

- **Google libraries:** an additional permission allows the app to be built with Firebase and Google Play services.

### Name and branding

The license covers the code, not the brand. The **Aura** name, the **Yugen Tech** name, the logo and the app icon are **not** licensed under the GPL and remain all rights reserved.

If you publish a fork, give it a different name, icon and application ID, and don't present it as an official Aura release. You're welcome to describe it as "based on Aura" and link back here. See [`NOTICE.md`](NOTICE.md) for details.

### Contributing and licensing

By submitting a pull request, you agree that your contribution is licensed under GPL-3.0-or-later.

---

## 🙏 Credits

- Edge light comet trail adapted from [prince11jose/edgeLighting](https://github.com/prince11jose/edgeLighting) (MIT)
- Camera cutout sizing adapted from [ajitpal/dynamic-island-android](https://github.com/ajitpal/dynamic-island-android) (MIT)

---

## Contact

Found a bug or have an idea? [Open an issue](https://github.com/MohammadAliUstad/Aura/issues) or [send an email](mailto:mohammadaliustad@gmail.com).

Aura is made by [Mohammad Ali Ustad](https://github.com/MohammadAliUstad) under [Yugen Tech](https://play.google.com/store/apps/developer?id=Yugen+Tech).
