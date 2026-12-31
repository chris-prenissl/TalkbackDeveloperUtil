# Third-party notices

Talkback Developer Util is licensed under the Apache License 2.0 (see `LICENSE`). It bundles or builds on the components below. Each stays under its own license. This project is not affiliated with, endorsed by or sponsored by Google. TalkBack and Android are trademarks of Google LLC.

## Developer TalkBack (the APK)

The developer TalkBack APK is a modified build of Google's TalkBack.

- Source of the original: https://github.com/google/talkback
- Source of the modified build: https://github.com/chris-prenissl/talkback (the `main` branch holds the changes)
- License: Apache License 2.0, copyright Google LLC. See `LICENSE` and `NOTICE`.
- Changes: a debug-only remote control hook, speech mute commands, the application id `com.android.talkback`, and a new name and icon (Developer TalkBack (unofficial)).

### Components inside the APK under other licenses

| Component                                                                                                                            | License                                                                                         | Source                                                                                                             |
|--------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------|
| liblouis 3.35.0 (braille translation, native library `liblouis.so`)                                                                  | GNU Lesser General Public License 2.1 or later                                                  | https://github.com/liblouis/liblouis, and in the fork under `braille/translate/src/phone/jni/third_party/liblouis` |
| BRLTTY (braille key tables and driver data)                                                                                          | GNU Lesser General Public License 2.1 or later                                                  | https://brltty.app                                                                                                 |
| AndroidX, Material Components, Flexbox, Guava-style utilities, AutoValue, Gson, ZXing, Volley, Commons Text, Protocol Buffers (lite) | Apache License 2.0 (Protocol Buffers: BSD 3-Clause)                                             | the projects named in the fork's `shared.gradle` and module `build.gradle` files                                   |
| Google Play services (ML Kit text recognition), Play Core, Wearable support library                                                  | Google's own terms for these libraries (Android Software Development Kit License, ML Kit terms) | https://developers.google.com/ml-kit and https://developer.android.com                                             |

Replacing a library under the LGPL: the APK is built from the public fork. Change the library source in your clone of the fork, then run `./gradlew :desktopApp:buildDeveloperTalkbackApk` in this repository, or `./gradlew assemblePhoneDebug` in the fork, and install the result with `adb install -r`. A copy of the LGPL 2.1 is at https://www.gnu.org/licenses/old-licenses/lgpl-2.1.txt.

## Desktop app runtime

| Component                                                             | License                                                   | Source                                                                                 |
|-----------------------------------------------------------------------|-----------------------------------------------------------|----------------------------------------------------------------------------------------|
| JetBrains Runtime (Java runtime inside the DMG)                       | GNU General Public License 2 with the Classpath Exception | https://github.com/JetBrains/JetBrainsRuntime                                          |
| Kotlin and kotlinx.coroutines, kotlinx.serialization                  | Apache License 2.0                                        | https://github.com/JetBrains/kotlin, https://github.com/Kotlin                         |
| Compose Multiplatform, Skiko                                          | Apache License 2.0                                        | https://github.com/JetBrains/compose-multiplatform, https://github.com/JetBrains/skiko |
| Skia (inside Skiko)                                                   | BSD 3-Clause                                              | https://skia.org                                                                       |
| AndroidX Lifecycle and Material icons                                 | Apache License 2.0                                        | https://developer.android.com/jetpack/androidx                                         |
| Koin                                                                  | Apache License 2.0                                        | https://github.com/InsertKoinIO/koin                                                   |
| Material Design icon `accessibility_new` (the figure in the app icon) | Apache License 2.0, copyright Google LLC                  | https://github.com/google/material-design-icons                                        |

## MCP server

| Component                                               | License            | Source                                             |
|---------------------------------------------------------|--------------------|----------------------------------------------------|
| Model Context Protocol Kotlin SDK                       | MIT License        | https://github.com/modelcontextprotocol/kotlin-sdk |
| Ktor                                                    | Apache License 2.0 | https://github.com/ktorio/ktor                     |
| Koin, Kotlin, kotlinx.coroutines, kotlinx.serialization | Apache License 2.0 | see above                                          |
| SLF4J Simple                                            | MIT License        | https://www.slf4j.org                              |

The native executable also contains parts of GraalVM Community Edition and OpenJDK, under the GNU General Public License 2 with the Classpath Exception: https://github.com/oracle/graal and https://github.com/openjdk/jdk.

## Apache License 2.0

The full text is in the file `LICENSE`. In short, you may use, modify and redistribute the covered code, provided you keep the license and notices, and state your changes. The license gives no right to use the names, logos or trademarks of the authors.
