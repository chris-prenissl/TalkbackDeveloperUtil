---
name: talkback-fork
description: Change, build or bump the TalkBack fork behind this project. Use when working in third_party/talkback or the TalkBack clone, on the adb remote control protocol, the bundled developer APK and its signing, or when preparing an emulator for the developer TalkBack.
metadata:
  internal: true
---

# TalkBack fork

`third_party/talkback` is a submodule of `chris-prenissl/talkback` (upstream `google/talkback`).

- `main` is the default branch and holds our changes. The submodule tracks it.
- `master` mirrors upstream. Never develop on it.

## Change TalkBack

Work in the full clone at `~/Projects/android/talkback` (`origin` = fork, `upstream` = google), never inside the submodule.

1. Branch from `main`, merge back into `main`, push, delete the branch.
2. In this repository: `git -C third_party/talkback fetch --depth 1 origin main && git -C third_party/talkback checkout <sha>`. The user commits the pointer.

Pull in upstream: `git fetch upstream && git checkout master && git merge --ff-only upstream/master && git push origin master`, then merge `master` into `main`.

Fresh clone of this repository: `git submodule update --init --depth 1`.

## Remote control protocol

Debuggable APKs only. Package `com.android.talkback`, service `com.android.talkback/com.google.android.marvin.talkback.TalkBackService`. The code is in `talkback/src/main/java/com/google/android/accessibility/talkback/remote/`; the Kotlin side is `core/data/talkback/`.

Send: `adb shell am broadcast -a com.android.talkback.remote.COMMAND --es command <name>`. The app uses `cmd activity broadcast`, which is much faster. Reply: result -1 with `data="performed=true"` or `"performed=false"`, or result 1 with the valid names.

Read: `adb logcat -s TalkbackRemote:I`, JSON lines with `event` = `started`, `command`, `rejected`, `speech`, `focus`, `clicked`, `scrolled` or `window`. Queries are not logged.

| File                       | Holds                                                                             |
|----------------------------|-----------------------------------------------------------------------------------|
| `RemoteCommands.java`      | Command names, mapped to TalkBack shortcut actions                                |
| `RemoteSpeechControl.java` | `mute_speech`, `unmute_speech`, `speech_state`                                    |
| `FocusedNodeReporter.java` | Logs `focus` just before the speech of that element                               |
| `FocusedNodeJson.java`     | Fields of a focused element, empty ones left out                                  |
| `RemoteFocusQuery.java`    | `focused_node`: replies with the same fields for the current focus, or empty data |
| `RemoteScreenQuery.java`   | `screen_nodes`: density, window bounds and every focusable element in focus order |
| `NodeActionNames.java`     | Names of the actions an element offers                                            |
| `CommandEffectReporter.java` | Logs `clicked`, `scrolled` and `window`                                           |

Not obvious from the code:

- `ancestorIds` exists because Flutter puts `Semantics(identifier:)` on a separate parent node when the child has its own semantics node, as every button does. The event searches only the direct parent; `focused_node --ei ancestor_depth <n>` searches further (default 1).
- `text` of a password field is masked with one `*` per character, `isPassword` marks the field.
- `checked`: 0 unchecked, 1 checked, 2 partially checked, only for checkable elements (`CheckedState` in `:core`).
- `started` is logged before a command runs, so the client can drop speech that belongs to an earlier one.
- `performed` is the return value of `GestureController.performAction`. The simulated tap that TalkBack falls back to counts as performed even when the app ignores it, so the client also reports effects.
- Usage hints are spoken 400 ms after the element. `Pipeline` marks them with `FeedbackItem.FLAG_USAGE_HINT`, the event carries `hint: true`.
- `read_from_top` and `read_from_current` switch off TalkBack's first-use dialog, which would cover the screen.
- `screen_nodes` answers in the broadcast reply, because a logcat line is limited to about 4 KB.
- Muting sets the TTS volume to 0 and shows the speech overlay. TalkBack's own `TOGGLE_VOICE_FEEDBACK` is not used: it returns early in `SpeechControllerImpl.speak`, so nothing reaches the log.
- An older developer TalkBack rejects newer commands with result 1. The app then asks for an update.
- Scroll commands are named by finger direction: `scroll_up` moves the list forward.

## Build

- In the clone: `ANDROID_HOME=~/Library/Android/sdk JAVA_HOME=<JDK 17> ./gradlew assemblePhoneDebug`. Use its own wrapper (AGP 8.11 needs Gradle 8.14, not 9.x).
- In this repository: `./gradlew :desktopApp:buildDeveloperTalkbackApk` builds the submodule. Task class: `BuildDeveloperTalkbackApk` in `buildSrc`, registered in `desktopApp/build.gradle.kts`. `processResources` bundles the APK.
- `buildSrc` uses the package `buildlogic` because a folder named `build` is git-ignored.
- NDK 28.2.13676358 must be installed (declared in the fork's `shared.gradle`). It keeps arm64 libraries 16 KB page aligned, which 16 KB emulator images and Play require. Check with `llvm-readelf -lW <lib>`: every `LOAD` segment shows `0x4000`. The `armeabi-v7a` libraries stay 4 KB aligned.

## APK signing

- Local and CI builds are signed with `signing/developer-talkback-debug.keystore`, so `adb install -r` never hits a signature mismatch. `signing/developer-talkback-signing.init.gradle.kts` injects it, the fork needs no change.
- That key is public on purpose. Never reuse it for a release or store build.
- A build made by hand in the clone uses `~/.android/debug.keystore`. To match, add `--init-script <repo>/signing/developer-talkback-signing.init.gradle.kts -PdeveloperTalkbackKeystore=<repo>/signing/developer-talkback-debug.keystore`.
- A device with a build signed by another key fails with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`. The app then offers to uninstall it and install again.

## Emulator

- Only one TalkBack may be enabled. Disable the stock `com.google.android.marvin.talkback` service first.
- A fresh install opens a tutorial and permission prompts that cover the screen. Dismiss the tutorial with `back`, then run `adb shell pm grant com.android.talkback android.permission.POST_NOTIFICATIONS` and the same for `android.permission.READ_PHONE_STATE`.
