---
name: talkback-screen-audit
description: Audit an Android screen for screen reader accessibility by walking it with TalkBack and reporting what a screen reader user would hit. Use when asked to check, review or test the accessibility of a screen or flow on a device or emulator, such as focus order, missing or unclear labels, roles, states and scrolling.
---

# Audit an Android screen with TalkBack

This skill builds on `talkback-remote-control`. Read that skill first for the `talkback` MCP tools, the command names, the device checks and the tips about speech timing. This skill only adds the audit procedure and the report.

## Walk the screen

1. Do the checks from `talkback-remote-control` ("Before you start"): a ready device and a working developer TalkBack. If a command fails because nobody receives it, stop and tell the user.
2. Call `talkback_screen` and `talkback_screenshot` for an overview: elements in the picture that are missing in the list, and lines marked with `!`. The marks are hints, judge each one. The list holds only what is loaded, scroll and call it again.
3. Send `first_in_screen` to start at the top.
4. Send `next` repeatedly. After each call read the returned speech. Stop when the first element is spoken again or `last_in_screen` is reached.
5. Collect the sequence of spoken texts with the `focused:` line of each. The texts are what a screen reader user hears, in order.
6. Use `activate` to follow a control, read the new screen the same way, then `back`.

## What to look for

- An element with no speech, or speech that only repeats its type, such as "button" without a name.
- A name that does not describe the action, or that is repeated for different elements.
- A clickable element (`clickable="true"`) without `text`, `contentDescription` or `hint`, unless its speech names it from its children.
- A visual heading with `heading="false"`. In Flutter, `Semantics(headingLevel: ...)` makes a heading on Android, `header: true` alone does not.
- A missing role or state, such as a toggle that does not say whether it is on.
- An illogical order compared with the visual layout.
- Focus that gets stuck, skips content or leaves the screen unexpectedly.
- Content that is only reachable after scrolling and never announced.

- A control that answers `activate` with "no effect observed".
- A changed screen or message that is never spoken, such as a new result without `liveRegion`.

## Test other settings

The server has no tools for these, use `adb -s <serial> shell`. Note the old value first and restore it afterwards.

| Check                  | Command                                                                                                 |
|------------------------|---------------------------------------------------------------------------------------------------------|
| Large text             | `settings get system font_scale`, then `settings put system font_scale 2.0`                             |
| Landscape              | `settings put system accelerometer_rotation 0`, then `settings put system user_rotation 1` (0 portrait) |
| Type into a text field | `input text 'hello'`                                                                                    |
| Keyboard focus         | `input keyevent KEYCODE_TAB`, `input keyevent KEYCODE_ENTER`                                            |

## Find the source

Do this when the app's source is in the workspace. Use the `focused:` line of the finding and stop at the first step that gives one clear match.

1. Check that `package` belongs to the app in the workspace. System dialogs and other apps have no source here.
2. Search for `id`, then for the id in `ancestorIds`. If neither leads to the source, call `talkback_focused_element` with a higher `ancestor_depth`, such as 10, while the element still has focus and search for each of its `ancestorIds`, nearest first. An ancestor id marks a region: the element is inside that widget, not necessarily the widget itself.
3. Search for the label from `contentDescription`, `text` or `hint`. If it is not in the code, search the localization files, then search for the key you find there.
4. Without id and label, locate the screen by the labels of the elements before and after it in the walk, and read its layout code in that order.
5. Read the code before you report it. If several places match, list them as candidates instead of picking one.

## Report

Report findings with the source location (`file:line`) when you found it, the exact spoken text, the command sequence that produced it and what you expected instead. Group them by screen, and say which screens and flows you walked so the user knows what was not covered.

## References

Use these to judge whether what you heard is a problem and how to fix it. Cite the matching page in your report.

- [Principles for improving app accessibility](https://developer.android.com/guide/topics/ui/accessibility/principles): labels, touch targets, grouping and custom actions.
- [Test your app's accessibility](https://developer.android.com/guide/topics/ui/accessibility/testing): what to test manually with TalkBack.
- [Accessibility in Flutter](https://docs.flutter.dev/ui/accessibility): Accessibility in Flutter apps (semantics).
- [Accessibility in Jetpack Compose](https://developer.android.com/develop/ui/compose/accessibility): semantics, content descriptions and merging in Compose apps.
- [Build accessible apps](https://developer.android.com/guide/topics/ui/accessibility): the overview of Android accessibility.
- [Get started on Android with TalkBack](https://support.google.com/accessibility/android/answer/6283677): how a screen reader user experiences an app.
