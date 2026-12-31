---
name: talkback-remote-control
description: Drive the TalkBack screen reader on an Android device or emulator through the talkback MCP server and read what it speaks. Use when you need to press TalkBack gestures on a device, such as next, activate, scroll or back, or read what a screen reader user hears. For a full accessibility audit of a screen, use talkback-screen-audit.
---

# Drive TalkBack from an agent

The `talkback` MCP server sends TalkBack actions to a device over `adb` and returns what TalkBack speaks. It has seven tools:

- `help`: the server's own guide with the tools, the command names and a typical walk through a screen. Call it when unsure.
- `list_devices`: adb devices and emulators with state and model.
- `talkback_command`: performs one action and returns whether TalkBack performed it, the observed effects, the speech that follows and the element that received focus.
- `talkback_focused_element`: describes the element that has focus now. `ancestor_depth` sets how many levels of parents are searched for ids, 1 by default and 50 at most.
- `talkback_screen`: lists every element TalkBack can focus in the active window, in focus order and without moving focus. Possible issues are marked with `!`.
- `talkback_screenshot`: a picture of the device.
- `talkback_events`: reads the buffered speech, hints, focused elements, commands and effects with their time, oldest first. `types` and `limit` narrow it down, `clear: true` hides everything read so far from later calls.

Every tool except `help` and `list_devices` takes an optional `serial`. It can be left out when exactly one device is connected.

## Before you start

1. Call `list_devices`. Continue only with a device whose state is `device`. A device that shows `unauthorized` needs its USB debugging prompt accepted.
2. If a command fails with a message that nobody receives the broadcast, the developer TalkBack is not installed or not enabled on that device. Ask the user to install and enable it, see the README section "Use only the MCP server and the developer TalkBack". Do not try to install it yourself unless asked.
3. After a fresh install TalkBack shows a one-time tutorial that covers the screen. Send `back` to dismiss it.
4. Only one TalkBack can run at a time. The developer build replaces the stock one while it is enabled.

## Commands

Pass these names as `command` to `talkback_command`.

| Purpose                    | Commands                                                                               |
|----------------------------|----------------------------------------------------------------------------------------|
| Move focus                 | `next`, `previous`, `first_in_screen`, `last_in_screen`                                |
| Jump by structure          | `next_container`, `previous_container`, `next_window`, `previous_window`               |
| Reading granularity        | `next_granularity`, `previous_granularity`                                             |
| Act on the focused element | `activate`, `long_activate`                                                            |
| System                     | `back`, `home`, `overview`, `notifications`, `quick_settings`                          |
| Scroll                     | `scroll_up`, `scroll_down`, `scroll_left`, `scroll_right`, `page_forward`, `page_back` |
| Read aloud                 | `read_from_top`, `read_from_current`                                                   |

Scroll commands are named by finger direction: `scroll_up` moves a list forward, `scroll_down` moves it back toward the top. Use `page_forward` and `page_back` when direction would be ambiguous.

`wait_ms` is the longest time to wait for speech after the command, 3000 by default. The call returns earlier once speech has settled. Raise it for slow screens.

## The result

The first line says what happened, `effects:` lists what the app reported.

| Result                            | Meaning                                                                                     |
|-----------------------------------|---------------------------------------------------------------------------------------------|
| `performed`                       | TalkBack carried out the action                                                             |
| `not performed`                   | TalkBack could not, for example there is nothing to scroll                                  |
| `performed, … no effect observed` | TalkBack did its part, but no click, scroll, window change, speech or focus change followed |
| `sent`                            | The developer TalkBack on the device is too old to report results, ask for an update        |

`performed` alone does not prove that the app reacted. After `activate`, look for `clicked`, `window changed` or new speech. A control may still have changed silently, so check with `talkback_screen` or `talkback_screenshot`.

Hints such as "Double-tap to activate" arrive late. They are listed under `hints:` or as `hint` in `talkback_events`, never as the answer to a command.

## The focused element

When a command moves focus, the result ends with a line like this:

```
focused: Button ancestorIds="checkout_pay" contentDescription="Pay now" clickable="true" heading="false" enabled="true" bounds="[542,340][898,508]" package="com.example.shop"
```

- The first word is the Android class. `id` is the element's own resource id, `ancestorIds` holds the id of its direct parent. `talkback_focused_element` with a higher `ancestor_depth` searches further up and lists the ids nearest first.
- `text`, `contentDescription`, `stateDescription`, `roleDescription`, `hint` and `checked` appear only when the app provides them. `checked` is `true`, `false` or `partial`. `descendantText` holds the texts of child elements, it is left out when the element has a `contentDescription`. `selected`, `actions`, `liveRegion` and `clickableAncestor` appear only when they apply; `clickableAncestor` means that a parent takes the click. `\n` inside a value is a line break.
- `bounds` are screen pixels, left, top, right, bottom.
- No `focused:` line means that focus did not move, or that the developer TalkBack on the device is too old and needs an update.

To find the code behind an element, use the `talkback-screen-audit` skill ("Find the source").

## Auditing a screen

To walk a screen and report accessibility problems, use the `talkback-screen-audit` skill. It builds on this one.

## Tips

- Use `talkback_events` with `clear: true` before a step when you want only the speech of that step.
- `read_from_top` and `read_from_current` keep reading after the call returns. Collect the rest with `talkback_events`.
- The server has no tools for text input, keys, font size or rotation. Use `adb`, see `talkback-screen-audit`.
- Speech can arrive a moment after the command. If a result looks empty, read `talkback_events` again before concluding that nothing was spoken.

## Learn how TalkBack works

When you are unsure what TalkBack should say or do, read the official documentation instead of guessing. It is the source of truth, this skill only covers the remote control.

- [Get started on Android with TalkBack](https://support.google.com/accessibility/android/answer/6283677): what TalkBack is and how a screen reader user works with it.
- [Use TalkBack gestures](https://support.google.com/accessibility/android/answer/6151827): the gestures that the commands above stand for, and reading controls such as granularity.
- [TalkBack source code](https://github.com/google/talkback): how it builds the speech for an element.
