---
name: talkback-screen-audit
description: Audit an Android screen for screen reader accessibility by walking it with TalkBack and reporting what a screen reader user would hit. Use when asked to check, review or test the accessibility of a screen or flow on a device or emulator, such as focus order, missing or unclear labels, roles, states and scrolling.
---

# Audit an Android screen with TalkBack

This skill builds on `talkback-remote-control`. Read that skill first for the `talkback` MCP tools, the command names, the device checks and the tips about speech timing. This skill only adds the audit procedure and the report.

## Walk the screen

1. Do the checks from `talkback-remote-control` ("Before you start"): a ready device and a working developer TalkBack. If a command fails because nobody receives it, stop and tell the user.
2. Send `first_in_screen` to start at the top.
3. Send `next` repeatedly. After each call read the returned speech. Stop when the first element is spoken again or `last_in_screen` is reached.
4. Collect the sequence of spoken texts. This is what a screen reader user hears, in order.
5. Use `activate` to follow a control, read the new screen the same way, then `back`.

## What to look for

- An element with no speech, or speech that only repeats its type, such as "button" without a name.
- A name that does not describe the action, or that is repeated for different elements.
- A missing role or state, such as a toggle that does not say whether it is on.
- An illogical order compared with the visual layout.
- Focus that gets stuck, skips content or leaves the screen unexpectedly.
- Content that is only reachable after scrolling and never announced.

## Report

Report findings with the exact spoken text, the command sequence that produced it and what you expected instead. Group them by screen, and say which screens and flows you walked so the user knows what was not covered.

## References

Use these to judge whether what you heard is a problem and how to fix it. Cite the matching page in your report.

- [Principles for improving app accessibility](https://developer.android.com/guide/topics/ui/accessibility/principles): labels, touch targets, grouping and custom actions.
- [Test your app's accessibility](https://developer.android.com/guide/topics/ui/accessibility/testing): what to test manually with TalkBack.
- [Accessibility in Jetpack Compose](https://developer.android.com/develop/ui/compose/accessibility): semantics, content descriptions and merging in Compose apps.
- [Build accessible apps](https://developer.android.com/guide/topics/ui/accessibility): the overview of Android accessibility.
- [Get started on Android with TalkBack](https://support.google.com/accessibility/android/answer/6283677): how a screen reader user experiences an app.
