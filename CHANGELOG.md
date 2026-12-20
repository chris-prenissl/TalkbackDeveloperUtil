# Changelog

All notable changes are listed here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Release notes on GitHub are generated from the merged pull requests.

## [Unreleased]

### Added

- Debugging-only warning in the README and in the developer TalkBack panel: the APK is signed with a public debug key and its signature must not be trusted.
- App icon for the desktop app and its installers, built from the Material `accessibility_new` icon (Apache 2.0).
- The developer TalkBack shows as "Developer TalkBack (unofficial)" with its own icon, so it is not mistaken for Google's TalkBack.
- `LICENSE`, `NOTICE` and `THIRD_PARTY_NOTICES.md` (including the LGPL libraries inside the developer TalkBack) ship in the DMG, in the MCP zip and as release assets.
- Desktop remote control for TalkBack on adb devices and emulators (Compose Multiplatform, macOS releases).
- Developer TalkBack build from the fork, bundled and installable, with enable, disable and uninstall.
- Speech log with hide and export.
- The bundled developer TalkBack is always signed with a debug keystore kept in the repository, so local and CI builds update each other.
- Update asks before replacing a developer TalkBack signed with another key, instead of failing.
- Release assets include the developer TalkBack APK, and the README describes a command line setup with per-agent MCP configs.
- Agent skills `talkback-remote-control` and `talkback-screen-audit` in `skills/`, installable with `npx skills add chris-prenissl/TalkbackDeveloperUtil` and fingerprinted in `skills-lock.json`.
- Release workflow signs and notarizes the macOS DMG with a Developer ID certificate, and only the repository owner can run it. It has a dry run option, keeps the release files as an artifact, and counts the next version from the highest tag.
- The released DMG is named `...-macos-arm64.dmg` and runs on Apple Silicon only.
- Test coverage report (JaCoCo, `./gradlew coverageReport`) and a `coverage` job in CI that shows the current coverage on every run.
- MCP `help` tool and prompt, plus server instructions, so an agent finds out how to use the server by itself.
- Mute button: silences TalkBack, shows its output on the device screen and keeps the speech log visible while muted.
- MCP server (`help`, `list_devices`, `talkback_command`, `talkback_events`) with copyable configs for Claude Code, Claude Desktop, Cursor, VS Code, Windsurf, Gemini CLI and Codex.
- `adb` lookup that works when the app is started from Finder (`ADB_PATH`, `PATH`, `ANDROID_HOME`, default SDK folders, Homebrew).
- Apache-2.0 license, notice for the bundled TalkBack, security policy, contributing guide and CI.

### Changed

- The app is named Talkback Developer Util. The bundle id stays `de.christophprenissl.talkbackdeveloperutil`.
