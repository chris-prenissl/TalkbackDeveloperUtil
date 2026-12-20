# Talkback Developer Util

## Overview

Talkback Developer Util is a desktop remote control for the TalkBack screen reader on Android devices and emulators connected over `adb`. It lets you test accessibility without a finger on the device.

- Click TalkBack gestures (next, previous, activate, scroll, home, back, ...) and see what it speaks.
- Install, uninstall, enable and disable a debuggable TalkBack build (the "developer TalkBack") on a device.
- Install an MCP server so AI coding tools can drive TalkBack.

Find the macOS app, the developer TalkBack APK and the MCP server on the [releases page](https://github.com/chris-prenissl/TalkbackDeveloperUtil/releases).

Unofficial tool. It is not affiliated with, endorsed by or sponsored by Google. TalkBack and Android are trademarks of Google LLC.

> **For debugging only. Do not trust the signing certificate of the developer TalkBack APK.**
>
> The developer TalkBack is a debuggable build with a remote control hook.

## Technologies

_Kotlin Multiplatform_ | _Compose Multiplatform_ | _Koin_ | _adb_ | _TalkBack_ | _MCP_ | _Gradle_ | _GitHub Actions_

## Images

<img src="screenshots/demo.gif" alt="Demo of the desktop app" height="400"/>
<img src="screenshots/desktop.png" alt="Desktop layout" height="400"/>
<img src="screenshots/narrow.png" alt="Narrow layout" height="400"/>

## Usage

There are two ways to work with it. Both end with TalkBack on a device that you can drive.

|              | Desktop app                                                     | Command line                                              |
|--------------|-----------------------------------------------------------------|-----------------------------------------------------------|
| For          | Clicking through a screen yourself                              | Letting an AI coding agent drive TalkBack                 |
| Features     | A window with buttons, speech log, mute and setup               | The MCP server and the developer TalkBack, set up by hand |
| Requirements | The macOS app, or Gradle and the Android SDK to run from source | `adb` and Java 21 (more if you build from source)         |

Both need `adb` and a device or emulator, see https://developer.android.com/tools/adb.

### Path 1: desktop app

Prerequisites when running from source: Git, and the Android SDK with platform `android-36` and NDK `28.2.13676358` (set `ANDROID_HOME` or `sdk.dir` in `local.properties`, see https://developer.android.com/studio/install). Gradle downloads the JDKs it needs. The released DMG needs none of this.

1. Get the app.
   - Released DMG: download it from the [releases page](https://github.com/chris-prenissl/TalkbackDeveloperUtil/releases). It is signed with a Developer ID certificate and notarized by Apple, so it opens normally. Check the file against `SHA256SUMS.txt` from the release.
   - From source: clone with the submodule, then start it. The TalkBack APK is built from the submodule on the first run (about a minute, then cached).

     ```bash
     git clone --recurse-submodules https://github.com/chris-prenissl/TalkbackDeveloperUtil.git
     cd TalkbackDeveloperUtil
     ./gradlew :desktopApp:run
     ```

     In an existing clone: `git submodule update --init --depth 1`
2. Pick a device, then use **Developer TalkBack** to install it and switch it on. If the device holds a build signed with another key, the app asks before replacing it.
3. Use the app:
   - Press the control buttons. Spoken output appears in the log, which you can export.
   - Top bar speaker icon: mutes TalkBack (the emulator stays quiet) and shows its output on the device screen.
   - Top bar MCP icon: installs the MCP server and shows a copyable config per AI tool (Claude Code, Claude Desktop, Cursor, VS Code, Windsurf, Gemini CLI, Codex).
   - Hamburger menu: hide the log, set a custom APK path.

### Path 2: command line (MCP server and developer TalkBack only)

No desktop app needed. You install the developer TalkBack on the device yourself and register the MCP server with your coding agent. Requires Java 21 on the `PATH` for the MCP server.

1. Get the two files.
   - Released files: download `developer-talkback-<version>.apk` and `talkback-mcp-<version>.zip` from the [releases page](https://github.com/chris-prenissl/TalkbackDeveloperUtil/releases).
   - From source (needs the prerequisites of path 1): clone with the submodule, then build both. The APK lands in `third_party/talkback/build/outputs/apk/phone/debug/talkback-phone-debug.apk` and the server in `mcpServer/build/install/talkback-mcp/`.

     ```bash
     ./gradlew :desktopApp:buildDeveloperTalkbackApk :mcpServer:installDist
     ```

2. Install the developer TalkBack and switch it on. Only one TalkBack can run at a time, so this replaces the stock one in the enabled list:

   ```bash
   adb install -r -g developer-talkback-<version>.apk
   adb shell settings put secure enabled_accessibility_services com.android.talkback/com.google.android.marvin.talkback.TalkBackService
   adb shell settings put secure accessibility_enabled 1
   ```

   - The second command replaces the whole list of enabled accessibility services. Read it first with `adb shell settings get secure enabled_accessibility_services`.
   - If the install fails with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, the device holds a build signed with another key. Run `adb uninstall com.android.talkback` and install again.
   - With several devices, add `-s <serial>` after `adb`.
   - A fresh install opens a one-time tutorial that covers the screen. Dismiss it with the `back` command once the server runs.
3. Unpack the MCP server. This is the folder the desktop app uses too:

   ```bash
   rm -rf ~/.talkback-developer-util/mcp/talkback-mcp
   mkdir -p ~/.talkback-developer-util/mcp
   unzip talkback-mcp-<version>.zip -d ~/.talkback-developer-util/mcp
   ```

   The launcher is then `~/.talkback-developer-util/mcp/talkback-mcp/bin/talkback-mcp`. When built from source it is `mcpServer/build/install/talkback-mcp/bin/talkback-mcp`. In the configs below, replace `/ABSOLUTE/PATH/TO/talkback-mcp` with the absolute path to the `talkback-mcp` folder, because config files do not expand `~`.
4. Register the server with your coding agent. Open the one you use:

<details>
<summary><b>Claude Code</b></summary>

```bash
claude mcp add --scope user talkback -- /ABSOLUTE/PATH/TO/talkback-mcp/bin/talkback-mcp
```

Check with `claude mcp list`.
</details>

<details>
<summary><b>Claude Desktop</b></summary>

Add to `~/Library/Application Support/Claude/claude_desktop_config.json`, then restart the app:

```json
{
  "mcpServers": {
    "talkback": {
      "command": "/ABSOLUTE/PATH/TO/talkback-mcp/bin/talkback-mcp",
      "args": []
    }
  }
}
```
</details>

<details>
<summary><b>Cursor</b></summary>

Add to `~/.cursor/mcp.json`:

```json
{
  "mcpServers": {
    "talkback": {
      "command": "/ABSOLUTE/PATH/TO/talkback-mcp/bin/talkback-mcp",
      "args": []
    }
  }
}
```
</details>

<details>
<summary><b>VS Code (Copilot)</b></summary>

Add to `.vscode/mcp.json`, or run **MCP: Open User Configuration**:

```json
{
  "servers": {
    "talkback": {
      "type": "stdio",
      "command": "/ABSOLUTE/PATH/TO/talkback-mcp/bin/talkback-mcp",
      "args": []
    }
  }
}
```
</details>

<details>
<summary><b>Windsurf</b></summary>

Add to `~/.codeium/windsurf/mcp_config.json`:

```json
{
  "mcpServers": {
    "talkback": {
      "command": "/ABSOLUTE/PATH/TO/talkback-mcp/bin/talkback-mcp",
      "args": []
    }
  }
}
```
</details>

<details>
<summary><b>Gemini CLI</b></summary>

Add to `~/.gemini/settings.json`:

```json
{
  "mcpServers": {
    "talkback": {
      "command": "/ABSOLUTE/PATH/TO/talkback-mcp/bin/talkback-mcp",
      "args": []
    }
  }
}
```
</details>

<details>
<summary><b>Codex CLI</b></summary>

Add to `~/.codex/config.toml`:

```toml
[mcp_servers.talkback]
command = "/ABSOLUTE/PATH/TO/talkback-mcp/bin/talkback-mcp"
args = []
```
</details>

<details>
<summary><b>Any other client (project <code>.mcp.json</code>)</b></summary>

Put this in a `.mcp.json` in the project root:

```json
{
  "mcpServers": {
    "talkback": {
      "type": "stdio",
      "command": "/ABSOLUTE/PATH/TO/talkback-mcp/bin/talkback-mcp",
      "args": []
    }
  }
}
```
</details>

5. Check it works: ask the agent to list the connected devices with the `talkback` server, then to press `next` and tell you what TalkBack said. The tools are `help`, `list_devices`, `talkback_command` and `talkback_events`.

#### Help and skills for coding agents

The server explains itself. It sends short instructions when the agent connects, and a `help` tool and a `help` prompt return the full guide: the tools, every command name, a typical walk through a screen and what to do when nothing happens. Ask the agent to call the `talkback` `help` tool, or in Claude Code type `/mcp__talkback__help`.

Two optional skills go further. The MCP server works without them.

| Skill                     | What it does                                                                                                    |
|---------------------------|-----------------------------------------------------------------------------------------------------------------|
| `talkback-remote-control` | Teaches an agent the four tools, the command names and how to handle speech timing and device checks            |
| `talkback-screen-audit`   | Builds on the first one: walks a screen with `next`, collects what is spoken and reports accessibility problems |

Install them into your project with the [skills CLI](https://github.com/vercel-labs/skills), from your project's folder:

```bash
npx skills add chris-prenissl/TalkbackDeveloperUtil
```

It lists the two skills and asks which agents to install them for. It copies them into your project's `.agents/skills/`, which Codex, Gemini CLI, GitHub Copilot, OpenCode and others read, and links them for Claude Code. To skip the questions:

```bash
npx skills add chris-prenissl/TalkbackDeveloperUtil \
  --skill talkback-remote-control --skill talkback-screen-audit --agent claude-code codex -y
```

Add `-g` to install for every project instead of the current one. Start a new agent session afterwards. The source of the skills is the `skills/` folder of this repository.

### Run each feature

| Feature                               | Command                                                                                                              |
|---------------------------------------|----------------------------------------------------------------------------------------------------------------------|
| Desktop app                           | `./gradlew :desktopApp:run`                                                                                          |
| Desktop app with hot reload           | `./gradlew :desktopApp:hotRun --auto`                                                                                |
| Build only the developer TalkBack APK | `./gradlew :desktopApp:buildDeveloperTalkbackApk`                                                                    |
| MCP server from source                | `./gradlew :mcpServer:installDist`, then run `mcpServer/build/install/talkback-mcp/bin/talkback-mcp` (needs Java 21) |
| Tests                                 | `./gradlew :core:jvmTest :shared:jvmTest`                                                                            |
| Test coverage                         | `./gradlew coverageReport` (HTML in `build/reports/jacoco/coverageReport/html/`)                                     |
| macOS app and DMG                     | `./gradlew :desktopApp:packageDmg` (output in `desktopApp/build/compose/binaries/main/`)                             |

### Structure

| Module                 | What it is                                                                                             |
|------------------------|--------------------------------------------------------------------------------------------------------|
| `:core`                | Domain and adb layer, no UI. Models, use cases, adb implementations, Koin modules.                     |
| `:shared`              | Compose UI and presentation (MVVM, one `onEvent` entry point) and the design system in `ui.theme`.     |
| `:desktopApp`          | Launcher and packaging. Bundles the developer TalkBack APK and the MCP server zip.                     |
| `:mcpServer`           | MCP server over stdio. Tools: `help`, `list_devices`, `talkback_command`, `talkback_events`.           |
| `buildSrc`             | Gradle task that builds the TalkBack APK.                                                              |
| `skills`               | Agent skills: how to use the MCP tools, and how to audit a screen with them.                           |
| `third_party/talkback` | Git submodule: [TalkBack fork](https://github.com/chris-prenissl/talkback) with a remote control hook. |

How the pieces connect: the app talks to TalkBack through `adb` (commands as broadcasts, speech read from logcat). The TalkBack APK is built from the submodule and the MCP server is zipped, and both are bundled into the desktop app, which installs them on demand.

`CLAUDE.md` has the detailed architecture, conventions and the TalkBack fork workflow.

### Release

GitHub, Actions, **Release macOS**, Run workflow. Choose `patch`, `minor` or `major` (or enter an exact version). The next version is counted up from the highest `v*` tag, pre-releases included. Tick **dry run** to build, sign and notarize without publishing: the files stay in the run as the `release-files-<version>` artifact for 14 days, and a browser download of the DMG gets the quarantine flag, so it tests what users will see. The workflow runs the tests, builds the TalkBack APK from source, packages, signs and notarizes the DMG, builds the MCP zip, and publishes a GitHub release with the DMG, the developer TalkBack APK and the MCP zip, plus `SHA256SUMS.txt`. The DMG is built for Apple Silicon (`arm64`) only, because it bundles the runtime of the build machine. On an Intel Mac, run the app from source.

Only the repository owner can run it, and only through the `release` environment, which holds the signing secrets (see `CLAUDE.md`, "Release signing"). For a local signed build, keep the Developer ID certificate in your login keychain and run `./gradlew :desktopApp:notarizeDmg -PmacSigningIdentity="<name> (<team id>)" --no-configuration-cache` with `NOTARIZATION_APPLE_ID`, `NOTARIZATION_PASSWORD` and `NOTARIZATION_TEAM_ID` set. Without `macSigningIdentity`, `packageDmg` builds an unsigned DMG as before.

## Contributing and security

- [CONTRIBUTING.md](CONTRIBUTING.md): how to build, test and propose changes. The `main` branch is protected: changes come in through pull requests that the maintainer reviews.
- [SECURITY.md](SECURITY.md): how to report a vulnerability.
- [CHANGELOG.md](CHANGELOG.md): what changed per release.

## License

This project is licensed under the Apache License 2.0 - see the [LICENSE](LICENSE) file for details.

The bundled developer TalkBack is a modified build of Google's TalkBack, also Apache-2.0, see [NOTICE](NOTICE). Its source is in the [fork](https://github.com/chris-prenissl/talkback). Other bundled components, among them the LGPL libraries inside the developer TalkBack, are listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). The DMG, the MCP zip and every release carry `LICENSE`, `NOTICE` and `THIRD_PARTY_NOTICES.md`.

Anything on the device that can send the developer TalkBack's broadcast can drive TalkBack (see the debugging-only warning at the top). The MCP server hands the text that TalkBack speaks to the AI tool you connect, so that text can reach your AI provider.
