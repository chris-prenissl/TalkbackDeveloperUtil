# Security policy

## Reporting a vulnerability

Please do not open a public issue for a security problem. Use GitHub's private reporting: **Security**, then **Report a vulnerability** on this repository. Include what you found, how to reproduce it and the version.

You get an answer within a week. Fixes ship in the next release and are named in the changelog.

## Scope and design

The app and the MCP server run on your machine and control devices you connected with `adb`. They open no network port.

- `adb` is always started with an argument list, never through a shell.
- A device serial is accepted only if it matches a connected, ready device.
- TalkBack commands are built only from the fixed command names in `TalkbackCommand`.
- The MCP server exposes `help`, `list_devices`, `talkback_command` and `talkback_events`. It cannot install, uninstall or run arbitrary commands.
- Installing the developer TalkBack uses the bundled APK or the file you chose in the settings.

The developer TalkBack is a debuggable build with a remote control hook. Anything on the device that can send the broadcast `com.android.talkback.remote.COMMAND` can drive TalkBack. Use it on test devices and emulators, not on a personal phone.

The developer TalkBack APK is a debug build signed with the debug keystore in `signing/`. The released macOS app is not code signed. Check the file against `SHA256SUMS.txt` from the release before opening it.

## Supported versions

Only the latest release is supported.
