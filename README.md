# Talkback Developer Util

## Overview

Talkback Developer Util is a desktop remote control for the TalkBack screen reader on Android devices and emulators connected over `adb`. It lets you test accessibility without a finger on the device.

- Click TalkBack gestures (next, previous, activate, scroll, home, back, ...) and see what it speaks and which element has focus.
- Install, uninstall, enable and disable a debuggable TalkBack build (the "developer TalkBack") on a device.
- Install an MCP server so AI coding tools can access TalkBack.

Find the macOS app, the developer TalkBack APK and the MCP server on the [releases page](https://github.com/chris-prenissl/TalkbackDeveloperUtil/releases).

Unofficial tool. It is not affiliated with, endorsed by or sponsored by Google. TalkBack and Android are trademarks of Google LLC.

## Technologies

_Kotlin Multiplatform_ | _Compose Multiplatform_ | _Koin_ | _adb_ | _TalkBack_ | _MCP_ | _Java_ | _Talkback_

## Images

<img src="screenshots/demo.gif" alt="Demo of the desktop app" height="400"/>
<img src="screenshots/desktop.png" alt="Desktop layout" height="400"/>
<img src="screenshots/narrow.png" alt="Narrow layout" height="400"/>

## Usage

|              | Desktop app                                                     | Command line                                              |
| ------------ | --------------------------------------------------------------- | --------------------------------------------------------- |
| For          | Clicking through a screen yourself                              | Letting an AI coding agent drive TalkBack                 |
| Features     | A window with buttons, speech log, mute and setup               | The MCP server and the developer TalkBack, set up by hand |
| Requirements | The macOS app, or Gradle and the Android SDK to run from source | `adb` and Java 21 (more if you build from source)         |

Both need `adb` and a device or emulator, see https://developer.android.com/tools/adb.

### Path 1: desktop app

Prerequisites when running from source: Git, and the Android SDK with platform `android-36` and NDK `28.2.13676358` (set `ANDROID_HOME` or `sdk.dir` in `local.properties`, see https://developer.android.com/studio/install). Gradle downloads the JDKs it needs. The released DMG needs none of this.

1. Get the app
   - Released DMG: download it from the [releases page](https://github.com/chris-prenissl/TalkbackDeveloperUtil/releases).
   - From source: clone with the submodule, then start it.

     ```bash
     git clone --recurse-submodules https://github.com/chris-prenissl/TalkbackDeveloperUtil.git
     cd TalkbackDeveloperUtil
     ./gradlew :desktopApp:run
     ```

     In an existing clone: `git submodule update --init --depth 1`

   > The keys inside `signing/developer-talkback-debug.keystore` are only for providing identity between installs. They are not guarantee source safety

2. Run the app, pick a device, then install **Developer TalkBack** and toggle switch on
3. On the first install, TalkBack opens dialogs and a tutorial on the device. Accept the dialogs and close the tutorial with **Finish**.

   <img src="screenshots/tutorial.png" alt="TalkBack tutorial on the device, with the Finish button focused" height="300"/>

4. Use the app:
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

   - The second command replaces the whole list of enabled accessibility services. Read it first with `adb shell settings get secure enabled_accessibility_services`
   - If the install fails with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, the device holds a build signed with another key. Run `adb uninstall com.android.talkback` and install again
   - With several devices, add `-s <serial>` after `adb`
   - A fresh install opens a one-time tutorial that covers the screen. Dismiss it with the `back` command once the server runs

3. Unpack the MCP server. This is the folder the desktop app uses too:

   ```bash
   rm -rf ~/.talkback-developer-util/mcp/talkback-mcp
   mkdir -p ~/.talkback-developer-util/mcp
   unzip talkback-mcp-<version>.zip -d ~/.talkback-developer-util/mcp
   ```

4. Register the server with your coding agent.

   **Server does not connect?** Run `talkback-mcp/bin/talkback-mcp` in a terminal to see the reason. `UnsupportedClassVersionError` means Java is too old. talkback-mcp requires JAVA 21

   Open the one you use:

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

#### MCP commands

| Tool                       | What it does                                                                                                                      |
|----------------------------|-----------------------------------------------------------------------------------------------------------------------------------|
| `help`                     | The full guide, also available as the `help` prompt (Claude Code: `/mcp__talkback__help`)                                         |
| `list_devices`             | Lists adb devices and emulators with state and model                                                                              |
| `talkback_command`         | Performs one command from the table below and returns what TalkBack speaks and the focused element. Optional: `serial`, `wait_ms` |
| `talkback_focused_element` | Describes the element that has focus now. Optional: `serial`, `ancestor_depth` (how far up to search for ids, default 1)          |
| `talkback_screen`          | Lists every focusable element in focus order and marks missing labels, small targets and duplicates. Optional: `serial`           |
| `talkback_screenshot`      | Takes a screenshot of the device. Optional: `serial`                                                                              |
| `talkback_events`          | Reads buffered speech, hints, focus, commands and effects with their time. Optional: `serial`, `types`, `limit`, `clear`          |

`talkback_command` accepts these commands:

| Command                | What it does                                          |
| ---------------------- | ----------------------------------------------------- |
| `next`                 | Move focus to the next item                           |
| `previous`             | Move focus to the previous item                       |
| `activate`             | Double tap the focused item                           |
| `long_activate`        | Double tap and hold the focused item                  |
| `back`                 | System back                                           |
| `home`                 | Go to the home screen                                 |
| `overview`             | Open the recent apps overview                         |
| `notifications`        | Open the notification shade                           |
| `quick_settings`       | Open quick settings                                   |
| `scroll_up`            | Finger moves up: the list moves forward               |
| `scroll_down`          | Finger moves down: the list moves back toward the top |
| `scroll_left`          | Finger moves left                                     |
| `scroll_right`         | Finger moves right                                    |
| `page_forward`         | Scroll one page forward                               |
| `page_back`            | Scroll one page back                                  |
| `first_in_screen`      | Focus the first item on screen                        |
| `last_in_screen`       | Focus the last item on screen                         |
| `next_container`       | Jump to the next container                            |
| `previous_container`   | Jump to the previous container                        |
| `next_window`          | Move to the next window                               |
| `previous_window`      | Move to the previous window                           |
| `next_granularity`     | Next reading granularity                              |
| `previous_granularity` | Previous reading granularity                          |
| `read_from_top`        | Read the screen from the top                          |
| `read_from_current`    | Read from the focused item                            |

#### Skills for coding agents

| Skill                     | What it does                                                                                                                                                  |
| ------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `talkback-remote-control` | Teaches an agent the seven tools, the command names and how to handle speech timing and device checks                                                          |
| `talkback-screen-audit`   | Builds on the first one: walks a screen with `next`, collects what is spoken, reports accessibility problems and finds their source (Flutter, Compose, Views) |

Install them into your project with the [skills CLI](https://github.com/vercel-labs/skills), from your project's folder:

```bash
npx skills add chris-prenissl/TalkbackDeveloperUtil
```

### Run each feature

| Feature                               | Command                                                                                                              |
| ------------------------------------- | -------------------------------------------------------------------------------------------------------------------- |
| Desktop app                           | `./gradlew :desktopApp:run`                                                                                          |
| Desktop app with hot reload           | `./gradlew :desktopApp:hotRun --auto`                                                                                |
| Build only the developer TalkBack APK | `./gradlew :desktopApp:buildDeveloperTalkbackApk`                                                                    |
| MCP server from source                | `./gradlew :mcpServer:installDist`, then run `mcpServer/build/install/talkback-mcp/bin/talkback-mcp` (needs Java 21) |
| macOS app and DMG                     | `./gradlew :desktopApp:packageDmg` (output in `desktopApp/build/compose/binaries/main/`)                             |

### Structure

| Module                 | What it is                                                                                                               |
|------------------------|--------------------------------------------------------------------------------------------------------------------------|
| `:core`                | Domain and adb layer, no UI. Models, use cases, adb implementations, Koin modules.                                       |
| `:shared`              | Compose UI and presentation (MVVM, one `onEvent` entry point) and the design system in `ui.theme`.                       |
| `:desktopApp`          | Launcher and packaging. Bundles the developer TalkBack APK and the MCP server zip.                                       |
| `:mcpServer`           | MCP server over stdio. Tools: `help`, `list_devices`, `talkback_command`, `talkback_focused_element`, `talkback_screen`, `talkback_screenshot`, `talkback_events`. |
| `buildSrc`             | Gradle task that builds the TalkBack APK.                                                                                |
| `skills`               | Agent skills: how to use the MCP tools, and how to audit a screen with them.                                             |
| `third_party/talkback` | Git submodule: [TalkBack fork](https://github.com/chris-prenissl/talkback) with a remote control hook.                   |

How the pieces connect: the app talks to TalkBack through `adb` (commands as broadcasts, speech read from logcat). The TalkBack APK is built from the submodule and the MCP server is zipped, and both are bundled into the desktop app, which installs them on demand.

`CLAUDE.md` maps the code and holds the conventions. The [TalkBack fork workflow](.agents/skills/talkback-fork/SKILL.md) has its own guide.

### Release

Owner only for now: GitHub, Actions, **Release macOS**, Run workflow. Pick `patch`, `minor` or `major`; tick **dry run** to build without publishing. The DMG is Apple Silicon only. Signing setup: [release guide](.agents/skills/release-macos/SKILL.md).

## Contributing and security

- [CONTRIBUTING.md](CONTRIBUTING.md): how to build, test and propose changes. The `main` branch is protected: changes come in through pull requests that the maintainer reviews.
- [SECURITY.md](SECURITY.md): how to report a vulnerability.

## License

This project is licensed under the Apache License 2.0 - see the [LICENSE](LICENSE) file for details.

The bundled developer TalkBack is a modified build of Google's TalkBack, also Apache-2.0, see [NOTICE](NOTICE). Its source is in the [fork](https://github.com/chris-prenissl/talkback). Other bundled components, among them the LGPL libraries inside the developer TalkBack, are listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). The DMG, the MCP zip and every release carry `LICENSE`, `NOTICE` and `THIRD_PARTY_NOTICES.md`.

Anything on the device that can send the developer TalkBack's broadcast can drive TalkBack (see the debugging-only warning at the top). The MCP server hands the text that TalkBack speaks to the AI tool you connect, so that text can reach your AI provider.
