# TalkBack Developer Util

A desktop remote control for the TalkBack screen reader on Android devices and emulators that are connected over `adb`.

- Sends TalkBack gestures (next, previous, activate, scroll, jump, read, system actions) with one click.
- Shows what TalkBack speaks in response.
- Installs, uninstalls, enables and disables a debuggable TalkBack build ("developer TalkBack") on the selected device.
- Ships an MCP server so AI coding tools can drive TalkBack and read its speech output.

Platform: Kotlin Multiplatform + Compose Multiplatform, desktop (JVM) only. Release builds are macOS.

## Contents

- [How it works](#how-it-works)
- [Components](#components)
- [Artifacts](#artifacts)
- [Build graph](#build-graph)
- [Release pipeline](#release-pipeline)
- [What gets installed where](#what-gets-installed-where)
- [Requirements](#requirements)
- [Run, test, package](#run-test-package)
- [MCP server](#mcp-server)
- [Repository layout](#repository-layout)

## How it works

Stock TalkBack has no external control hook. This project uses a fork that adds one:

- The fork is the git submodule `third_party/talkback` (`chris-prenissl/talkback`, branch `main`, upstream `google/talkback`).
- Its build is a debuggable APK with package `com.android.talkback`. It installs next to the stock `com.google.android.marvin.talkback` without a signature clash.
- Only one TalkBack can be enabled at a time. Enabling the developer TalkBack removes the stock service from `enabled_accessibility_services`.

Control protocol, all over `adb`:

| Direction | Mechanism |
| --- | --- |
| Command to TalkBack | `cmd activity broadcast -a com.android.talkback.remote.COMMAND --es command <name>`. The reply is `data="ok"` (result -1) or the list of valid names (result 1). |
| Speech and events from TalkBack | `adb logcat -s TalkbackRemote:I`. Output is JSON lines: `{"event":"speech","text":...}`, `{"event":"command","name":...}`, `{"event":"rejected","name":...}`. |
| Enable or disable the service | `settings put secure enabled_accessibility_services ...` and `accessibility_enabled`. |
| Install and uninstall | `adb install -r -g <apk>` and `adb uninstall com.android.talkback`. |

Speed: per device the app keeps one persistent `adb shell` (commands are written to its stdin and end with a marker line) and one persistent `adb logcat` (speech arrives as a flow). A click therefore spawns no process.

## Components

Gradle modules (`settings.gradle.kts`) plus `buildSrc` and the submodule.

| Component | Type | Role | Depends on |
| --- | --- | --- | --- |
| `:core` | KMP library, JVM only, JDK 21 | Domain and adb layer. No UI. Clean architecture: `domain` (models, repository interfaces, one use case per action), `data` (adb implementations), `di` (Koin modules). Dependencies point inward: `data` to `domain`. | none |
| `:shared` | KMP library, JVM only | Compose UI and presentation. MVVM with one event entry point: `RemoteControlViewModel.onEvent(event)`. State is a `StateFlow`, one-shot texts are a `Flow<String>`. Design system in `ui.theme` (`Dimens`, `Strings`, theme, icons). | `:core` |
| `:desktopApp` | Kotlin/JVM application | Thin launcher: window, Koin start, platform bindings (`LogExporter`, `ClipboardWriter`), native packaging. Bundles the developer TalkBack APK and the MCP server zip as resources. | `:shared`, `:core`, task output of `:mcpServer` and the submodule |
| `:mcpServer` | Kotlin/JVM application, JDK 21 | MCP server over stdio. Exposes the `:core` use cases as tools. | `:core` |
| `buildSrc` | Gradle build logic | The cacheable task class `BuildDeveloperTalkbackApk` (package `buildlogic`). | Gradle API |
| `third_party/talkback` | git submodule | Fork of TalkBack with the remote control hook. Built by its own Gradle wrapper, never as part of this build. | none |

### `:core` in detail

- Models: `Device`, `TalkbackCommand` (25 commands with wire names), `TalkbackEvent`, `TalkbackStatus`, `AppSettings`, `McpServerStatus`, `Outcome` (success or failure).
- Repository interfaces: `DeviceRepository`, `TalkbackRepository`, `SettingsRepository`, `DeveloperApkSource`, `McpServerInstaller`.
- Use cases: `GetDevices`, `ResolveDevice`, `ConnectDevice`, `PerformTalkbackCommand`, `GetTalkbackStatus`, `SetDeveloperTalkbackEnabled`, `InstallDeveloperTalkback`, `UninstallDeveloperTalkback`, `ReadTalkbackEvents`, `ObserveSettings`, `UpdateSettings`, `GetMcpServerStatus`, `InstallMcpServer`.
- adb implementations: `AdbClient`, `AdbDeviceRepository`, `AdbTalkbackRepository` (one `TalkbackConnection` per device: `AdbShellSession` plus `TalkbackEventStream`), `TalkbackRemote`, `TalkbackSetup`.
- Platform implementations (jvmMain, bound by `jvmPlatformModule`): `JvmProcessRunner` (process runner and streamer), `PreferencesSettingsRepository`, `BundledDeveloperApkSource`, `BundledMcpServerInstaller`.
- DI: `coreModule(adbPath)` binds the adb layer and every use case. `:desktopApp` and `:mcpServer` both load it together with `jvmPlatformModule`.

### `:shared` in detail

- `presentation.remotecontrol`: `RemoteControlViewModel` (polls devices every 3 s, connects to a newly selected device, runs commands without a lock), `RemoteControlEvent`, `RemoteControlViewState`, `McpClientConfigs`, `TalkbackLogFormatter`, and the `LogExporter` and `ClipboardWriter` interfaces.
- `ui.remotecontrol`: stateless Compose screens and panels. Two panes from 840 dp width, one column below.
- `ui.theme`: all sizes (`Dimens`), all texts (`Strings`), colors, typography, shapes, `McpIcon`. UI files contain no `dp` literals and no text literals.

### App features by screen area

- Device chips: pick the target device. Polls every 3 s.
- Developer TalkBack panel: switch on and off, install or update, uninstall.
- Control grid: Navigate, System, Scroll, Jump, Read commands.
- Speech log: what TalkBack said per command. Export to a text file, clear.
- MCP dialog (top bar): installs the MCP server and shows a copyable config for Claude Code, Claude Desktop, Cursor, Windsurf, Gemini CLI, VS Code, Codex CLI and a project `.mcp.json`. Cursor and VS Code also get install links.
- Settings drawer (hamburger): hide the speech log (recording continues), custom APK path, export the log.

## Artifacts

Every artifact, who produces it, and who consumes it.

| Artifact | Produced by | Location after a local build | Contains | Consumed by |
| --- | --- | --- | --- | --- |
| Developer TalkBack APK `talkback-phone-debug.apk` (about 55 MB) | `:desktopApp:buildDeveloperTalkbackApk` runs the submodule's own `./gradlew assemblePhoneDebug` | `third_party/talkback/build/outputs/apk/phone/debug/talkback-phone-debug.apk` | Debuggable TalkBack fork, package `com.android.talkback`, native libraries built with NDK 28.2 (16 KB aligned arm64) | `:desktopApp` `processResources`, which bundles it as `talkback/developer-talkback.apk` |
| MCP server distribution zip `talkback-mcp.zip` (about 17 MB) | `:mcpServer:distZip` | `mcpServer/build/distributions/talkback-mcp.zip` | `talkback-mcp/bin/talkback-mcp`, `talkback-mcp/bin/talkback-mcp.bat`, `talkback-mcp/lib/*.jar` | `:desktopApp` `processResources` (bundled as `talkback/talkback-mcp.zip`) and the release as a standalone download |
| MCP server install tree | `:mcpServer:installDist` | `mcpServer/build/install/talkback-mcp/` | The unzipped distribution | The repository's own `.mcp.json` entry `talkback` |
| Desktop app jar | `:desktopApp:jar` | `desktopApp/build/libs/` | App classes plus the two bundled resources above | `./gradlew :desktopApp:run`, `hotRun`, packaging |
| macOS app and DMG | `:desktopApp:packageDmg` | `desktopApp/build/compose/binaries/main/app/` and `.../main/dmg/de.christophprenissl.talkbackdeveloperutil-<version>.dmg` | `.app` with its own trimmed Java runtime (modules include `java.prefs` and `jdk.unsupported`), the app jars, native Skiko library | Release asset `TalkbackDeveloperUtil-<version>-macos.dmg` |
| Release assets | `.github/workflows/release.yml` | GitHub Release `v<version>` | `TalkbackDeveloperUtil-<version>-macos.dmg`, `talkback-mcp-<version>.zip`, `SHA256SUMS.txt` | Users |

Rules:

- The developer TalkBack APK and the MCP zip are never committed. Both are build outputs.
- Only the desktop app bundles the APK. `:core` tests and `:mcpServer` never build it.
- The DMG is unsigned and not notarized. macOS blocks the first open: right-click and choose Open, or clear the quarantine flag.
- The packaged app has no `java` binary, so the installed MCP server needs Java 21 on the `PATH` of the AI tool that starts it.

## Build graph

What runs when you start the desktop app (`./gradlew :desktopApp:run` or `hotRun`) or package it:

```
third_party/talkback (sources)
        |  :desktopApp:buildDeveloperTalkbackApk   (JDK 17, Android SDK, NDK 28.2)
        v
talkback-phone-debug.apk ----------------------\
                                                v
:mcpServer:distZip --> talkback-mcp.zip --> :desktopApp:processResources --> desktopApp jar / .app / .dmg
                                                ^
:core, :shared compiled classes ----------------/
```

Details of `buildDeveloperTalkbackApk`:

- Registered in `desktopApp/build.gradle.kts`, task class in `buildSrc`.
- Runs `./gradlew assemblePhoneDebug --console=plain` inside `third_party/talkback` with `JAVA_HOME` set to a JDK 17 from the Gradle toolchain and `ANDROID_HOME` set to the first of: `ANDROID_HOME`, `ANDROID_SDK_ROOT`, `sdk.dir` in the root `local.properties`, `~/Library/Android/sdk`.
- Cacheable. Inputs are the submodule sources without build output (`build`, `.gradle`, `.cxx`, `.idea`) and without generated files. The task is `UP-TO-DATE` or `FROM-CACHE` unless TalkBack sources changed. A cold build takes about a minute.
- Fails with a hint if the submodule is empty: `git submodule update --init --depth 1`.

Because `processResources` of `:desktopApp` depends on both bundled artifacts, every run, hot reload and packaging task builds them first.

## Release pipeline

Workflow: `.github/workflows/release.yml`, name "Release macOS". Start it manually: GitHub, Actions, Release macOS, Run workflow.

Inputs:

| Input | Meaning |
| --- | --- |
| `bump` | `patch`, `minor` or `major`. Applied to the latest GitHub release version. |
| `version` | Optional exact version such as `2.0.0`. Overrides `bump`. |
| `prerelease` | Marks the release as a pre-release. |

Version rules: the base is the latest GitHub release tag (`v1.2.3`). `minor` gives `1.3.0`. With no release, or a latest release below 1.0.0, the first version is `1.0.0`. The major version must be 1 or higher (DMG packaging requires it). The run fails if the tag `v<version>` already exists.

Steps, on `macos-latest`:

1. Work out the version and check that the tag is free.
2. Check out the repository and the TalkBack submodule.
3. Set up JDK 21 (Zulu) and Gradle with caching.
4. Install Android SDK platform `android-36` and NDK `28.2.13676358`, accept licenses.
5. Run `./gradlew :core:jvmTest :shared:jvmTest :desktopApp:packageDmg :mcpServer:distZip -PappVersion=<version>`. This builds the TalkBack APK from source on the runner.
6. Copy the DMG to `TalkbackDeveloperUtil-<version>-macos.dmg`, the MCP zip to `talkback-mcp-<version>.zip`, and write `SHA256SUMS.txt`.
7. Create the GitHub release `v<version>` on the triggering commit with generated notes and upload the three files.
8. On failure, upload the Gradle build reports as the `build-reports` artifact.

`-PappVersion` becomes the package version of the DMG. Locally it defaults to `1.0.0`.

## What gets installed where

On the machine running the desktop app:

| What | Path | Created by |
| --- | --- | --- |
| Developer TalkBack APK extracted from the app resources | `<java.io.tmpdir>/talkback-developer-util/developer-talkback.apk` | Install button, only when no custom APK path is set |
| MCP server | `~/.talkback-developer-util/mcp/talkback-mcp/` with the launcher `bin/talkback-mcp` | "Install MCP server" in the MCP dialog. Replaces any earlier copy. |
| App settings | Java preferences node `de/christophprenissl/talkbackdeveloperutil`, keys `showTalkbackLog` and `apkPathOverride` | Settings drawer |

On the Android device:

| What | Where |
| --- | --- |
| Developer TalkBack | Package `com.android.talkback`, service `com.android.talkback/com.google.android.marvin.talkback.TalkBackService` |
| Enabled service list | `settings secure enabled_accessibility_services` and `accessibility_enabled` |

## Requirements

To run a release DMG: macOS and `adb` on the `PATH` (or `ADB_PATH`). For the MCP server also Java 21.

To build from source:

| Tool | Version | Used for |
| --- | --- | --- |
| Git with submodules | any | `git clone --recurse-submodules` or `git submodule update --init --depth 1` |
| JDK for Gradle | 21 (Gradle daemon JVM is pinned, auto-provisioned by the foojay resolver) | This build |
| JDK 17 | auto-provisioned by the Gradle toolchain | Building TalkBack |
| Android SDK with platform `android-36` | via `ANDROID_HOME` or `local.properties` `sdk.dir` | Building TalkBack |
| NDK | `28.2.13676358` | Native libraries of TalkBack |
| `adb` | on the `PATH` or `ADB_PATH` | Talking to devices |

`local.properties` is machine specific and not committed.

## Run, test, package

| Task | Command |
| --- | --- |
| Run the desktop app | `./gradlew :desktopApp:run` |
| Run with hot reload | `./gradlew :desktopApp:hotRun --auto` |
| All core tests | `./gradlew :core:jvmTest` |
| All shared tests | `./gradlew :shared:jvmTest` |
| One test class | `./gradlew :shared:jvmTest --tests "de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.RemoteControlViewModelTest"` |
| Build only the developer TalkBack APK | `./gradlew :desktopApp:buildDeveloperTalkbackApk` |
| Build the MCP server | `./gradlew :mcpServer:installDist` |
| Package the macOS DMG | `./gradlew :desktopApp:packageDmg` |
| Package for the current OS | `./gradlew :desktopApp:packageDistributionForCurrentOS` |

Dependencies are in `gradle/libs.versions.toml`. The Gradle configuration cache and build cache are enabled.

## MCP server

Stdio MCP server, main class `de.christophprenissl.talkbackdeveloperutil.mcp.MainKt`, launcher `talkback-mcp`.

Tools:

| Tool | Does |
| --- | --- |
| `list_devices` | Lists adb devices and their state. |
| `talkback_command` | Sends a TalkBack action and returns what TalkBack then speaks. |
| `talkback_events` | Returns recent TalkBack events. |

Runtime:

- Needs Java 21 on the `PATH`. Java 17 fails with `UnsupportedClassVersionError`.
- `ADB_PATH` overrides the `adb` binary.
- Stdout carries only the MCP protocol. Library logging goes to stderr.
- The server exits when stdin closes.

Ways to get it:

1. In the desktop app: MCP dialog, "Install MCP server". Then copy the config for your AI tool.
2. From a release: unzip `talkback-mcp-<version>.zip` to a permanent location and register `talkback-mcp/bin/talkback-mcp`, for example `claude mcp add --scope user talkback -- <path>/talkback-mcp/bin/talkback-mcp`.
3. From source: `./gradlew :mcpServer:installDist`. This repository's `.mcp.json` registers `mcpServer/build/install/talkback-mcp/bin/talkback-mcp` as `talkback`.

## Repository layout

```
core/                 domain, data (adb), di        (src/commonMain, src/jvmMain, tests)
shared/               presentation and Compose UI   (src/commonMain, tests)
desktopApp/           launcher, packaging, bundling of APK and MCP zip
mcpServer/            MCP stdio server
buildSrc/             BuildDeveloperTalkbackApk task class
third_party/talkback  submodule: TalkBack fork with the remote control hook
.github/workflows/    release.yml
gradle/               version catalog, wrapper, daemon JVM pin
CLAUDE.md             guidance for Claude Code
```

## TalkBack fork

- Development happens in a separate full clone, not inside the submodule. Branch from `main`, merge back into `main`, push `main`. `master` is an untouched mirror of upstream.
- After changing the fork, bump the submodule pointer here: `git -C third_party/talkback fetch --depth 1 origin main && git -C third_party/talkback checkout <sha>`, then commit the pointer.
- Command names live in `RemoteCommands.java` in the fork and map to TalkBack shortcut actions.
- On a fresh emulator, TalkBack opens a one-time tutorial and permission prompts. Dismiss the tutorial with the `back` command and grant `POST_NOTIFICATIONS` and `READ_PHONE_STATE` with `adb shell pm grant com.android.talkback <permission>`.
- Scroll commands are named by finger direction: `scroll_up` moves the list forward, `scroll_down` back toward the top. `page_forward` and `page_back` are unambiguous.
