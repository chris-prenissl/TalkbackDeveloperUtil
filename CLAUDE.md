# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Overview

Kotlin Multiplatform + Compose Multiplatform project, currently targeting **Desktop (JVM) only**. Package root: `de.christophprenissl.talkbackdeveloperutil`. Still near-template state (`App.kt` is the stock "Click me!" sample).

## Commands

- Run desktop app: `./gradlew :desktopApp:run`
- Run with hot reload: `./gradlew :desktopApp:hotRun --auto`
- Hot reload is bundled in the Compose Multiplatform Gradle plugin (no separate plugin entry). `--auto` recompiles + reloads on source save; without it run `./gradlew :desktopApp:reload` after edits. First run auto-downloads JetBrains Runtime 25 via toolchains (build uses it, not the system JDK 17). `hotMcpServer` task exists for agent access to the running app.
- All shared tests: `./gradlew :shared:jvmTest`
- Single test: `./gradlew :shared:jvmTest --tests "de.christophprenissl.talkbackdeveloperutil.SharedCommonTest"` (append `.methodName` for one method)
- Package installers (Dmg/Msi/Deb): `./gradlew :desktopApp:packageDistributionForCurrentOS`

No lint/format tooling configured (only `kotlin.code.style=official`).

## Architecture

Two Gradle modules (`settings.gradle.kts`):

- `:shared` — KMP library (`jvm()` target only). Holds all UI and logic. Source sets: `commonMain`, `commonTest`, `jvmMain`, `jvmTest`. Compose resources live in `shared/src/commonMain/composeResources`; generated accessors are `talkbackdeveloperutil.shared.generated.resources.Res`.
- `:desktopApp` — plain Kotlin/JVM module, thin launcher. `main.kt` opens a Compose `Window` and calls `App()` from `:shared`. Owns native packaging config (`compose.desktop.application`, main class `de.christophprenissl.talkbackdeveloperutil.MainKt`).

Platform abstraction uses `expect`/`actual`: `Platform` interface + `expect fun getPlatform()` in `commonMain`, JVM `actual` in `jvmMain/Platform.jvm.kt`. Adding a new target means adding an `actual` per target in its source set.

Put new UI/logic in `:shared/commonMain`; keep `:desktopApp` limited to window/packaging concerns.

## Code style

- No comments in code (no KDoc, no inline, no explanatory block comments). Express intent through good names for modules, types, functions and variables; extract a well-named function instead of explaining a block. Applies to Kotlin here and to code added in the TalkBack fork.

## Tooling

- Serena MCP (LSP-backed symbol search/edit, Kotlin language server) is configured in `.mcp.json`, project config in `.serena/project.yml`. Prefer its symbol tools over grep for navigating Kotlin code. Requires `uv` (`brew install uv`).
- Project skills in `.claude/skills/` cover Compose Multiplatform, focus/keyboard navigation, state/effects, performance, coroutines/Flow, and `gradle-run`.

## TalkBack submodule

`third_party/talkback` is a shallow submodule of the fork `chris-prenissl/talkback` (upstream: `google/talkback`), tracking the fork's `main` branch (the fork's default). `main` holds our changes only; `master` is the untouched mirror of upstream and is never developed on. Fresh clone: `git clone --recurse-submodules <url>` or `git submodule update --init --depth 1`. Serena ignores `third_party/**`. Upstream has no adb control hook; ours lives on the fork's `main` (see the protocol below). Bump the submodule pointer here after changing the fork.

Development happens in a separate full clone at `~/Projects/android/talkback` (remotes: `origin` = the fork, `upstream` = google/talkback), not inside the submodule. Workflow: branch from `main`, merge back into `main`, push `main`, delete the feature branch. Then in this repo `git -C third_party/talkback fetch --depth 1 origin main && git -C third_party/talkback checkout <sha>` and commit the pointer. To pull in upstream changes: in the clone, `git fetch upstream && git checkout master && git merge --ff-only upstream/master && git push origin master`, then merge `master` into `main`. A submodule worktree must live inside the parent repo, so it cannot be moved out or symlinked.

Remote control protocol (fork branch `main`, debuggable APKs only, package `com.android.talkback`, service `com.android.talkback/com.google.android.marvin.talkback.TalkBackService`): send `adb shell am broadcast -a com.android.talkback.remote.COMMAND --es command <name>`; the broadcast reply is `data="ok"` (result -1) or the list of valid names (result 1). Read output with `adb logcat -s TalkbackRemote:I`: JSON lines `{"event":"speech","text":...}`, `{"event":"command","name":...}`, `{"event":"rejected","name":...}`. Command names live in `RemoteCommands.java` and map to TalkBack shortcut actions. Only one TalkBack may be enabled at a time, so disable the stock `com.google.android.marvin.talkback` service first.

Building TalkBack: its Gradle build needs AGP 8.11 and therefore Gradle 8.14 (not the system Gradle 9.x); the clone has its own wrapper. `ANDROID_HOME=~/Library/Android/sdk JAVA_HOME=<JDK 17> ./gradlew assemblePhoneDebug` in the clone. Its `applicationId` is `com.android.talkback`, so it installs next to the stock `com.google.android.marvin.talkback` without a signature clash.

Native code is built with NDK 28.2.13676358 (declared once in the fork's `shared.gradle`, must be installed) so arm64 libraries are 16 KB page aligned, which 16 KB emulator images and Play require. Check with `llvm-readelf -lW <lib>`: every `LOAD` segment should show `0x4000`. The 32-bit `armeabi-v7a` libraries stay 4 KB aligned.

Emulator notes: after installing a fresh build TalkBack opens a one-time tutorial and permission prompts that cover the screen. Dismiss the tutorial with the `back` command and run `adb shell pm grant com.android.talkback android.permission.POST_NOTIFICATIONS` and `android.permission.READ_PHONE_STATE`. Scroll commands are named by finger direction: `scroll_up` moves the list forward, `scroll_down` back toward the top; `page_forward`/`page_back` are unambiguous.

## Build config notes

- Dependencies and versions are in the version catalog `gradle/libs.versions.toml`; modules use `libs.*` aliases. Root `build.gradle.kts` only declares plugins with `apply false`.
- Gradle configuration cache and build cache are enabled (`gradle.properties`). JVM toolchain resolved via foojay plugin; `gradle/gradle-daemon-jvm.properties` pins the daemon JVM.
- `local.properties` is machine-specific; don't commit changes to it.
