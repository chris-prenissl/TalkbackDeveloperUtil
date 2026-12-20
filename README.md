# Talkback Developer Util

Desktop remote control for the TalkBack screen reader on Android devices and emulators connected over `adb`.

- Click TalkBack gestures and see what it speaks.
- Install, uninstall, enable and disable a debuggable TalkBack build (the "developer TalkBack") on a device.
- Install an MCP server so AI coding tools can drive TalkBack.

Kotlin Multiplatform + Compose Multiplatform, desktop (JVM) only. Releases are macOS.

Unofficial tool. It is not affiliated with, endorsed by or sponsored by Google. TalkBack and Android are trademarks of Google LLC.

## Structure

| Module                 | What it is                                                                                         |
|------------------------|----------------------------------------------------------------------------------------------------|
| `:core`                | Domain and adb layer, no UI. Models, use cases, adb implementations, Koin modules.                 |
| `:shared`              | Compose UI and presentation (MVVM, one `onEvent` entry point) and the design system in `ui.theme`. |
| `:desktopApp`          | Launcher and packaging. Bundles the developer TalkBack APK and the MCP server zip.                 |
| `:mcpServer`           | MCP server over stdio. Tools: `list_devices`, `talkback_command`, `talkback_events`.               |
| `buildSrc`             | Gradle task that builds the TalkBack APK.                                                          |
| `third_party/talkback` | Git submodule: TalkBack fork with a remote control hook.                                           |

How the pieces connect: the app talks to TalkBack through `adb` (commands as broadcasts, speech read from logcat). The TalkBack APK is built from the submodule and the MCP server is zipped, and both are bundled into the desktop app, which installs them on demand.

## Build

Requirements: Git, `adb`, Android SDK with platform `android-36` and NDK `28.2.13676358` (set `ANDROID_HOME` or `sdk.dir` in `local.properties`). Gradle downloads the JDKs it needs.

```
git clone --recurse-submodules https://github.com/chris-prenissl/TalkbackDeveloperUtil.git
# or, in an existing clone: git submodule update --init --depth 1
```

The TalkBack APK is built from the submodule automatically on the first run or package (about a minute, then cached).

## Run each feature

| Feature                               | Command                                                                                                              |
|---------------------------------------|----------------------------------------------------------------------------------------------------------------------|
| Desktop app                           | `./gradlew :desktopApp:run`                                                                                          |
| Desktop app with hot reload           | `./gradlew :desktopApp:hotRun --auto`                                                                                |
| Build only the developer TalkBack APK | `./gradlew :desktopApp:buildDeveloperTalkbackApk`                                                                    |
| MCP server from source                | `./gradlew :mcpServer:installDist`, then run `mcpServer/build/install/talkback-mcp/bin/talkback-mcp` (needs Java 21) |
| Tests                                 | `./gradlew :core:jvmTest :shared:jvmTest`                                                                            |
| macOS app and DMG                     | `./gradlew :desktopApp:packageDmg` (output in `desktopApp/build/compose/binaries/main/`)                             |

In the desktop app:

- Pick a device, then use **Developer TalkBack** to install it and switch it on.
- Press the control buttons. Spoken output appears in the log, which you can export.
- Top bar MCP icon: installs the MCP server and shows a copyable config per AI tool (Claude Code, Claude Desktop, Cursor, VS Code, Windsurf, Gemini CLI, Codex).
- Hamburger menu: hide the log, set a custom APK path.

## Release

GitHub, Actions, **Release macOS**, Run workflow. Choose `patch`, `minor` or `major` (or enter an exact version). The workflow runs the tests, builds the TalkBack APK from source, packages the DMG and the MCP zip, and publishes a GitHub release with both plus `SHA256SUMS.txt`.

The DMG is unsigned: on first open, right-click and choose Open.

## Contributing, security, license

- [CONTRIBUTING.md](CONTRIBUTING.md): how to build, test and propose changes.
- [SECURITY.md](SECURITY.md): how to report a vulnerability.
- [CHANGELOG.md](CHANGELOG.md): what changed per release.
- [LICENSE](LICENSE) (Apache-2.0) and [NOTICE](NOTICE): the bundled developer TalkBack is a modified build of Google's TalkBack, also Apache-2.0. Its source is in the [fork](https://github.com/chris-prenissl/talkback).

`CLAUDE.md` has the detailed architecture, conventions and the TalkBack fork workflow.
