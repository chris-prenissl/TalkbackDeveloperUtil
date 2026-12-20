# Talkback Developer Util

## Overview

Talkback Developer Util is a desktop remote control for the TalkBack screen reader on Android devices and emulators connected over `adb`. It lets you test accessibility without a finger on the device.

- Click TalkBack gestures (next, previous, activate, scroll, home, back, ...) and see what it speaks.
- Install, uninstall, enable and disable a debuggable TalkBack build (the "developer TalkBack") on a device.
- Install an MCP server so AI coding tools can drive TalkBack.

Find the macOS app on the [releases page](https://github.com/chris-prenissl/TalkbackDeveloperUtil/releases).

Unofficial tool. It is not affiliated with, endorsed by or sponsored by Google. TalkBack and Android are trademarks of Google LLC.

## Technologies

_Kotlin Multiplatform_ | _Compose Multiplatform_ | _Koin_ | _adb_ | _TalkBack_ | _MCP_ | _Gradle_ | _GitHub Actions_

## Images

<img src="screenshots/desktop.png" alt="Desktop layout" height="400"/>
<img src="screenshots/narrow.png" alt="Narrow layout" height="400"/>

## Usage

### Prerequisites

- Git
- Android SDK with platform `android-36` and NDK `28.2.13676358` (set `ANDROID_HOME` or `sdk.dir` in `local.properties`, see: https://developer.android.com/studio/install)
- `adb` and a device or emulator
- Gradle downloads the JDKs it needs. Running the MCP server from its install folder needs Java 21 on the `PATH`.

### Installation

1. Clone this repository with its submodule:

   ```bash
   git clone --recurse-submodules https://github.com/chris-prenissl/TalkbackDeveloperUtil.git
   ```

   In an existing clone: `git submodule update --init --depth 1`

2. Start the app. The TalkBack APK is built from the submodule on the first run (about a minute, then cached):

   ```bash
   ./gradlew :desktopApp:run
   ```

3. Pick a device, then use **Developer TalkBack** to install it and switch it on.

The released DMG is unsigned: on first open, right-click and choose Open.

### Run each feature

| Feature                               | Command                                                                                                              |
|---------------------------------------|----------------------------------------------------------------------------------------------------------------------|
| Desktop app                           | `./gradlew :desktopApp:run`                                                                                          |
| Desktop app with hot reload           | `./gradlew :desktopApp:hotRun --auto`                                                                                |
| Build only the developer TalkBack APK | `./gradlew :desktopApp:buildDeveloperTalkbackApk`                                                                    |
| MCP server from source                | `./gradlew :mcpServer:installDist`, then run `mcpServer/build/install/talkback-mcp/bin/talkback-mcp` (needs Java 21) |
| Tests                                 | `./gradlew :core:jvmTest :shared:jvmTest`                                                                            |
| macOS app and DMG                     | `./gradlew :desktopApp:packageDmg` (output in `desktopApp/build/compose/binaries/main/`)                             |

In the desktop app:

- Press the control buttons. Spoken output appears in the log, which you can export.
- Top bar speaker icon: mutes TalkBack (the emulator stays quiet) and shows its output on the device screen.
- Top bar MCP icon: installs the MCP server and shows a copyable config per AI tool (Claude Code, Claude Desktop, Cursor, VS Code, Windsurf, Gemini CLI, Codex).
- Hamburger menu: hide the log, set a custom APK path.

### Structure

| Module                 | What it is                                                                                             |
|------------------------|--------------------------------------------------------------------------------------------------------|
| `:core`                | Domain and adb layer, no UI. Models, use cases, adb implementations, Koin modules.                     |
| `:shared`              | Compose UI and presentation (MVVM, one `onEvent` entry point) and the design system in `ui.theme`.     |
| `:desktopApp`          | Launcher and packaging. Bundles the developer TalkBack APK and the MCP server zip.                     |
| `:mcpServer`           | MCP server over stdio. Tools: `list_devices`, `talkback_command`, `talkback_events`.                   |
| `buildSrc`             | Gradle task that builds the TalkBack APK.                                                              |
| `third_party/talkback` | Git submodule: [TalkBack fork](https://github.com/chris-prenissl/talkback) with a remote control hook. |

How the pieces connect: the app talks to TalkBack through `adb` (commands as broadcasts, speech read from logcat). The TalkBack APK is built from the submodule and the MCP server is zipped, and both are bundled into the desktop app, which installs them on demand.

`CLAUDE.md` has the detailed architecture, conventions and the TalkBack fork workflow.

### Release

GitHub, Actions, **Release macOS**, Run workflow. Choose `patch`, `minor` or `major` (or enter an exact version). The workflow runs the tests, builds the TalkBack APK from source, packages the DMG and the MCP zip, and publishes a GitHub release with both plus `SHA256SUMS.txt`.

## Contributing and security

- [CONTRIBUTING.md](CONTRIBUTING.md): how to build, test and propose changes. The `main` branch is protected: changes come in through pull requests that the maintainer reviews.
- [SECURITY.md](SECURITY.md): how to report a vulnerability.
- [CHANGELOG.md](CHANGELOG.md): what changed per release.

## License

This project is licensed under the Apache License 2.0 - see the [LICENSE](LICENSE) file for details.

The bundled developer TalkBack is a modified build of Google's TalkBack, also Apache-2.0, see [NOTICE](NOTICE). Its source is in the [fork](https://github.com/chris-prenissl/talkback).
