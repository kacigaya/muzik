# Search while typing

Reserve two music rows under the search field. Show one song and one album when both are available. Show text suggestions directly below them. The Search key and **See all** open the full results.

The app implements this layout in `SearchPreview.kt`. The images below are the original proposal captures.

## What caused the scroll

In the previous typing preview, library rows and music rows appeared above the keyed text suggestions. The text suggestions and the music request finish independently. If a text suggestion is the first visible item when music arrives, Compose can keep that key at the top and insert the music above it. The screenshots are consistent with that sequence. The previous preview also allowed up to three library rows, three online songs, and two albums above the first text suggestion.

## Layout and actions

- Keep Muzik’s rounded search field fixed above one scrollable list. Use the existing Material 3 surface colors and Allo type. Use emphasized title text for the two sections and a low tonal surface for music.
- Give the first slot to the best library song when one matches. Otherwise, use the first online song. Reserve the second slot for the first album. If a type is missing after all relevant requests finish, fill the spare slot with the next distinct song or album if available. Keep up to two other library matches in a section below text suggestions so they remain reachable. Hide the Suggestions heading when there are no terms.
- Tap a song to play it. Keep the existing source queue and tapped song index. Tap an album to open it. Keep the current Search entry behind it for Back. Reuse the current submit action for **See all**, the keyboard Search key, and a text suggestion. Keep the edit and remove actions on text suggestions.
- Use minimum 64dp music rows, 40dp covers, and minimum 48dp touch targets. Let text and rows grow with font scale. Keep focus order aligned with the visible order. Hide any covered Browse or Results content from accessibility and keyboard focus while editing. Label song and album actions for TalkBack. Announce loading once for the current query. Keep skeletons out of the focus order.
- Keep the same reading order at every width, with a centered search column up to 600dp wide within the active pane. Respect the IME inset in the search pane. When the keyboard closes, restore bottom space for the mini player and navigation. Keep the current Back sequence and detail navigation. At short heights or large font sizes, let the content scroll naturally.

## Request and scroll behavior

1. Use the existing normalized preview text, which trims spaces and caps the lookup at 100 characters. Keep the full field text for submit. For a new, non-empty preview query, reset the preview list to the top once. Keep the search field focused and preserve its cursor. Keep the same list state for all updates to that query.
2. Create the preview state for the new query before starting the debounce. Reserve both slots with static, noninteractive skeleton rows. Show matching recent terms immediately. Run the existing Room lookup right away.
3. Keep the 250ms remote debounce. Run song, album, and text-suggestion lookups in parallel, using the existing YouTube search helpers. Fetch artists and playlists on submit. Track each outcome independently under the same query. Use a separate preview path from full search. Reuse complete results for the same query when available. Keep partial preview data out of the full-result cache. Cancel on edit, clear, submit, or leaving typing mode. Guard each result write against an out-of-date query, including repeated queries across separate edits.
4. Fill the reserved rows as results become available. Dedupe online songs against the library by track ID. Wait for the local match decision before filling the first slot with an online song. Fill the album slot independently. Keep any visible library result in the first slot. Use stable keys for the slots and terms. Do not trigger a scroll on network completion. Use a short theme effects spring for a content fade if desired. Keep row replacement immediate when system animations are off.
5. When fewer than two results are available, remove unused placeholders. Put the empty or unavailable message in the preview section. If the user already scrolled into the terms, preserve that visible anchor as the unused space collapses.
6. Keep local rows, any successful online rows, and recent terms usable when a request fails. Show **Online matches unavailable** when a music lookup failed and no online music is available. If one music lookup still produced results, keep them and let **See all** retry through full Search. Show **No songs or albums found** only after successful empty music results and a finished library lookup. Use **See all** to submit again through the existing Search flow, which already handles errors and retries.

A single Material 3 LoadingIndicator would signal work, but it would still need reserved space to stop late results moving above the visible list. Two static rows show where the content will land and keep the preview compact. A pinned section switch would make it easier to jump back after deliberate scrolling, at the cost of more controls above the keyboard.

## Robolectric mockups

| Capture | Scenario |
| --- | --- |
| [Loading](1_loading.png) | Text suggestions are ready first. Two slots hold space for music. |
| [Library match](2_library_match.png) | A download is playable while online music is pending. |
| [Ready](3_ready.png) | One song, one album, and text suggestions fit above the keyboard region. |
| [Unavailable](4_unavailable.png) | The download and recent searches remain available. |
| [Empty](5_empty.png) | Music returns no matches, and text suggestions remain useful. |
| [Large text](6_large_text.png) | 320dp wide with 200% font scale. |
| [Wide](7_wide.png) | The same reading order in a 1024dp viewport. |

Each PNG shows light and dark. Phone captures use a 560dp viewport to represent the space above the keyboard. Covers and results are fixtures. The focused case checks that the first text suggestion stays at the same bounds when two loading rows become two music rows. The prototype uses test-only Compose code and the same search input overload as the app. Keep that input behavior because the state-based SearchBar integration previously blocked the platform keyboard in this layout. The app screenshot test also checks the position of a text suggestion when an album arrives late. View-model tests cover partial failure and cancellation across repeated queries.
