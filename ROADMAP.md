# Roadmap

Muzik plays YouTube Music on the phone, with no server and no account. This file lists the features planned next and the order to build them in.

The ideas come from four other open-source Android clients: [PixelMusic](https://github.com/ianshulyadav/PixelMusic), [Koda](https://github.com/Ivorisnoob/Koda), [ArchiveTune](https://github.com/rukamori/ArchiveTune), and [Metrolist](https://github.com/MetrolistGroup/Metrolist). Each feature names the projects that have it.

## Rules for every feature

- Muzik keeps working without a server and without a YouTube account.
- A feature that sends data to a third party stays off until you turn it on.
- Only validated YouTube IDs reach file paths, URLs, or the player. Imported files and backups are untrusted input.
- Prefer platform APIs and the libraries Muzik already uses. Each new dependency is a separate decision.
- Each Room schema change raises the database version and adds a migration.

## Phase 1: Player basics

### Better queue

- [x] Play next, drag to reorder, and repeat (off, all, one).
- [x] Save the queue, the current track, and the position, so the queue survives when Android stops the app. This removes a known limit from the README.

From Koda. Media3 already has `moveMediaItem` and `repeatMode`. Saving the queue needs a new Room table.

### Sleep timer

- [x] Pause after a set time.
- [x] Pause at the end of the current track.

From Koda.

## Phase 2: Discovery and lyrics

### Artist pages

- [x] Search for artists.
- [x] Open an artist page with their songs and albums.

From Koda. NewPipeExtractor has a YouTube Music artist search filter. It returns no tabs for an artist channel, so the page searches songs and albums by the artist name and keeps only the items from that channel.

### Home from history

- [x] Record each play on the phone.
- [x] Show recently played and most played tracks on Home.
- [x] Suggest tracks based on recent plays.

From Koda. Suggestions come from the YouTube Music mix (`RDAMVM<videoId>`) of the most recent play. The history table can later feed listening stats.

### Lyrics upgrades

- [x] Shift the lyric timing when lines run early or late. Save the offset for each track.
- [x] Show a romanized line under lyrics in other scripts.

From PixelMusic, Koda, and Metrolist. `android.icu.text.Transliterator` romanizes on the phone, but only on Android 10 (API 29) and later. ICU reads Japanese kanji as Mandarin pinyin, so kanji lines romanize poorly.

## Phase 3: Library and data

### Backup and restore

- [x] Save likes, playlists, follows, and play history to a JSON file that you pick with the system file picker.
- [x] Load a backup file and merge it into the library.

From Koda, ArchiveTune, and Metrolist. Muzik already uses kotlinx.serialization. Validate every ID in a backup and skip bad rows. Backups do not include downloaded audio.

### Playlist import

- [x] Import a YouTube or YouTube Music playlist link as a local playlist.
- [x] Import a public Spotify playlist link.
- [x] Import a CSV file with title and artist columns.
- [x] Match Spotify and CSV tracks with a YouTube Music search, then review matches and failed tracks.

From PixelMusic, ArchiveTune, and Metrolist. Spotify import reads public embed pages, which show up to 100 songs. Matching by title and artist can pick the wrong version of a song, which is why the review step matters.

### Tagged exports

- [x] Copy downloaded songs to shared storage with title and artist tags, plus album and cover art when available, so other music apps can play them.
- [x] Keep private downloads as the default.

From Koda. Muzik tags a copy with JAudioTagger. Android 10 and later save it through MediaStore. Android 8 and 9 use the file picker. Both paths work without a storage permission.

## Phase 4: Devices and integrations

### Widget and Quick Settings tile

- [x] A home-screen widget with artwork and play controls.
- [x] A Quick Settings tile that plays and pauses.

From Koda. The tile uses the platform `TileService`. The home-screen widget uses Jetpack Glance.

### Android Auto

- [x] Browse likes, playlists, and downloads on the car screen.
- [x] Play and control music from the car.

From PixelMusic, Koda, ArchiveTune, and Metrolist. `PlaybackService` uses Media3's `MediaLibraryService` to serve the library and playback commands.

### Cast

- [ ] Play on Chromecast and other Google Cast devices.

From PixelMusic and Metrolist. This needs `media3-cast` and Google Play services, which are new dependencies. The Cast device fetches the stream itself, so it cannot send `YouTube.mediaUserAgent`. Downloaded files would need a small local server on the phone. Test both on a real Cast device before you build the UI.

## Design

### Material 3 Expressive

- [x] Redesign the player, lists, album, artist, and library pages with Material 3 Expressive shapes, colors, and motion.
- [x] Use the Allo variable typeface. It is under the SIL Open Font License, and the license ships in the app.

## v0.2.0: UI improvements

### Mini player

- [x] Pull the mini player up to open the full player, and pull the full player down to close it. The player follows your finger.
- [x] Make the open and close motion smooth, with springs from the Material 3 Expressive motion scheme.

From PixelMusic. The mini player grows into the full player in place. Dragging a list down from its top also closes the player.

### Bolder text

- [x] Use heavier Allo weights for titles, song names, and buttons. Allo is a variable font, so this needs no new font file.

### Logo on Home

- [x] Show the Muzik logo at the top of Home. Reuse the launcher icon drawable `ic_launcher_foreground`.

### Search suggestions

- [x] Show suggestions while you type in Search.

NewPipeExtractor already has `YoutubeSuggestionExtractor`. Wait for a short pause in typing before each request. YouTube already receives each search, so suggestions send no new kind of data.

### Predictive back

- [x] Animate the back gesture, so you see the previous screen before you lift your finger. This covers the player, album, artist, and playlist pages.

`NavDisplay` shrinks the page you leave during the gesture. Tabs fade instead of sliding. The player uses the same back system, so it closes before the page changes.

### High-quality album covers

- [x] Show sharper covers on the player, album pages, the widget, and Android Auto.

`bestImage` already picks the largest image that NewPipeExtractor returns. Covers on `lh3.googleusercontent.com` can request a larger size in the URL. Covers on `i.ytimg.com` are video thumbnails, so a song page can need its album cover instead. Keep `trustedArtworkUrl` checks for every new URL. The widget stays at 192 pixels.

## v0.3.0: Player and search polish

- [x] Take the player colors from the album cover.
- [x] Load sharp covers for search, radio, and album songs.
- [x] Let the mini player float above the page, with previous, play, and next buttons.
- [x] Show recent searches, a top result, and filter chips in search.
- [x] Move the lyric timing controls behind a small button.

## v0.4.0: Player layout and fixes

- [x] Make the album cover in the player bigger.
- [x] Remove the Playing button. Move Lyrics and Queue to quiet buttons at the bottom of the player.
- [x] Draw the wavy seek line with round ends.
- [x] Keep the Recently played cards at one height, whatever the title length.
- [x] Open the keyboard when you tap Search.
- [x] Fix albums that fail to open with "YouTube did not answer". R8 removed a protobuf field that NewPipe reads by reflection, so only release builds failed.
- [x] Crop letterboxed covers in the home-screen widget.
- [x] Animate the player icons: play morphs into pause, the heart pops, repeat spins, and the moon tilts.

## Status notes and history

Dated notes moved out of `AGENTS.md`. They record past states, not current rules.

- On 2026-11-26 all releases and tags from the old web app (v0.1.0 to v0.15.0) were deleted. The Android app starts again at `v0.1.0-alpha.1`.
- ListenBrainz scrobbling was removed after v0.7.0.
- v1.4.0 shipped a moving tab indicator and an icon bounce. v1.5.0 removed them and brought back the v1.3.0 tab bar.
- On 2026-12-03, the redroid test device still had the older Room v5 schema (`663a2920e1d12ce1a286fbf5da78c2e3`). The current Room v5 build expects `eb4e9b6ef56fd14a7eb8af3d92fa4b0c` and exits on startup with that data. A temporary debug build with the `.searchpreviewcheck` application ID suffix used a fresh database on the same device. It verified the search keyboard, song and album previews, Android Back from an album, and full results. The temporary package was removed after the check.

## Not planned

These features exist in the four projects but are not on this roadmap.

| Feature | Reason |
| --- | --- |
| Song radio, audio effects, listening stats, local files | Not chosen for now. Listening stats can reuse the Phase 2 history table. |
| Theme options, in-app updater | Not chosen for now. |
| YouTube sign-in and sync | Muzik works without an account. |
| Music recognition | It sends recorded audio to Shazam. |
| Listen Together | It needs a server. Metrolist runs its own. |
| AI playlist generator | It needs a key for a third-party AI service. |
| Video, Shorts, and comments | Muzik is a music app. |
