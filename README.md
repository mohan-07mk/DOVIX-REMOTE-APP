<p align="center">
  <img src="docs/screenshots/dovix-banner.png" alt="DOVIX Remote Banner" width="100%" />
</p>

<h1 align="center">DOVIX Remote</h1>

<p align="center">
  <strong>DOVIX DIGITAL LABS</strong> — A zero-cloud, neo-brutalist Bluetooth HID remote, touchpad, and keyboard for Airtel Xstream Android TV boxes.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-B6FF00?style=for-the-badge&logo=android&logoColor=000000" alt="Platform Android" />
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-000000?style=for-the-badge&logo=kotlin&logoColor=B6FF00" alt="Kotlin 2.0.21" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-Material_3-B6FF00?style=for-the-badge&logo=jetpackcompose&logoColor=000000" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Bluetooth-HID_Device_Profile-000000?style=for-the-badge&logo=bluetooth&logoColor=B6FF00" alt="Bluetooth HID Device" />
  <img src="https://img.shields.io/badge/SDK-28_→_36-B6FF00?style=for-the-badge" alt="SDK 28 to 36" />
</p>

---

## Overview

**DOVIX Remote** turns your Android phone into a direct **Bluetooth HID combo device** (Keyboard + Mouse + Consumer Control) for an **Airtel Xstream Android TV box** (or any Android TV device supporting Bluetooth HID peripherals).

- **No TV app required** — works natively over Android's `BluetoothHidDevice` API.
- **No Wi-Fi, no server, no cloud** — pure phone-to-TV Bluetooth connection.
- **One connection across the whole app** — single process-scoped HID registration kept alive across tab switches, rotations, and permission dialogs.
- **Bold DOVIX Neo-Brutalist UI** — `#B6FF00` lime grid background, `#000000` `3dp` borders, hard `5dp` offset shadows, physical press-into-shadow animations with haptic feedback, and bundled **Archivo Black** & **Space Grotesk** fonts.

---

## App Preview

> *Note: Previews below are rendered from the exact app layouts, bundled fonts (`Archivo Black` & `Space Grotesk`), and brand assets. You can replace them with live Moto g85 captures at any time.*

<p align="center">
  <img src="docs/screenshots/01-remote.png" alt="Remote Tab" width="23%" />
  &nbsp;
  <img src="docs/screenshots/02-number-pad.png" alt="Number Pad" width="23%" />
  &nbsp;
  <img src="docs/screenshots/03-mouse-keyboard.png" alt="Mouse & Keyboard Tab" width="23%" />
  &nbsp;
  <img src="docs/screenshots/04-connect-sheet.png" alt="Connect Sheet" width="23%" />
</p>

| Screen | Highlights |
| :--- | :--- |
| **Remote** | Cross D-pad (arrow keys + lime **OK**), **Power**, **Mute**, **123** Number Pad, **Back**, **Home**, **Menu**, **Vol −/+**, **CH −/+** |
| **Number Pad** | Popup `0–9` keypad sending HID keyboard digits, **DEL** (Backspace), and lime **OK** (Enter) |
| **Mouse & Keyboard** | Text input + lime **SEND**, unsupported-character warning, **Backspace** / **Enter**, large touchpad + black vertical scroll strip with lime arrows (stays visible with phone keyboard open) |
| **Connect Sheet** | One-tap phone discoverability (120s), paired devices list with **Last used** badge, connect/disconnect controls, and collapsible HID diagnostics |

---

## Adaptive & Themed Launcher Icon

Includes a circle-safe adaptive icon foreground across **Circle**, **Squircle**, **Rounded Square**, and **Teardrop** masks, plus a centered **`<monochrome>`** layer for Android 13–16 **Material You / Themed Icons**.

<p align="center">
  <img src="docs/screenshots/05-launcher-icons.png" alt="DOVIX Remote Adaptive and Monochrome Launcher Icons" width="85%" />
</p>

---

## Features

- **Composite Bluetooth HID Device** (`SUBCLASS1_COMBO`):
  - **Report ID 1 — Keyboard** (8-byte boot-compatible report: modifiers, reserved, 6 keycodes)
  - **Report ID 2 — Mouse** (4-byte relative report: 3 buttons, dx, dy, wheel `-127..127`)
  - **Report ID 3 — Consumer Control** (2-byte 16-bit LE usage code `0x0000..0x02FF`)
- **Guaranteed key/button release**: Every keyboard tap, consumer control press, and mouse click executes on a dedicated background thread (`BoxRemoteHidSender`) with `try { send down } finally { send release }`.
- **Smart Touchpad Gestures**:
  - **1-finger drag** → smooth cursor movement
  - **1-finger tap** → left click
  - **2-finger drag** → mouse wheel scroll
  - **Right-side vertical scroll strip** → precision wheel scroll with lime arrows
- **Keyboard Support**: Sends US-layout ASCII text, **Backspace**, and **Enter**, with a live warning banner listing any unsupported characters that will be skipped.
- **Last-Box Memory**: Saves the last connected TV box in `SharedPreferences` and pins it at the top of the paired list.
- **HID Diagnostics & Logging**: 6-stage on-screen diagnostics inside the Connect sheet plus Logcat tag `BoxRemoteHID`.

---

## HID Key & Usage Code Mapping

| Control | Report ID | HID Code |
| :--- | :---: | :--- |
| D-Pad Up / Down / Left / Right | `1` (Keyboard) | `0x52` / `0x51` / `0x50` / `0x4F` |
| OK / Enter | `1` (Keyboard) | `0x28` |
| Backspace / Delete | `1` (Keyboard) | `0x2A` |
| Digits `0–9` | `1` (Keyboard) | `0x27`, `0x1E–0x26` |
| Power | `3` (Consumer) | `0x0030` |
| Menu | `3` (Consumer) | `0x0040` |
| Channel Up (`CH+`) | `3` (Consumer) | `0x009C` |
| Channel Down (`CH−`) | `3` (Consumer) | `0x009D` |
| Mute | `3` (Consumer) | `0x00E2` |
| Volume Up (`VOL+`) | `3` (Consumer) | `0x00E9` |
| Volume Down (`VOL−`) | `3` (Consumer) | `0x00EA` |
| Home | `3` (Consumer) | `0x0223` |
| Back | `3` (Consumer) | `0x0224` |

---

## Setup Guide (Moto g85 / Android 16)

> **Important:** On some Android 16 phones (including **Moto g85**), the Bluetooth HID Device profile is disabled by default until you turn it on in Developer options.

1. Enable Developer options: **Settings → About phone → Build number** (tap 7 times).
2. Open **Settings → System → Developer options** and turn **ON** **`Bluetooth HID device`**.
3. Turn **ON** Bluetooth on both your phone and Airtel Xstream TV box.
4. Open **DOVIX Remote**, tap **CONNECT**, and grant the **Nearby devices** permission (`BLUETOOTH_CONNECT` / `BLUETOOTH_ADVERTISE`).
5. First-time pairing: tap **MAKE PHONE DISCOVERABLE**, pair from your TV box's Bluetooth settings, then tap **Refresh** inside the app.
6. Tap **LINK** next to your Airtel Xstream box. Future launches remember it automatically as **LAST**.

---

## Build & Install

### Requirements
- JDK **17**
- Android SDK **36** (`minSdk 28`, `targetSdk 36`, `compileSdk 36`)
- Gradle **8.13** / Android Gradle Plugin **8.13.0**

### Build Debug APK
> Note: `gradle.properties` sets a machine-specific `org.gradle.java.home` path — update or remove that line if building on another computer.

```bash
git clone https://github.com/mohan-07mk/DOVIX-REMOTE-APP.git
cd DOVIX-REMOTE-APP
gradle :app:assembleDebug
```

### Install via ADB
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### View Bluetooth HID Logs
```bash
adb logcat -s BoxRemoteHID
```

---

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml                  # Permissions (BLUETOOTH_CONNECT, BLUETOOTH_ADVERTISE)
├── java/com/boxremote/app/
│   ├── MainActivity.kt                  # Edge-to-edge light bars & HidControllerHolder lifecycle
│   ├── hid/
│   │   ├── HidDescriptor.kt             # Composite descriptor (ID 1/2/3), keycodes, US ASCII map
│   │   └── HidController.kt             # Single registration, pairing, persistence, sender thread
│   └── ui/
│       ├── BoxRemoteApp.kt              # 2-tab navigation (Remote, Mouse & Keyboard) & sheet host
│       ├── theme/Theme.kt               # DOVIX palette (#B6FF00 / #000 / #FFF) & bundled fonts
│       ├── components/
│       │   ├── BrutalComponents.kt      # Grid background, brutal cards, press-into-shadow buttons
│       │   ├── StatusTopBar.kt          # Header bar & black connection status card
│       │   ├── ConnectSheet.kt          # Discoverable trigger, bonded devices, HID diagnostics
│       │   └── NumberPadDialog.kt       # 0–9, DEL, OK modal keypad
│       └── screens/
│           ├── RemoteScreen.kt          # Cross D-pad, media, volume, channel, power, 123
│           └── MouseKeyboardScreen.kt   # Text input + touchpad + vertical scroll strip
└── res/
    ├── drawable/                        # Cropped DOVIX mark, adaptive & monochrome icons
    ├── font/                            # Archivo Black & Space Grotesk static TTFs
    └── mipmap-anydpi-v26/               # Adaptive icon definitions
```

---

## Troubleshooting

| Issue | Fix |
| :--- | :--- |
| `Timed out (15s) waiting for: onServiceConnected / onAppStatusChanged` | Turn on **Developer options → Bluetooth HID device** and tap **RETRY HID REGISTRATION**. |
| `BLUETOOTH_CONNECT permission denied` | Allow **Nearby devices** under **Settings → Apps → DOVIX Remote → Permissions**. |
| `connect() returned false` | Wake up the TV box, ensure it is already paired, or re-pair using **MAKE PHONE DISCOVERABLE**. |
| Unsupported characters warning | Non-ASCII characters (emojis, accented letters) aren't in the US HID keyboard map and are safely skipped. |

---

## Design System

- **Palette**: Lime `#B6FF00` · Black `#000000` · White `#FFFFFF`
- **Typography**: `Archivo Black` (headings & uppercase controls) · `Space Grotesk` (body & labels)
- **Geometry**: `0dp` corners · `3dp` solid black borders · `5dp` hard black offset shadows
- **Tested Target**: Moto g85 (Android 16) + Airtel Xstream Android TV Box

<p align="center">
  Built by <strong>DOVIX DIGITAL LABS</strong>
</p>
