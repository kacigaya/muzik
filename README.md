<div align="center">

<picture><source media="(prefers-color-scheme: dark) and (max-width: 640px)" srcset="assets/readme/dark/banner-m.svg"><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/banner.svg"><source media="(max-width: 640px)" srcset="assets/readme/light/banner-m.svg"><img src="assets/readme/light/banner.svg" alt="Muzik: Open-source music for Android" width="100%"></picture>

<a href="https://github.com/kacigaya/muzik/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/btn-download.svg"><img src="assets/readme/light/btn-download.svg" alt="Download APK"></picture></a>
<a href="ROADMAP.md"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/btn-roadmap.svg"><img src="assets/readme/light/btn-roadmap.svg" alt="Roadmap"></picture></a>
<a href="CHANGELOG.md"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/btn-changelog.svg"><img src="assets/readme/light/btn-changelog.svg" alt="Changelog"></picture></a>

<picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/badge-adfree.svg"><img src="assets/readme/light/badge-adfree.svg" alt="No ads"></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/badge-server.svg"><img src="assets/readme/light/badge-server.svg" alt="No server"></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/badge-m3e.svg"><img src="assets/readme/light/badge-m3e.svg" alt="Material 3 Expressive"></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/badge-gpl.svg"><img src="assets/readme/light/badge-gpl.svg" alt="GPL-3.0"></picture>

</div>

<h2 id="features"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-features.svg"><img src="assets/readme/light/h-features.svg" alt="Features"></picture></h2>

<picture><source media="(prefers-color-scheme: dark) and (max-width: 640px)" srcset="assets/readme/dark/features-m.svg"><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/features.svg"><source media="(max-width: 640px)" srcset="assets/readme/light/features-m.svg"><img src="assets/readme/light/features.svg" alt="Features: search, background playback, offline downloads, follow, synced lyrics, and no server" width="100%"></picture>

<details>
<summary><b>All features</b></summary>

- Search YouTube Music for songs, artists, albums, and playlists.
- Open an artist page with their songs and albums.
- Home shows what you played recently, what you play most, and mixes and suggestions based on your last song, your favourites, the time of day, and songs you used to play. Suggestions you do not play make room for new ones. The play history stays on your phone.
- Stream with background playback, lock-screen controls, and Bluetooth controls.
- Play or shuffle an album or playlist. Add songs to the queue, play one next, drag to reorder, remove them, or clear the queue. Repeat the queue or one song.
- The queue, the current song, and the position stay when Android stops Muzik.
- Set a sleep timer that pauses after 15 to 60 minutes or at the end of the song.
- Add the Muzik widget to your home screen or the Muzik tile to Quick Settings. Both can play and pause your queue.
- Browse liked songs, playlists, and downloads in Android Auto. Use the car controls to play and pause.
- Like songs and build playlists. They stay on your phone.
- Download songs, albums, and playlists for offline play.
- Export a downloaded song as an M4A with title and artist. Muzik adds the album and cover art when available. On Android 10 and later, the copy goes to `Music/Muzik`. On Android 8 and 9, the file picker lets you choose where to save it.
- Follow an album, playlist, or artist. Muzik checks it every 12 hours and downloads new tracks. For an artist, it downloads only albums and singles that come out after you follow.
- Synced lyrics from [LRCLIB](https://lrclib.net). Tap a line to jump to it. Move the lines earlier or later when they are out of sync; Muzik remembers this for each song. A download saves the lyrics next to the audio.
- On Android 10 and later, lyrics in other scripts get a romanized line. Japanese kanji come out as Mandarin pinyin.
- Light and dark themes, with Material You colors on Android 12 and later.
- A bottom bar on phones, and a navigation rail with list and detail side by side on tablets and foldables.

</details>

<h2 id="install"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-install.svg"><img src="assets/readme/light/h-install.svg" alt="Install"></picture></h2>

Download `muzik-<version>.apk` from the [newest release](https://github.com/kacigaya/muzik/releases), then open it on your phone. The app needs Android 8.0 or later. Alpha releases are pre-releases.

<h2 id="build"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-build.svg"><img src="assets/readme/light/h-build.svg" alt="Build from source"></picture></h2>

Requirements: JDK 21 and the Android SDK with platform `android-37.2` and build-tools `36.0.0`. Set `sdk.dir` in `local.properties`, or set `ANDROID_HOME`.

The shared design system [kit](https://github.com/kacigaya/kit) is a Git submodule, so clone with `--recursive` (or run `git submodule update --init` in an existing clone). kit builds with its own `local.properties`: copy yours into `kit/`, or set `ANDROID_HOME`.

```sh
git clone --recursive https://github.com/kacigaya/muzik.git
cd muzik
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

The debug APK is in `app/build/outputs/apk/debug/`.

<details>
<summary><b>Technical specifications</b></summary>

- **Core platform**: Kotlin 2.4.21, AGP 9.5.3, Gradle 9.9.2, JDK 21. Compile SDK 37.2, min SDK 26 (Android 8.0).
- **UI & design**: Jetpack Compose, Material 3 Expressive, Navigation 3 with a list-detail scene, and `NavigationSuiteScaffold`. Theme from the shared kit design system (`KitTheme`): dynamic color (Material You) on Android 12+, brand colors from the seed `#6750A4` otherwise. Light and dark themes. The Allo variable typeface from kit (SIL Open Font License 1.1).
- **YouTube**: [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) over OkHttp. It uses the visionOS client and needs no PO token.
- **Playback**: Media3 ExoPlayer in a `MediaSessionService`.
- **Storage**: Room with KSP for likes, playlists, downloads, and follows.
- **Background work**: WorkManager for downloads and the 12-hour follow check.
- **Images**: Coil 3.
- **Lyrics**: [LRCLIB](https://lrclib.net), with an LRC parser.
- **License & requirements**: free and open source under GNU GPL v3.0. No account, no ads, no analytics. Android 8.0 or later.

</details>

<details>
<summary><b>Project structure, CI, and release signing</b></summary>

- Code: `app/src/main/kotlin/app/muzik/` has `data/` (YouTube, Room, lyrics), `playback/` (the Media3 service and the audio resolver), `download/` (WorkManager workers), and `ui/` (Compose screens and the view model).
- Tests: `:app:testDebugUnitTest` runs the unit tests and the screenshot tests. The screenshot tests use Robolectric and Roborazzi, and compare the screens with the images in `app/src/test/screenshots/`. To record new images after an intended change, add `-Proborazzi.test.record=true`.
- CI: `.github/workflows/ci.yml` runs tests, lint, and the debug build on each push to `main` and on pull requests. Pushes to `main` and a nightly run also smoke test the release APK on an emulator. A failed run uploads reports and screenshot differences.
- Release builds: set `MUZIK_KEYSTORE`, `MUZIK_KEYSTORE_PASSWORD`, `MUZIK_KEY_ALIAS`, and `MUZIK_KEY_PASSWORD` (or `muzik.keystore`, `muzik.keystorePassword`, `muzik.keyAlias`, `muzik.keyPassword` as Gradle properties; environment variables take priority). If any value is missing, the release APK stays unsigned. Keep keys outside the repository. A `vX.Y.Z` tag runs [release.yml](.github/workflows/release.yml): a wait for the green CI run of that commit on `main`, the signed build, a smoke test, a certificate check, and publishing with `SHA256SUMS.txt`. The tag must match `versionName`, and `CHANGELOG.md` must have a section for the version.
- README images: `uv run tools/readme-art.py` builds the images in `assets/readme/`. Run it after a change to their texts.
- Website: `site/` holds the download page (Next.js, static export to GitHub Pages).

</details>

<h2 id="privacy"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-privacy.svg"><img src="assets/readme/light/h-privacy.svg" alt="Privacy"></picture></h2>

- No account, no analytics, no ads.
- Muzik has no server. Your phone talks to YouTube directly, so YouTube sees your own IP address, as it does in its own app.
- Likes, playlists, follows, and downloads stay on your phone. Uninstalling Muzik deletes its private downloads. Exported copies stay in shared storage.
- Android cloud backup is off for the app data. On Android 12 and later, a device-to-device transfer copies your likes, playlists, and follows, but not your downloads.
- In Library, tap **Backup** to save liked songs, playlists, follows, play history with skips and where each play started, and hidden suggestions as a JSON file. Restore adds missing entries and keeps existing data. Two playlists with the same name and different songs stay separate. Backup files can be up to 4 MiB and exclude downloaded audio.
- In Library, tap **Import playlist** to load a YouTube link, a public Spotify link, or a CSV file with `title` and `artist` columns. Review matches before you save. A CSV can contain up to 1,000 songs and must fit in 1 MiB. Spotify's public preview exposes up to 100 songs.
- When you follow an album, playlist, or artist, Muzik checks it in the background every 12 hours.

The app sends requests to these services only:

| Service | Use | Data sent |
|---|---|---|
| YouTube | Search, artist, album, and playlist pages, Home suggestions, audio streams, downloads, cover images, playlist import | Search text, the names of the artists you open, the IDs of the songs, albums, playlists, and artists you open, play, download, or follow, the IDs of up to 4 songs from your plays and likes for Home mixes, and song titles and artists from a Spotify or CSV import you start. The User-Agents are generic and carry no personal data. |
| Spotify | Public playlist import | The playlist ID from the link you enter. |
| [LRCLIB](https://lrclib.net) | Synced lyrics | The title, artist, album, and duration of the song, and the User-Agent `Muzik/<version> ( https://github.com/kacigaya/muzik )` |
| GitHub | Update checks and APK downloads | The User-Agent `Muzik/<version>` only. |

<h2 id="faq"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-faq.svg"><img src="assets/readme/light/h-faq.svg" alt="FAQ"></picture></h2>

- **Is Muzik really free?** Yes. Open source under GNU GPL v3.0, with no ads, no analytics, and no account.
- **Do I need a Google account?** No. Muzik does not sign in to YouTube.
- **Why does playback fail with "Sign in to confirm you're not a bot"?** YouTube blocks some networks. Try another network, such as mobile data.
- **Can other music apps play my downloads?** Use **Export song** in the downloaded song's menu to save a tagged copy that other music apps can play. Muzik keeps the original in its private storage.
- **How do I verify a download?** Compare it with `SHA256SUMS.txt` of the release, or run `apksigner verify --print-certs` and check the certificate SHA-256 in [Install](#install).

<h2 id="credits"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-credits.svg"><img src="assets/readme/light/h-credits.svg" alt="Credits"></picture></h2>

YouTube search, pages, and streams: [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor). Lyrics: [LRCLIB](https://lrclib.net). Playback: [AndroidX Media3](https://github.com/androidx/media). The icons are Material Symbols, under the Apache License 2.0. The app text uses the [Allo](https://allo.joshpuckett.me/) typeface by Josh Puckett, under the SIL Open Font License 1.1. The README images use the [Google Sans Flex](https://github.com/google/fonts/tree/main/ofl/googlesansflex) typeface, under the SIL Open Font License 1.1.

Muzik is licensed under the **GNU General Public License v3.0** ([LICENSE](LICENSE)), because it includes NewPipeExtractor. Muzik is not affiliated with YouTube or Google.

M4A tagging uses JAudioTagger 3.0.1. The APK includes its license. [Source code](https://repo.maven.apache.org/maven2/net/jthink/jaudiotagger/3.0.1/jaudiotagger-3.0.1-sources.jar) · [LGPL 2.1 license](app/src/main/res/raw/license_lgpl_2_1.txt)

Settings > About lists every open-source component in the APK with its license text.

Version history is in [CHANGELOG.md](CHANGELOG.md). Planned features are in [ROADMAP.md](ROADMAP.md).
