# Scrcpy Phone Mirror

Android app to start and stop a ws-scrcpy server via Termux on the phone, for mirroring and controlling the phone from a browser over Wi-Fi or Tailscale.

## Features

- Start and stop the ws-scrcpy server from the phone
- Mirror and control the phone from a browser
- Optional Access PIN and phone-unlock PIN
- Access over Wi-Fi or Tailscale on port 8000

## What's new in v2.0.2

- Fixed Wi-Fi and Tailscale address detection
- Live server status: Stopped, Starting, Running, and Stopping
- Clear PIN option
- Inherited PINs: PIN files stay on the phone and are never included in the APK or this repository
- Installs side-by-side with the previous v1 app

## Requirements

- Android phone
- Termux (required). Install the Termux APK from the official latest release: [https://github.com/termux/termux-app/releases/latest](https://github.com/termux/termux-app/releases/latest)
- Browser on another device
- Tailscale (optional): [Google Play](https://play.google.com/store/apps/details?id=com.tailscale.ipn)
- For installation from a computer: Android platform-tools (`adb`) on Linux, Windows, or macOS, with USB debugging enabled on the phone

## Get the app

v2.0.2 is the latest version. v1.0 is the previous version.

Both apps are required: scrcpy-phone-server and Termux. Install both on the Android phone, either directly on Android or from a computer with ADB.

### Android

1. Download `Scrcpy-Phone-Mirror-v2.0.2.apk` from [Releases](https://github.com/The-DivyamAgarwal/scrcpy-phone-server/releases) and install it on the phone.
2. Download the Termux APK from the official latest Termux release at [https://github.com/termux/termux-app/releases/latest](https://github.com/termux/termux-app/releases/latest) and install it on the phone.

### Linux, Windows, macOS

Install Android platform-tools (`adb`) on the computer first. Enable USB debugging on the phone, connect the phone to the computer, and accept the USB debugging prompt on the phone if shown.

Download `Scrcpy-Phone-Mirror-v2.0.2.apk` from [Releases](https://github.com/The-DivyamAgarwal/scrcpy-phone-server/releases). Download the Termux APK from the official latest Termux release at [https://github.com/termux/termux-app/releases/latest](https://github.com/termux/termux-app/releases/latest). Then run both install commands:

```sh
adb install Scrcpy-Phone-Mirror-v2.0.2.apk
adb install <termux-apk-file>.apk
```

Replace `<termux-apk-file>` with the file name of the downloaded Termux release asset. Termux release assets follow a naming pattern such as `termux-app_v<version>+github-debug_<architecture>.apk`.

## Usage

1. Install both apps: scrcpy-phone-server and Termux.
2. Open the app.
3. Set a PIN.
4. Start the server.
5. Open the shown URL in a browser.
6. Stop the server when done.

## Security

Use a strong PIN. Use only on trusted Wi-Fi or Tailscale. Do not expose port 8000 to the internet.

## Credits

Relies on:

- [scrcpy](https://github.com/Genymobile/scrcpy)
- [ws-scrcpy](https://github.com/NetrisTV/ws-scrcpy)
- [Termux](https://github.com/termux/termux-app)

## Build from source

### Get the code

```sh
git clone https://github.com/The-DivyamAgarwal/scrcpy-phone-server.git
cd scrcpy-phone-server
```

To update an existing checkout:

```sh
git pull
```






### Termux

```sh
git clone https://github.com/termux/termux-app.git
cd termux-app
```

To update an existing checkout:

```sh
git pull
```

## Install ADB

ADB is included in Android platform-tools.

### Linux

```sh
sudo apt install adb
```

Or install [Android platform-tools](https://developer.android.com/tools/releases/platform-tools).

### Windows

1. Download [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools) and extract it.
2. Add the extracted folder to `PATH`.
3. Verify:

```sh
adb version
```

### macOS

```sh
brew install android-platform-tools
```
## How it works

The Android app provides the user interface for the Access PIN, phone-unlock PIN, and start/stop controls. It sends commands to Termux, where a setup script installs the required packages (including `nodejs`, `git`, and `android-tools`), clones and builds [NetrisTV/ws-scrcpy](https://github.com/NetrisTV/ws-scrcpy), and patches its bind address so the server is reachable from other devices.

ADB wireless debugging connects the phone to itself. The ws-scrcpy server then runs in Termux on port 8000, and a browser client connects to it over Wi-Fi or Tailscale. Video is streamed to the browser, and touch and key input are sent back, over WebSocket. The scrcpy server component on the device captures and encodes the screen. Stopping the server from the app kills the ws-scrcpy process in Termux.

```text
Android app (PIN settings, start/stop)
        |
        | commands
        v
Termux setup script
  - install nodejs, git, android-tools, etc.
  - clone and build NetrisTV/ws-scrcpy
  - patch the server bind address
        |
        v
ADB wireless debugging (phone -> itself)
        |
        v
ws-scrcpy server in Termux (port 8000)
        ^
        | WebSocket over Wi-Fi or Tailscale
        v
Browser client
  - receives the video stream
  - sends touch and key input

scrcpy server on the device: screen capture and encoding
Stop: Android app -> Termux -> kill the ws-scrcpy server
```

## Contributing

Contributions are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

MIT License for Scrcpy Phone Mirror code. See [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

This project builds on the following upstream projects:

- [ws-scrcpy](https://github.com/NetrisTV/ws-scrcpy) — MIT License
- [scrcpy](https://github.com/Genymobile/scrcpy) — Apache License 2.0
- [Termux](https://github.com/termux/termux-app) — GNU General Public License v3.0, with the `terminal-emulator` and `terminal-view` components under the Apache License 2.0
