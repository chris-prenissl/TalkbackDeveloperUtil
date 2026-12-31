---
name: release-macos
description: Signing, notarization and publishing of this project's macOS release. Use when changing or debugging .github/workflows/release.yml, the signing or notarization config in desktopApp/build.gradle.kts, or the release secrets.
metadata:
  internal: true
---

# macOS release

The steps are in `.github/workflows/release.yml`, the signing config in `desktopApp/build.gradle.kts`. This file holds the setup and the reasons.

## Access

Only the repository owner can run the workflow. The GitHub environment `release` holds the secrets and is limited to `main`. Never commit the certificate, its password or the Apple credentials.

| Secret                                                     | Content                                                                                   |
|------------------------------------------------------------|-------------------------------------------------------------------------------------------|
| `MACOS_CERTIFICATE_BASE64`                                 | Developer ID Application certificate with private key, exported as `.p12`, base64 encoded |
| `MACOS_CERTIFICATE_PASSWORD`                               | Password chosen at export                                                                 |
| `MACOS_SIGNING_IDENTITY`                                   | `Name (TEAMID)`, without the `Developer ID Application:` prefix                           |
| `APPLE_ID`, `APPLE_APP_SPECIFIC_PASSWORD`, `APPLE_TEAM_ID` | Notarization account                                                                      |

## Keep these properties

- Build, test and the APK run before any secret is available, then signing runs with `-x :desktopApp:buildDeveloperTalkbackApk`. Third-party build code never sees a secret.
- `setup-gradle` runs with `cache-disabled: true`, so a release is always built from the checked-out sources.
- The certificate lives in a temporary keychain that only `codesign` and `security` can use. It is deleted at the end, also on failure.
- Signing happens only with `-PmacSigningIdentity`. Notarization credentials come from the environment, never from Gradle properties.
- `:desktopApp:notarizeDmg` does not support the configuration cache, hence `--no-configuration-cache`.
- The native MCP server is compiled before any secret is available. The signing step only signs it (`:mcpServer:signNativeExecutable`) and puts it into the app again, because notarization rejects unsigned executables inside the app.
- The next version comes from the highest `v*` tag.
- `LICENSE`, `NOTICE` and `THIRD_PARTY_NOTICES.md` ship with every binary: Apache 2.0 needs the license, and the APK contains LGPL libraries.
