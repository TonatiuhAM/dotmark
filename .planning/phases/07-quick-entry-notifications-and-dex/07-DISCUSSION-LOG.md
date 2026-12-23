# Phase 7: Quick Entry, Notifications and DeX - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-12-22
**Phase:** 07-quick-entry-notifications-and-dex
**Areas discussed:** Keyboard vs new navigation, Right-click menu, Arriving from outside, Several windows

---

## Keyboard vs new navigation

| Question | Options | Selected |
|---|---|---|
| What `m` / Ctrl+M does now that the screens menu is gone | Open "Más" (sidebar focus on the open screen) / Focus the capsule or sidebar / Add number shortcuts too | Open "Más" ✓ |
| Focus between sidebar and list | Tab / Shift+Tab / Tab plus h/l / You decide | Tab / Shift+Tab ✓ |
| Where shortcut-opened surfaces morph from | From the usual button / Plain fade, no morph | From the usual button ✓ |
| Help dialog | Glass sheet with the table / Compact centered card / You decide | Glass sheet ✓ |
| More questions? | Next area / More questions | Next area ✓ (first focus, focus look and no-op keys left to Claude) |

## Right-click menu

| Question | Options | Selected |
|---|---|---|
| Relation to the long-press menu (ADR-250) | Same component, more rows / Long press gets the full list too / Separate plain menu | Same component ✓ |
| Anchor | At the cursor / Anchored to the card | At the cursor ✓ |
| Items | Only valid actions / Always the full list, invalid greyed | Only valid actions ✓ |
| Delete | Same confirm panel (ADR-241) / Delete at once + Deshacer | Same confirm panel ✓ |
| More questions? | Next area / More questions | Next area ✓ (hover look and mouse drag check left to Claude) |

## Arriving from outside

| Question | Options | Selected |
|---|---|---|
| Composer already open with a draft | Keep draft, append share / Replace with a fresh composer / Ask which to keep | Keep and append ✓ |
| Another sheet open or ritual running | Close panels like the widget / Protect unsaved edits | Close like the widget ✓ |
| Composer morph origin | From "+", like the widget / Already open, no morph / You decide | From "+" ✓ |
| Shared link prefill | As is, cursor at start / As is, cursor at end | Cursor at start ✓ |
| No file or permission | Open the first-use screen with a notice / Notice with a button | First-use screen ✓ |
| 9:00 notification after the ritual is done | The ritual anyway / Pendientes instead | The ritual anyway ✓ |
| More questions? | Next area / More questions | Next area ✓ (channels and the tile and notification icons left to Claude) |

## Several windows

| Question | Options | Selected |
|---|---|---|
| Undo scope | The last action anywhere / Only that window's actions | Last action anywhere ✓ |
| Shared vs per window | File shared, view per window / Everything mirrored | View per window ✓ |
| Second windows and where outside entries go | DeX's own new window, entries go to the most recent window / Outside entries open a new window | DeX's own ✓ |
| Done? | Done / More questions | Done ✓ |

## Claude's Discretion

- First focused row, the focus and selection look (the Lavender `focus` role), no-op keys.
- Hover look; making a mouse drag reach SwipeRow with the same threshold.
- Notification channels, the small icon, the tile's label and icon.
- Multi-window plumbing (ref-counted watching, intent routing, keeping an open sheet across a resize) and the scheduling mechanism.

## Deferred Ideas

- Number shortcuts 1–6 and h/l to switch panels (not chosen).
- The full action list on touch long press (not chosen; it would change ADR-250).
