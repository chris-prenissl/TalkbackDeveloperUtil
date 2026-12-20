---
name: talkback-remote-control
description: Drive the TalkBack screen reader on an Android device or emulator through the talkback MCP server and read what it speaks. Use when checking accessibility of an Android screen, such as focus order, content descriptions, roles, states or scrolling, or when you need to see what a screen reader user hears.
---

# Test Android accessibility with TalkBack

The `talkback` MCP server sends TalkBack actions to a device over `adb` and returns what TalkBack speaks. It has three tools:

- `list_devices`: adb devices and emulators with state and model.
- `talkback_command`: performs one action and returns the speech that follows.
- `talkback_events`: reads the buffered speech and handled commands, oldest first. Pass `clear: true` to empty the buffer.

`talkback_command` and `talkback_events` take an optional `serial`. It can be left out when exactly one device is connected.

## Before you start

1. Call `list_devices`. Continue only with a device whose state is `device`. A device that shows `unauthorized` needs its USB debugging prompt accepted.
2. If a command fails with a message that nobody receives the broadcast, the developer TalkBack is not installed or not enabled on that device. Ask the user to install and enable it, see the README section "Use only the MCP server and the developer TalkBack". Do not try to install it yourself unless asked.
3. After a fresh install TalkBack shows a one-time tutorial that covers the screen. Send `back` to dismiss it.
4. Only one TalkBack can run at a time. The developer build replaces the stock one while it is enabled.

## Commands

Pass these names as `command` to `talkback_command`.

| Purpose | Commands |
|---|---|
| Move focus | `next`, `previous`, `first_in_screen`, `last_in_screen` |
| Jump by structure | `next_container`, `previous_container`, `next_window`, `previous_window` |
| Reading granularity | `next_granularity`, `previous_granularity` |
| Act on the focused element | `activate`, `long_activate` |
| System | `back`, `home`, `overview`, `notifications`, `quick_settings` |
| Scroll | `scroll_up`, `scroll_down`, `scroll_left`, `scroll_right`, `page_forward`, `page_back` |
| Read aloud | `read_from_top`, `read_from_current` |

Scroll commands are named by finger direction: `scroll_up` moves a list forward, `scroll_down` moves it back toward the top. Use `page_forward` and `page_back` when direction would be ambiguous.

`wait_ms` is the longest time to wait for speech after the command, 3000 by default. The call returns earlier once speech has settled. Raise it for slow screens.

## How to test a screen

1. Send `first_in_screen` to start at the top.
2. Send `next` repeatedly. After each call read the returned speech. Stop when the first element is spoken again or `last_in_screen` is reached.
3. Collect the sequence of spoken texts. This is what a screen reader user hears, in order.
4. Check for these problems:
   - An element with no speech, or speech that only repeats its type, such as "button" without a name.
   - A name that does not describe the action, or that is repeated for different elements.
   - A missing role or state, such as a toggle that does not say whether it is on.
   - An illogical order compared with the visual layout.
   - Focus that gets stuck, skips content or leaves the screen unexpectedly.
   - Content that is only reachable after scrolling and never announced.
5. Use `activate` to follow a control, read the new screen the same way, then `back`.

## Tips

- Use `talkback_events` with `clear: true` before a step when you want only the speech of that step.
- Speech can arrive a moment after the command. If a result looks empty, read `talkback_events` again before concluding that nothing was spoken.
- Report findings with the exact spoken text, the command sequence that produced it and what you expected instead.
