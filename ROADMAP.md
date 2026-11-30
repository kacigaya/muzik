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
- [ ] Translate lyrics. Skipped for now (decision of 2026-11-30).

From PixelMusic, Koda, and Metrolist. `android.icu.text.Transliterator` romanizes on the phone, but only on Android 10 (API 29) and later. Translation needs an online service or an on-device model. Choose one before you build it, and keep it off until you turn it on. ICU reads Japanese kanji as Mandarin pinyin, so kanji lines romanize poorly.

## Phase 3: Library and data

### Backup and restore

- [ ] Save likes, playlists, follows, and play history to a JSON file that you pick with the system file picker.
- [ ] Load a backup file and merge it into the library.

From Koda, ArchiveTune, and Metrolist. Muzik already uses kotlinx.serialization. Validate every ID in a backup and skip bad rows. Backups do not include downloaded audio.

### Playlist import

- [ ] Import a YouTube or YouTube Music playlist link as a local playlist.
- [ ] Import a Spotify playlist link.
- [ ] Import a CSV file with title and artist columns.
- [ ] Match each track with a YouTube Music search, then let you review the matches and see which tracks failed.

From PixelMusic, ArchiveTune, and Metrolist. Spotify needs either API credentials or a parser for its public pages. Choose one. Matching by title and artist can pick the wrong version of a song, which is why the review step matters.

### Tagged exports

- [ ] Copy downloaded songs to shared storage with title, artist, album, and cover art tags, so other music apps can play them.
- [ ] Keep private downloads as the default.

From Koda. This removes a known limit from the README. Android 10 and later can write through MediaStore with no storage permission. Android 8 and 9 need `WRITE_EXTERNAL_STORAGE`. Muzik has no tag writer for m4a files yet.

## Phase 4: Devices and integrations

### Widget and Quick Settings tile

- [ ] A home-screen widget with artwork and play controls.
- [ ] A Quick Settings tile that plays and pauses.

From Koda. The tile uses the platform `TileService`. The widget can use platform `RemoteViews` or Jetpack Glance, which is a new dependency.

### Android Auto

- [ ] Browse likes, playlists, and downloads on the car screen.
- [ ] Play and control music from the car.

From PixelMusic, Koda, ArchiveTune, and Metrolist. `PlaybackService` must change from `MediaSessionService` to `MediaLibraryService` and serve a browse tree.

### Cast

- [ ] Play on Chromecast and other Google Cast devices.

From PixelMusic and Metrolist. This needs `media3-cast` and Google Play services, which are new dependencies. The Cast device fetches the stream itself, so it cannot send `YouTube.mediaUserAgent`. Downloaded files would need a small local server on the phone. Test both on a real Cast device before you build the UI.

### Scrobbling

- [ ] Send plays to Last.fm or ListenBrainz. Off by default.
- [ ] Hold scrobbles while offline and send them later.

From PixelMusic, Koda, ArchiveTune, and Metrolist. You add your own Last.fm API key or ListenBrainz token. Keep these keys out of backups.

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
