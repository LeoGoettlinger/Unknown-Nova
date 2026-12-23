# Six sound-history tools

Access: `-` → Sound Detector → Sound-Verlauf. This extends the existing passive
local-playback history, not player/base detection. It adds no module, listener,
profile field, background scan, command, automatic file write, or synthetic sound.
The canonical inventory stays at **19 modules / 34 additive profile fields**.

1. **Search**: up to 64 characters, normalized case/compatibility/accent matching.
   All whitespace-separated terms must occur in the sound ID or floored block
   coordinates. Negative coordinates use floor, not truncation.
2. **Order**: newest, sound ID, nearest. Nearest captures the local player's own
   position when selected; `Standort neu` explicitly refreshes it. Events and
   return navigation do not silently move the origin. No teleport/world lookup.
   Without a valid origin the view falls back to ID order.
3. **Details**: full frozen ID, dimension, exact and block position, group count,
   age at opening and grouping semantics. Wrapped/paginated read-only content
   remains readable after the original expires. Same ID/block events less than
   250 ms apart group; latest position/time wins; count is capped at 999.
4. **Filtered export**: `Ansicht prüfen` captures all matching groups in displayed
   order (not just the page). A separate `Ansicht kopieren` confirmation writes
   the reviewed text once. The review shows tabs as ` | `; the clipboard contains
   actual tabs. Bounded to 32 groups / 8192 characters, with version, dimension,
   IDs, block coordinates and group counts. This is export only, not an import
   promise or source attribution. Existing immediate single-entry copy remains.
5. **Remove entry**: `Entfernen` opens a captured-entry review;
   `Ereignis entfernen` removes only that exact history identity, once.
6. **Clear history**: `Verlauf leeren` reviews the whole captured history,
   including filter-hidden entries. `Historie leeren` affects only this history,
   **not** the independent HUD history, routes/cooldowns or active listener.

New/grouped/expired observations, history changes, lifetime setting revisions
(including changed-and-restored values), focus loss, world/connection changes,
resize or screen removal invalidate pending write/destructive confirmations.
Review again rather than applying to replacement rows. No undo. Export/removal/
clear require a current player/world. Existing waypoint handoff remains separate.

## Validation scope

Core contracts exercise sizes 1–32, sorting/filtering/normalization, immutable
captures, exact bounded export, foreign/duplicate identities, wrong owner/thread/
action, one-shot consumption, grouping/expiry/revision ABA and history isolation.
Source contracts only check boundaries; they are not execution evidence.
Native no-world fixtures use explicitly **synthetic model records** for control
layout/search/resize rejection and separately extract frozen details. World
fixtures use real vanilla `playsound` dispatch with an independent sound listener,
not direct calls to Nova's playback listener, for all six tools and side-effect
isolation. Exact dual-target execution evidence is recorded separately after CI.
Software extraction/screenshots/callbacks do not prove physical input, actual
loudspeaker output, DPI/pixel quality, hardware, cross-OS or release acceptance.
