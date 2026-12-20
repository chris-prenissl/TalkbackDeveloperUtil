# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Overview

Kotlin Multiplatform + Compose Multiplatform project, currently targeting **Desktop (JVM) only**.

Package root: `de.christophprenissl.talkbackdeveloperutil`.

The desktop app is a remote control for TalkBack on adb devices (see Architecture).

## Commands

- Run desktop app: `./gradlew :desktopApp:run`
- Run with hot reload: `./gradlew :desktopApp:hotRun --auto`
- All shared tests: `./gradlew :shared:jvmTest`
- Test coverage of the whole project merged (JaCoCo): `./gradlew coverageReport`, then open `build/reports/jacoco/coverageReport/html/index.html`. The table is printed to the console and written to `summary.md` next to the report (`CoverageSummary` task in `buildSrc`). CI runs it in the `coverage` job and copies the table to the run page.
- Single test: `./gradlew :shared:jvmTest --tests "de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.RemoteControlViewModelTest"` (append `.methodName` for one method)
- Package installers (Dmg/Msi/Deb): `./gradlew :desktopApp:packageDistributionForCurrentOS`

Hot reload notes:

- Hot reload is bundled in the Compose Multiplatform Gradle plugin (no separate plugin entry).
- `--auto` recompiles and reloads on source save. Without it, run `./gradlew :desktopApp:reload` after edits.
- The first run auto-downloads JetBrains Runtime 25 via toolchains (the build uses it, not the system JDK 17).
- The `hotMcpServer` task exists for agent access to the running app.

No lint/format tooling is configured (only `kotlin.code.style=official`).

## Architecture

Gradle modules (`settings.gradle.kts`): `:core`, `:shared`, `:desktopApp`, `:mcpServer`.

Where code goes:

- UI and presentation: `:shared/commonMain`.
- Business logic: `:core`.
- `:desktopApp`: window and packaging concerns only.

Platform-specific code uses `expect`/`actual` (none in `:shared` at the moment): put the `expect` in `commonMain` and one `actual` per target in its source set.

### `:desktopApp`

Plain Kotlin/JVM module, thin launcher.

- `main.kt` opens a Compose `Window`.
- It starts Koin (`KoinApplication` with `jvmPlatformModule`, `coreModule`, `presentationModule` and a desktop module for `LogExporter` and `ClipboardWriter`).
- It calls `App` from `:shared`.
- It owns the native packaging config (`compose.desktop.application`, main class `de.christophprenissl.talkbackdeveloperutil.MainKt`).
- App name is `Talkback Developer Util` (`packageName`, dock name, window title from `Strings.App.TITLE`). The bundle id stays `de.christophprenissl.talkbackdeveloperutil` (`macOS.bundleID`).

### `:core`

KMP library (jvm target only, JDK 21) with no UI, layered as clean architecture.

Dependencies point inward: `data` -> `domain`, never the reverse.

**`domain`**

- `Outcome`.
- Models: `Device`, `TalkbackCommand`, `TalkbackEvent`, `TalkbackStatus`, `AppSettings`, `McpServerStatus`.
- Repository interfaces: `DeviceRepository`, `TalkbackRepository`, `SettingsRepository`, `DeveloperApkSource`, `McpServerInstaller`.
- One use case per action: `GetDevices`, `ResolveDevice`, `ConnectDevice`, `PerformTalkbackCommand`, `ObserveSettings`, `UpdateSettings`, `GetMcpServerStatus`, `InstallMcpServer`, `GetTalkbackStatus`, `SetDeveloperTalkbackEnabled`, `SetSpeechMuted`, `InstallDeveloperTalkback`, `UninstallDeveloperTalkback`, `ReadTalkbackEvents`.
- Pure Kotlin, tested with fake repositories.

**`data`** (adb implementations)

- `data.process`: the `ProcessRunner` (one-shot) and `ProcessStreamer` (long-lived `RunningProcess`) seams, both implemented by `JvmProcessRunner` in jvmMain.
- `data.adb`: `AdbClient`, `AdbDeviceRepository` and `AdbLocator` (jvmMain). The locator finds `adb` without relying on the `PATH` (`ADB_PATH`, `PATH`, `ANDROID_HOME`/`ANDROID_SDK_ROOT`, default SDK folders, Homebrew), because an app started from Finder has a minimal `PATH`. Desktop app and MCP server both use it.
- `data.talkback`: `TalkbackDevices` (a Koin singleton) keeps one `TalkbackSetup` and one `TalkbackRemote` per serial, so nothing is rebuilt per call. `AdbTalkbackRepository` uses it and keeps one `TalkbackConnection` per device:
  - A persistent `adb shell` (`AdbShellSession`). Commands are written to its stdin and end with a marker line, so a click costs no process spawn.
  - A persistent `adb logcat` (`TalkbackEventStream`). Speech arrives as a `SharedFlow`, no polling.
- `TalkbackRemote` sends commands with `cmd activity broadcast` (much faster than `am broadcast`).
- `TalkbackSetup` enables or disables the developer TalkBack through `enabled_accessibility_services` and installs with `adb install -r -g`. When the device holds a build signed with another key (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`), the install fails with `FailureKind.SignatureMismatch`. The app then asks for confirmation (`ReplaceInstallDialog`); on confirm it runs the install again with `replaceIfSignedDifferently`, which uninstalls that build, installs and turns the service back on if it was on.

**`di`** (Koin)

- `coreModule(adbPath)` binds `AdbClient`, the repositories and every use case.
- `jvmPlatformModule` (jvmMain) supplies:
  - `ProcessRunner` and `ProcessStreamer`.
  - `SettingsRepository` (`PreferencesSettingsRepository`, java.util.prefs).
  - `DeveloperApkSource` (`BundledDeveloperApkSource`).
  - `McpServerInstaller` (`BundledMcpServerInstaller`).
- `:desktopApp` and `:mcpServer` both load these modules.

`BundledMcpServerInstaller` extracts the bundled `talkback/talkback-mcp.zip` to `~/.talkback-developer-util/mcp/talkback-mcp`, replacing any earlier copy.

### Bundled developer APK

The APK is not committed. Gradle builds it from the submodule.

- `:desktopApp:buildDeveloperTalkbackApk` is registered in `desktopApp/build.gradle.kts`.
- Its cacheable task class `BuildDeveloperTalkbackApk` lives in `buildSrc` (package `buildlogic`: a package folder named `build` would be git-ignored by `**/build/`).
- It runs the submodule's own wrapper (`assemblePhoneDebug`) with:
  - JDK 17 via toolchain.
  - The SDK from `ANDROID_HOME`, the root `local.properties` `sdk.dir`, or `~/Library/Android/sdk`.
- `processResources` bundles the result as `talkback/developer-talkback.apk`.
- Every run, `hotRun` and packaging task therefore builds it first.

Signing:

- The task always signs with `signing/developer-talkback-debug.keystore` (alias `androiddebugkey`, password `android`), so local and CI builds carry one key and `adb install -r` never hits a signature mismatch.
- `signing/developer-talkback-signing.init.gradle.kts` is passed with `--init-script` and points the submodule's `signingConfigs.debug` at the keystore given by `-PdeveloperTalkbackKeystore`. No fork change is needed.
- The key is public on purpose (a debug key, not a secret). Never reuse it for a release or store build.
- A build made by hand in the dev clone uses `~/.android/debug.keystore` unless run with `--init-script <repo>/signing/developer-talkback-signing.init.gradle.kts -PdeveloperTalkbackKeystore=<repo>/signing/developer-talkback-debug.keystore`.

Caching behaviour:

- Inputs are the submodule sources minus build output and generated files.
- The task is UP-TO-DATE or FROM-CACHE unless TalkBack sources changed.
- The first build takes about a minute and needs NDK 28.2 installed.

Other notes:

- `processResources` also bundles `:mcpServer:distZip` as `talkback/talkback-mcp.zip` for the MCP setup dialog.
- `LICENSE`, `NOTICE` and `THIRD_PARTY_NOTICES.md` (repo root) are bundled into the desktop resources (`legal/`), the MCP zip and the release assets (Apache 2.0 needs the license with every binary, the APK contains LGPL libraries). Update `THIRD_PARTY_NOTICES.md` when a dependency or a TalkBack library changes.
- The submodule must be initialised.
- `:core` tests and `:mcpServer` do not build the APK.
- `InstallDeveloperTalkback` takes the path from `DeveloperApkSource`: the custom path from settings if set, else the bundled APK extracted to the temp dir.

### `:shared`

MVVM with one event entry point.

`presentation.remotecontrol` holds:

- `RemoteControlViewModel`: androidx `ViewModel`, injected with use cases by Koin via `presentationModule`.
- `RemoteControlEvent`: sealed. The only input is `onEvent(event)`, handled in one `when`.
- `RemoteControlViewState`: what the UI renders, exposed as `state: StateFlow`.
- `messages: Flow<String>` for one-shot snackbar texts.

View model behaviour:

- Polls devices every 3 s for its lifetime.
- Connects to a newly selected device, so the first click is already fast.
- Runs commands without any lock, so clicks never queue behind polling or earlier speech collection.
- Builds labels and summaries.

Design system (`ui.theme`, everything visual and textual lives here):

- `Dimens`: spacing scale (`SpaceTiny` to `SpaceXLarge`), semantic paddings/spacings, icon and control sizes, layout breakpoints and dialog limits.
- `Strings`: every UI text, grouped per screen area; parametrised texts are functions.
- `Theme`, `Color`, `Typography`, `Shapes`: `TalkbackTheme` wraps the app.
- `McpIcon`: custom vector icon.
- UI files use these and never hardcode `dp` values or text literals.
- Text produced by the view model (device labels, setup summaries, snackbar messages, MCP client configs) stays in `presentation`.

UI (`ui.remotecontrol`) is stateless Compose:

- `RemoteControlScreen(state, messages, onEvent)`.
- `App` gets the view model with `koinViewModel()`.
- `CommandPresentation` maps each `TalkbackCommand` to an icon (label and description come from `Strings`).
- `Panel` and `HelperText` are the shared card and secondary-text building blocks.
- The layout switches at 840 dp: two panes above, one column below (controls first, then the speech log).

Settings drawer (hamburger, `SettingsDrawer`):

- Hide the TalkBack log. Hiding keeps recording.
- Custom APK path.
- Export the log through the `LogExporter` interface (desktop: `AwtLogExporter`, a save dialog; the text comes from `TalkbackLogFormatter`).

MCP dialog (top bar MCP icon, `McpSetupDialog`):

- Installs the server.
- Shows a config per AI tool from `McpClientConfigs`:
  - Claude Code command.
  - `mcpServers` JSON for Claude Desktop, Cursor, Windsurf, Gemini CLI and project `.mcp.json`.
  - VS Code `servers` JSON.
  - Codex TOML.
- Each config has a copy button (`ClipboardWriter`, desktop `AwtClipboardWriter`).
- Cursor and VS Code also get install deep links.
- Copy needs the server installed first.

### `:mcpServer`

JVM app (JDK 21) exposing the `:core` use cases (wired by Koin in `Main.kt`) as an MCP stdio server.

Tools:

- `help`: the guide for agents, also served as the `help` prompt and as the server instructions (`HelpGuide`). It builds the command list from `TalkbackCommand`, so it stays current.
- `list_devices`.
- `talkback_command`: sends the action, returns what TalkBack then speaks.
- `talkback_events`.

Build and register:

- Build with `./gradlew :mcpServer:installDist`.
- The binary is `mcpServer/build/install/talkback-mcp/bin/talkback-mcp` and is registered as `talkback` in `.mcp.json`.

Runtime:

- Needs `java` 21 on the PATH. The machine default is 21 (`export JAVA_HOME=$(/usr/libexec/java_home -v 21)` in `~/.zshrc`). A Java 17 default fails with `UnsupportedClassVersionError`.
- `ADB_PATH` overrides the adb binary; otherwise `AdbLocator` finds it.
- Stdout belongs to the protocol. `Main.kt` points `System.out` at stderr so library log output (kotlin-logging prints a banner) cannot corrupt the stream.
- The server exits when stdin reaches end of input (the MCP shutdown signal) instead of relying on the SDK's `onClose`, which sometimes never fired and left the process running.

## Code style

- No comments in code (no KDoc, no inline, no explanatory block comments).
  - Express intent through good names for modules, types, functions and variables.
  - Extract a well-named function instead of explaining a block.
  - Applies to Kotlin here and to code added in the TalkBack fork.
- A `companion object` is the first member of its class body, above properties and functions (enum entries still come first).
- Remove unused code instead of leaving it behind (see Definition of done).

## Definition of done

Run this as the last step of every task that changed code, before reporting back. It is a task of its own, not optional.

1. Read the IDE diagnostics (`mcp__ide__getDiagnostics`) for each touched file.
   - If the call times out (it often does), fall back to a clean build with all warnings: `./gradlew clean compileKotlinJvm compileTestKotlinJvm :desktopApp:compileKotlin :mcpServer:compileKotlin :buildSrc:compileKotlin --rerun-tasks --warning-mode all`.
2. Fix every warning and error. Report any diagnostic left on purpose, with the reason.
3. Remove unused imports, declarations, strings, dimens and dependencies. Prefer imports over inline fully-qualified names.
4. Run the tests: `./gradlew :core:jvmTest :shared:jvmTest`.
5. Check that every new file is not git-ignored (`git status`, `git check-ignore -v <file>`), for example a package folder named `build` is ignored by `**/build/`.
6. Do not commit. The user commits.

## Tooling

- Serena MCP (LSP-backed symbol search/edit, Kotlin language server) is configured in `.mcp.json`, project config in `.serena/project.yml`.
  - Prefer its symbol tools over grep for navigating Kotlin code.
  - Requires `uv` (`brew install uv`).
- Third-party project skills cover Compose Multiplatform, focus/keyboard navigation, state/effects, performance, coroutines/Flow, and `gradle-run`.
  - They come from other authors' repositories, live in `.agents/skills/` with links in `.claude/skills/`, and are pinned in `skills-lock.json`.
  - Both folders are git-ignored. Do not commit them: redistributing them is the authors' call, not ours. Restore them with the skills CLI.
- Our own skills live in `skills/`, tracked, so `npx skills add chris-prenissl/TalkbackDeveloperUtil` finds them.
  - `.agents/skills/` (the shared folder that Codex, Gemini CLI, Copilot and others read) and `.claude/skills/` only hold local links to them. Both are git-ignored.
  - `talkback-remote-control`: the MCP tools, the command names and handling of speech timing.
  - `talkback-screen-audit`: builds on the first one, walks a screen and reports accessibility problems. Keep tool and command facts in the first skill only.
  - `skills-lock.json` pins each with a SHA-256 fingerprint (`sourceType: local`, source `./skills/<skill>`).
  - After editing one, refresh its hash. `npx skills add` on a path in `skills/` would replace the local link, so recompute it instead and edit the entry by hand. `npx skills list` marks a copy that differs from the lock as `modified`.
  - A new skill needs a folder in `skills/`, links in `.agents/skills/` and `.claude/skills/` (`ln -s ../../skills/<skill> .agents/skills/<skill>`, `ln -s ../../.agents/skills/<skill> .claude/skills/<skill>`) and a lock entry.

## TalkBack submodule

`third_party/talkback` is a shallow submodule of the fork `chris-prenissl/talkback` (upstream: `google/talkback`).

- It tracks the fork's `main` branch (the fork's default).
- `main` holds our changes only.
- `master` is the untouched mirror of upstream and is never developed on.
- Fresh clone: `git clone --recurse-submodules <url>` or `git submodule update --init --depth 1`.
- Serena ignores `third_party/**`.
- Upstream has no adb control hook. Ours lives on the fork's `main` (see the protocol below).
- Bump the submodule pointer here after changing the fork.

### Development workflow

Development happens in a separate full clone at `~/Projects/android/talkback`, not inside the submodule.

- Remotes: `origin` = the fork, `upstream` = google/talkback.
- Workflow: branch from `main`, merge back into `main`, push `main`, delete the feature branch.
- Then in this repo run `git -C third_party/talkback fetch --depth 1 origin main && git -C third_party/talkback checkout <sha>` and commit the pointer.
- To pull in upstream changes, in the clone run `git fetch upstream && git checkout master && git merge --ff-only upstream/master && git push origin master`, then merge `master` into `main`.
- A submodule worktree must live inside the parent repo, so it cannot be moved out or symlinked.

### Remote control protocol

Fork branch `main`, debuggable APKs only.

- Package: `com.android.talkback`.
- Service: `com.android.talkback/com.google.android.marvin.talkback.TalkBackService`.

Sending a command:

- Run `adb shell am broadcast -a com.android.talkback.remote.COMMAND --es command <name>`.
- The broadcast reply is `data="ok"` (result -1) or the list of valid names (result 1).

Reading output:

- Run `adb logcat -s TalkbackRemote:I`.
- Output is JSON lines: `{"event":"speech","text":...}`, `{"event":"command","name":...}`, `{"event":"rejected","name":...}`.

Notes:

- Command names live in `RemoteCommands.java` and map to TalkBack shortcut actions.
- Speech commands live in `RemoteSpeechControl.java`:
  - `mute_speech` sets the TTS volume to 0 and turns on the on-device speech overlay (the "Display speech output" developer setting), remembering the previous overlay state.
  - `unmute_speech` restores both.
  - `speech_state` replies `data="muted=<true|false>"`.
- TalkBack's own voice feedback toggle (`TOGGLE_VOICE_FEEDBACK`) is not used: it returns early in `SpeechControllerImpl.speak`, so nothing reaches the log or the overlay while it is off.
- An older developer TalkBack rejects the speech commands (result 1). The app then asks for an update; `speech_state` counts as not muted.
- Only one TalkBack may be enabled at a time, so disable the stock `com.google.android.marvin.talkback` service first.

### Building TalkBack

- The Gradle build needs AGP 8.11 and therefore Gradle 8.14 (not the system Gradle 9.x). The clone has its own wrapper.
- Build command in the clone: `ANDROID_HOME=~/Library/Android/sdk JAVA_HOME=<JDK 17> ./gradlew assemblePhoneDebug`.
- Its `applicationId` is `com.android.talkback`, so it installs next to the stock `com.google.android.marvin.talkback` without a signature clash.

Native code:

- Built with NDK 28.2.13676358 (declared once in the fork's `shared.gradle`, must be installed).
- This keeps arm64 libraries 16 KB page aligned, which 16 KB emulator images and Play require.
- Check with `llvm-readelf -lW <lib>`: every `LOAD` segment should show `0x4000`.
- The 32-bit `armeabi-v7a` libraries stay 4 KB aligned.

### Emulator notes

- After installing a fresh build, TalkBack opens a one-time tutorial and permission prompts that cover the screen.
- Dismiss the tutorial with the `back` command.
- Run `adb shell pm grant com.android.talkback android.permission.POST_NOTIFICATIONS` and `android.permission.READ_PHONE_STATE`.
- Scroll commands are named by finger direction: `scroll_up` moves the list forward, `scroll_down` back toward the top.
- `page_forward`/`page_back` are unambiguous.

## Release signing

The **Release macOS** workflow signs and notarizes the DMG with an Apple Developer ID certificate.

- Only the repository owner can run it (`if: github.actor == github.repository_owner`). The job uses the GitHub environment `release`, which holds the secrets and is limited to `main`.
- Environment secrets: `MACOS_CERTIFICATE_BASE64` (the Developer ID Application certificate with its private key, exported as `.p12` and base64 encoded), `MACOS_CERTIFICATE_PASSWORD` (the password chosen at export), `MACOS_SIGNING_IDENTITY` (`Name (TEAMID)`, without the `Developer ID Application:` prefix), `APPLE_ID`, `APPLE_APP_SPECIFIC_PASSWORD`, `APPLE_TEAM_ID`.
- The workflow builds a temporary keychain from the certificate (the key is usable only by `codesign` and `security`, not by every app), passes it to Gradle with `-PmacSigningKeychain`, and deletes it at the end of the job, also on failure.
- `desktopApp/build.gradle.kts` signs only when `-PmacSigningIdentity` is set. Notarization reads `NOTARIZATION_APPLE_ID`, `NOTARIZATION_PASSWORD` and `NOTARIZATION_TEAM_ID` from the environment, never from Gradle properties.
- `:desktopApp:notarizeDmg` builds the DMG, submits it with `notarytool`, waits and staples the ticket. The Compose task does not support the configuration cache, so the workflow runs with `--no-configuration-cache`.
- The workflow then checks the result: `stapler validate` on the DMG, then it mounts the DMG and runs `codesign --verify` and `spctl` on the app inside.
- The next version comes from the highest `v*` tag (`sort -V`), because `gh release view` ignores pre-releases. The runner must be `arm64` (checked first); the asset is named `...-macos-arm64.dmg`.
- Input `dry_run` skips only `gh release create`. The release files are always uploaded as an artifact before that step, so a failed publish does not lose the signed DMG.
- Step order keeps secrets away from third-party build code: build, test and the APK first without secrets, then a check that the APK exists, then signing with `-x :desktopApp:buildDeveloperTalkbackApk`.
- The release job runs `setup-gradle` with `cache-disabled: true`: it neither restores compiled outputs from earlier runs nor writes a cache that other jobs would reuse, so a release is always built from the checked-out sources.
- Never commit the certificate, its password or the Apple credentials.

## Build config notes

- Dependencies and versions are in the version catalog `gradle/libs.versions.toml`; modules use `libs.*` aliases. Root `build.gradle.kts` declares plugins with `apply false` and holds the merged `coverageReport` task (JaCoCo, version in the catalog). Every module and `buildSrc` is included automatically. Every module must have `jacoco` in its `plugins {}` block, the build fails otherwise. Only modules with a test source folder run their tests for the report, so `coverageReport` never builds the developer TalkBack APK (CI has no submodule); the root sets the JaCoCo version for all. `mcpServer`, `desktopApp` and `buildSrc` have no tests yet, so they count as 0%. The report leaves out generated resource classes and Compose `ComposableSingletons`.
- Gradle configuration cache and build cache are enabled (`gradle.properties`).
- JVM toolchain is resolved via the foojay plugin; `gradle/gradle-daemon-jvm.properties` pins the daemon JVM.
- `local.properties` is machine-specific; don't commit changes to it.
