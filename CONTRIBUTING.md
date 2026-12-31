# Contributing

Thanks for helping. Small, focused pull requests are easiest to review.

## Set up

See the **Build** section of the [README](README.md). In short: clone with submodules, install the Android SDK (platform 36, NDK 28.2.13676358) and run `./gradlew :desktopApp:run`.

## Where code goes

- UI and presentation: `:shared/commonMain`.
- Business logic and adb: `:core`. It has no UI. Dependencies point inward (`data` to `domain`).
- `:desktopApp`: window and packaging only.
- `:mcpServer`: the MCP server over stdio.

`CLAUDE.md` maps each topic to the file to start with.

## Code style

- No comments in code, not even KDoc. Express intent with names and small functions.
- No hardcoded `dp` values or UI texts. Use `Dimens` and `Strings` in `ui.theme`.
- Remove unused code, imports, strings and dimens.
- One use case per action in `:core`, tested with fake repositories.

## Pull requests

Fork the repository, work on a branch and open a pull request against `main`. `main` is protected: nobody pushes to it directly, CI must pass and the maintainer reviews and merges every pull request.

## Before you open a pull request

```sh
./gradlew :core:jvmTest :shared:jvmTest
```

Fix every compiler and IDE warning. Check that new files are not git-ignored (`git check-ignore -v <file>`). A folder named `build` is ignored by `**/build/`.

## The TalkBack fork

`third_party/talkback` is a submodule of [chris-prenissl/talkback](https://github.com/chris-prenissl/talkback). Changes to TalkBack itself go to the fork's `main` branch, not into this repository. Open the pull request there, then bump the submodule pointer here. Details: [TalkBack fork guide](.agents/skills/talkback-fork/SKILL.md).

## Reporting problems

Use the issue templates. For security problems see [SECURITY.md](SECURITY.md).

## License

By contributing you agree that your contribution is licensed under the Apache License 2.0, like the rest of the project.
