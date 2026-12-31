# CLAUDE.md

Desktop remote control for TalkBack on adb devices, plus an MCP server. Kotlin Multiplatform + Compose Multiplatform, **Desktop (JVM) only**. Package root `de.christophprenissl.talkbackdeveloperutil`.

This file is a map. Open the linked file or skill when the task touches it.

## Map

Paths are relative to the package root in the module's source set.

| Topic                                                                       | Start here                                                                          |
|-----------------------------------------------------------------------------|-------------------------------------------------------------------------------------|
| `:core`, no UI, `data` depends on `domain`, never the reverse               | `core/di/CoreModule.kt` lists every repository and use case                         |
| Commands, replies and events on the wire                                    | `core/data/talkback/TalkbackRemote.kt`, `RemoteEventParser.kt`, `FocusedNodeDto.kt` |
| Live connection per device (one open `adb shell`, one `logcat`, no polling) | `core/data/talkback/AdbTalkbackRepository.kt`, `TalkbackConnection.kt`              |
| Install, enable and signature mismatch                                      | `core/data/talkback/TalkbackSetup.kt`                                               |
| Finding `adb` (apps started from Finder have a minimal `PATH`)              | `core/data/adb/AdbLocator.kt` (jvmMain)                                             |
| `:shared`, MVVM: `onEvent(event)` in, `state` and `messages` out            | `presentation/remotecontrol/RemoteControlViewModel.kt`                              |
| Screens (stateless Compose)                                                 | `ui/remotecontrol/RemoteControlScreen.kt`                                           |
| Design system and every UI text                                             | `ui/theme/` (`Dimens`, `Strings`, `Theme`)                                          |
| MCP configs per AI tool                                                     | `presentation/remotecontrol/McpClientConfigs.kt`                                    |
| `:desktopApp`, window, packaging, bundled files                             | `desktopApp/build.gradle.kts`, `main.kt`                                            |
| `:mcpServer`, stdio server                                                  | `mcp/TalkbackServer.kt` (tools), `TalkbackTools.kt`, `HelpGuide.kt`                 |
| TalkBack APK, native MCP, coverage                                          | `buildSrc/`                                                                         |
| Dependencies and versions                                                   | `gradle/libs.versions.toml`                                                         |
| User setup, MCP tools and commands                                          | `README.md`                                                                         |

## Skills

| Read before                                                                                                    | Skill                                                                              |
|----------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------|
| Changing TalkBack, the submodule, the wire protocol, or the bundled APK and its signing; preparing an emulator | `.agents/skills/talkback-fork/SKILL.md`                                            |
| Touching the release workflow, signing or notarization                                                         | `.agents/skills/release-macos/SKILL.md`                                            |
| Adding or editing a skill                                                                                      | `.agents/skills/maintain-agent-skills/SKILL.md`                                    |
| Driving TalkBack on a device, auditing a screen                                                                | `skills/talkback-remote-control/SKILL.md`, `skills/talkback-screen-audit/SKILL.md` |

## Commands

- Run: `./gradlew :desktopApp:run`, with hot reload `:desktopApp:hotRun --auto`
- Test: `./gradlew :core:jvmTest :shared:jvmTest`, one test with `:shared:jvmTest --tests "<class>.<method>"`
- Coverage: `./gradlew coverageReport`
- MCP server: `./gradlew :mcpServer:installDist`, registered in `.mcp.json`
- Installers: `./gradlew :desktopApp:packageDistributionForCurrentOS`

Everything that runs or packages `:desktopApp` first builds TalkBack from the submodule (about a minute, then cached) and compiles the native MCP server (about a minute; the first time Gradle downloads GraalVM). `:mcpServer:installDist` compiles the server too, `:core` tests need neither.

## Rules

- No comments in code, no KDoc, also not in the TalkBack fork. Use good names and small functions.
- A `companion object` is the first member of its class (after enum entries).
- UI goes in `:shared/commonMain`, business logic in `:core`, one use case per action, tested with fake repositories.
- UI files use `Dimens` and `Strings`, never literal `dp` values or texts. Text built by the view model stays in `presentation`.
- View model commands take no lock, so clicks never wait for polling or speech.
- In `:mcpServer`, stdout belongs to the protocol. Never print to it.
- The MCP server is a GraalVM native executable for Apple Silicon only. After changing its dependencies, run the built executable: reflection fails there at runtime, not at build time.
- Every module applies the `jacoco` plugin, or the build fails.
- Update `THIRD_PARTY_NOTICES.md` when a dependency or TalkBack library changes.
- Never commit certificates, passwords, Apple credentials or changes to `local.properties`.
- Prefer the Serena symbol tools over grep for Kotlin (needs `uv`).

## Definition of done

Last step of every task that changed code:

1. Read the IDE diagnostics (`mcp__ide__getDiagnostics`) of each touched file. If that times out: `./gradlew clean compileKotlinJvm compileTestKotlinJvm :desktopApp:compileKotlin :mcpServer:compileKotlin :buildSrc:compileKotlin --rerun-tasks --warning-mode all`.
2. Fix every warning and error. Report any left on purpose, with the reason.
3. Remove unused code, imports, strings, dimens and dependencies. Prefer imports over fully qualified names.
4. Run `./gradlew :core:jvmTest :shared:jvmTest`.
5. Check that new files are not git-ignored (`git check-ignore -v <file>`); `**/build/` also hits packages named `build`.
6. Do not commit. The user commits.
