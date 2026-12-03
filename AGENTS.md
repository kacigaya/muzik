# Muzik

Muzik is a standalone Android app. It searches, streams, and downloads YouTube Music on the phone. No server is involved, so YouTube sees the listener's own IP address.

`web/` is the landing page for the app (Next.js, static export to GitHub Pages). It has its own `AGENTS.md`. `.github/workflows/pages.yml` runs `scripts/audit_dependencies.mjs` from `web/`, so keep that script.

## Toolchain

- Gradle wrapper 9.9.2, AGP 9.5.3 (built-in Kotlin), Kotlin 2.4.21, JDK 21. Verified on OpenJDK 21.0.13.1, aarch64 Linux (2026-11-26).
- Android SDK: `/home/ubuntu/android-sdk`, set in `local.properties` (not committed). Set `ANDROID_HOME=/home/ubuntu/android-sdk` in worktrees without `local.properties`. The app compiles against `android-37.2`. Min SDK 26.
- The host is aarch64 Linux. `~/.gradle/gradle.properties` overrides aapt2 with a native arm64 build.
- NewPipeExtractor comes from JitPack only. `settings.gradle.kts` limits JitPack to the `com.github.teamnewpipe` and `com.github.TeamNewPipe` groups.

## Commands

```sh
./gradlew :app:testDebugUnitTest   # unit tests
./gradlew :app:lintDebug           # lint
./gradlew :app:assembleDebug       # debug APK
```

CI (`.github/workflows/ci.yml`) runs all three on each push to `main` and on pull requests. A failed run uploads reports and screenshot differences.

## Screenshot tests

- `ScreenshotTest` and `LargeScreenshotTest` (`app/src/test/kotlin/app/muzik/ui/`) use Robolectric 4.18.1 with native graphics and Roborazzi 1.79.0. They render `MuzikRoot` on SDK 35, US English, at 411dp by 891dp (xxhdpi) and 1280dp by 800dp (xhdpi), in light and dark.
- They compare against `app/src/test/screenshots/`. Differences go to `app/build/outputs/roborazzi/`. Each capture also checks that every clickable node has a name.
- Test data is fixed. The view model's `searchMusic`, `searchSongs`, `suggestSearch`, `collectionTracks`, `artistPage`, `relatedTracks`, `findLyrics`, and `importYouTube` seams replace YouTube and LRCLIB, so tests never use the network. Room data comes from the test.
- `TestCovers.kt` draws the test covers as PNG files and installs a Coil loader that decodes on the main thread. It also sets `artworkColorContext`, so cover colors are ready before each capture.
- `MainActivity` calls `MuzikViewModel.connect()`. Tests do not, because Robolectric cannot bind the Media3 session service.
- Ripples are off in tests, because they fade on the platform clock.
- An `AlertDialog` with a text field (`NameDialog`) never goes idle under Robolectric, so tests do not open it. Wait for Room changes with `awaitRoom`, which runs the main looper; `compose.waitUntil` alone can time out.
- To accept an intentional visual change:
  1. Run `./gradlew :app:testDebugUnitTest --tests 'app.muzik.ui.*ScreenshotTest' -Proborazzi.test.record=true`.
  2. Inspect each changed PNG file in both themes.
  3. Run the normal checks again. They compare without recording.
  4. Commit the references with the change.
- Do not record new references to hide an unexplained failure. Rendering can differ between host architectures. CI runs on x86, and the references come from an arm64 host. Each comparison allows 0.01% of the pixels to differ, because offscreen layers such as the faded list edges anti-alias a few pixels differently on each architecture.

## Design mockups

- `SearchMockups.kt` (`app/src/test/kotlin/app/muzik/ui/`) draws the proposed Search screens with fixed data. It does not use `MuzikRoot` or the view model.
- Run `./gradlew :app:testDebugUnitTest --tests 'app.muzik.ui.*SearchMockups'`. Each PNG file in `app/build/outputs/search-mockups/` shows light and dark side by side.
- Copies for review are in `docs/mockups/search/`. The tests do not compare against them.
- `HomeMockups.kt` draws the Home loading skeletons next to the loaded page. Run `./gradlew :app:testDebugUnitTest --tests 'app.muzik.ui.HomeMockups'`. The PNG files go to `app/build/outputs/home-mockups/`, and copies for review are in `docs/mockups/home/`.
- `SuggestedMockups` (in `HomeMockups.kt`) draws the current Home "Suggested for you" section next to three proposals: grouped, featured, and reason chips. Run `./gradlew :app:testDebugUnitTest --tests 'app.muzik.ui.SuggestedMockups'`. The PNG files go to `app/build/outputs/suggested-mockups/`, and copies for review are in `docs/mockups/suggested/`.
- `NowPlayingMockups.kt` draws the real `TrackRow` as a filmstrip: the selection moves to another song, then playback pauses. Run `./gradlew :app:testDebugUnitTest --tests 'app.muzik.ui.NowPlayingMockups'`. The PNG file goes to `app/build/outputs/now-playing-mockups/`, and a copy for review is in `docs/mockups/now-playing/`. With `MUZIK_MOCKUP_VIDEO=1`, the test also writes one frame every 32 ms to `now_playing/`. Encode the frames with `ffmpeg -framerate 31.25 -i frame_%03d.png -pix_fmt yuv420p out.mp4`. Gradle can skip the test when only the variable changes, so add `--rerun`.
- `ArtistMockups.kt` draws the proposed Artist page: loaded, scrolled, loading, no photo, and the large-screen detail pane. Run `./gradlew :app:testDebugUnitTest --tests 'app.muzik.ui.*ArtistMockups'`. The PNG files go to `app/build/outputs/artist-mockups/`, and copies for review are in `docs/mockups/artist/`.
- `PageMockups.kt` draws proposals for the other pages: shared Play and Shuffle buttons, Album, Playlist, Liked songs, Downloads, the player with Shuffle and a song menu, the queue, swipe to queue, playlist editing, and the Following status in Library. Run `./gradlew :app:testDebugUnitTest --tests 'app.muzik.ui.PageMockups'`. The PNG files go to `app/build/outputs/page-mockups/`, and copies for review are in `docs/mockups/pages/`.

## Icons

- The app draws its own solid icon set in `res/drawable/ic_*.xml`. It uses no Material icon library. `ICONS.md` holds the rules and the build pipeline for new icons.
- `tools/readme-art.py` reads these drawables for the README feature cards. Run it again after an icon change.

## README images

- `uv run tools/readme-art.py` builds the SVG images in `assets/readme/light/` and `assets/readme/dark/`. Run it after a change to the texts in the script.
- The script writes text as outlines of Google Sans Flex with uharfbuzz 0.57.0. The first run downloads the font from google/fonts at a fixed commit to `build/readme-art/` and checks its SHA-256.
- Colors are the Material 3 baseline schemes, which the app shows without dynamic color. The banner uses the launcher background `#1C1917`.
- Do not add screenshots to the README.
- The script also writes `assets/og.svg`, the website's social preview image (1200 by 630). The script cannot write PNG files. Convert the SVG with `@resvg/resvg-js` 2.6.2 to `web/public/muzik-og.png`, and commit both files.

## Releases

- Pushing a tag `vX.Y.Z` (or `vX.Y.Z-alpha.N`) runs `.github/workflows/release.yml`. It checks that `versionName` in `app/build.gradle.kts` is `X.Y.Z` and that `CHANGELOG.md` has a `## X.Y.Z` section. It then runs tests and lint, builds `:app:assembleRelease`, and checks the certificate (SHA-256 `4583a987938443a2c93bbcd93dfbc766464d380c4de068fcb1ae68d6212018f9`). Finally it publishes `muzik-X.Y.Z.apk` and `SHA256SUMS.txt`. A `v0.*` tag or a tag with a suffix makes a pre-release. The changelog section becomes the release notes.
- Raise `versionCode` for every release. Android refuses an update with the same or a lower code.
- The release key is a PKCS12 keystore with the alias `muzik` and the subject `CN=Muzik`, valid until 2056. The repository secrets `MUZIK_KEYSTORE_BASE64`, `MUZIK_KEYSTORE_PASSWORD`, `MUZIK_KEY_ALIAS`, and `MUZIK_KEY_PASSWORD` hold it. The local copy and its password file are outside the repository, in `~/.config/muzik/`. Losing the key means users must uninstall before they can update.
- On 2026-11-26 all releases and tags from the old web app (v0.1.0 to v0.15.0) were deleted. The Android app starts again at `v0.1.0-alpha.1`.

## Architecture

- `data/YouTube.kt`: NewPipeExtractor wrapper. Search (songs, artists, albums, playlists), artist pages, collection tracks, and audio URL lookup. NewPipe returns no tabs for YouTube Music artist channels, so `YouTube.artist` searches by name and keeps items whose uploader channel ID matches. NewPipeExtractor uses the visionOS client and needs no PO token. Media requests must send `YouTube.mediaUserAgent`.
- `data/Music.kt`: Room entities and DAO. Tracks, likes, playlists, downloads, follows, the saved queue, and the play history. Exported schemas live in `app/schemas/`. A schema change needs a new database version, a migration, and a test in `DatabaseTest`. The debug source set adds `app/schemas/` to its assets, because Robolectric reads the debug assets and `MigrationTestHelper` loads schemas from there.
- Submitted searches keep up to 10 private entries in the `search` SharedPreferences file. Cloud backup excludes all preferences. Device transfer includes only databases. Library backup excludes search history.
- `data/Recommendations.kt`: Home "Your mixes" and "Suggested for you". `recommendationSeeds` takes the latest song and the best scored songs from plays and likes, one per artist, up to 4 (`MIX_TARGET`). Each seed is one mix built from its YouTube radio. `trackStats` scores each play by its own age as `1 / (1 + age / 14 days)` in SQL, because Android's SQLite has no `pow`. A skipped play counts as `-1` while "Learn from skips" is on. `recommend` adds up the rank of each song across the radios, adds a small bonus for artists you play, drops recent and mostly skipped songs, keeps 2 songs per artist, and keeps one new artist in every 5 picks when "Mix in new artists" is on. Each `Pick` keeps the mixes that suggested it, so the UI can show the reason. Home shows it as a chip under the artist, with the covers of the source mixes, or "New artist" in the tertiary color. A mix page shows a chip only for songs on 2 or more mixes. The view model fetches the radios in parallel, keeps up to 32 in memory, and fails only when every seed fails. Home keeps a loaded result for 1 hour, so mixes and suggestions do not change with each new song. Likes, hides, settings changes, and Try again still refresh at once. `historyLoaded` tells Home when Room has sent the play history, so Home does not flash the first-start screen.
- Skips and hiding: `SkipTracker` in `playback/Playback.kt` marks the latest play of a song as skipped when the listener moves to another queue item (Next, Previous, or a tap in the queue) after less than 30 seconds of playing time. Room version 5 adds `plays.skipped` and the `hidden` table. "Not interested" hides a song from suggestions and mixes. "Suggest less" ranks an artist lower. Library settings > Suggestions shows the hidden items and the switches. The switches live in the `recommendations` SharedPreferences file.
- `MixKey(seed)` opens a mix as a list-detail detail entry, so a large screen shows it next to Home.
- `data/LibraryBackup.kt`: Versioned JSON (version 2) for liked songs, playlists, follows, play history with skips, and hidden suggestions. Restore also reads version 1 files, which have no skips or hidden items. It matches plays by song and time. Library uses Android's document picker without storage permissions. Restore validates IDs, caps files at 4 MiB, and merges in one Room transaction. Downloads and the queue stay outside the backup.
- Edit playlist (`PlaylistEditor` in `ui/Screens.kt`) works on a draft: rename with the same name row and `NameDialog` as Import playlist, remove songs, and reorder by long-press drag or the Move up and Move down accessibility actions. Done saves the name and order in one Room transaction (`MusicDao.savePlaylist`); Cancel or Back drops the draft. Removed songs stay in the `tracks` table.
- `data/PlaylistImport.kt`: Validates YouTube and Spotify playlist URLs and reads CSV or Spotify's public embed data. Spotify and CSV songs go through YouTube Music song search for review. A local playlist keeps one copy of each song ID.
- `data/SongExport.kt`: Copies completed private downloads and writes M4A tags with JAudioTagger. Android 10 and later publish through MediaStore to `Music/Muzik`. Older versions use the system file picker.
- `controls/`: Glance 1.2.0 widget and Android Quick Settings tile. Both control the same Media3 session. The widget uses the same letterbox check as the app and center-crops artwork before scaling it to 192 pixels. It updates when the song or playback state changes.
- `data/Updates.kt` checks GitHub for new releases. The update dialog shows the release notes and download progress. Muzik verifies the APK before it opens the Android installer.
- `data/Lyrics.kt`: LRCLIB lookup and the LRC parser. Downloads save an `.lrc` file next to the audio.
- `playback/Playback.kt`: Media3 `MediaLibraryService`. Media items use `muzik://track/<videoId>`. `AudioResolver` turns that into a downloaded file or a fresh stream URL on the device. The service saves the queue to Room and the current index and position to the `playback` shared preferences. It records each play in the `plays` table. It restores the queue on start and leaves the player idle until the listener presses play. The sleep timer state is `MuzikApp.sleep`. The service runs it with `runSleepTimer` and ExoPlayer's `pauseAtEndOfMediaItems`. The library callback serves liked songs, playlists, and downloads to the app and trusted Android Auto clients.
- `MuzikApp` implements `Configuration.Provider`, and the manifest removes the default WorkManager initializer. WorkManager starts on first use.
- ListenBrainz scrobbling was removed after v0.7.0. On start, `MuzikApp` cancels the old `listenbrainz` work and deletes the `listenbrainz` preferences file that held the token. Room version 5 drops the `pending_listens` table.
- `download/Workers.kt`: WorkManager. `DownloadWorker` saves m4a audio in 4 MB ranges to `filesDir/downloads/<videoId>.m4a`. `SyncWorker` checks followed albums and playlists every 12 hours and downloads new tracks. For each followed item it writes `checking-<id>`, `checked-<id>`, and `added-<id>` to the `follow_status` SharedPreferences file; Library > Following reads them through `MuzikViewModel.followStatuses` and shows a new-song count, Up to date, or Checking. A `checking-` mark older than 10 minutes counts as stale. The first sync after Follow records 0 new songs, and Unfollow deletes the entries.
- `ui/Player.kt`: `PlayerSheet` is one overlay that grows from the mini player's slot in `MuzikRoot` to full screen. Drags, nested scrolls, and the `navigationevent` back handler drive its progress. It opens and closes on the theme's spatial spring. The mini player floats over the page; `LocalMiniPlayerInset` gives lists and forms the bottom space they need. The full player has no tabs at the top: a bottom row holds Shuffle, Lyrics, Queue, and Repeat. The song menu next to the heart holds Go to artist, Add to playlist, download actions, and the sleep timer. Shuffle reorders the songs after the current one with `replaceMediaItems` and keeps their old order in the view model, so the queue shows the real play order; turning it off restores that order with `restoreOrder`. ExoPlayer's own shuffle mode is not used. Playing a new list turns Shuffle off. The queue view groups Played, Now playing, and Up next. Long-press drag reorders only Up next; swipe left removes a song, and each row offers Move up, Move down, and Remove as accessibility actions. Clear removes only Up next. Switching between the player, lyrics, and queue uses `AnimatedContent` in a `SharedTransitionLayout`, and the cover and play button are shared elements. The play button shows a `LoadingIndicator` while the player buffers. Controls use the cover's `primary` color on its `primaryContainer` background. Lyrics fade out at the top and bottom edges. `WavySeekTrack` draws the seek line, and `PlayPauseGlyph` morphs the play and pause icon. While the player is open, the page behind it is hidden from TalkBack and keyboard focus.
- `ui/ArtworkColors.kt`: The player takes its colors from the cover. `WallpaperColors.fromBitmap` picks a seed color (API 27 and later; API 26 uses the average color), and CIELAB tones build the color roles. No color library is used.
- Swipe a `TrackRow` to the right to add the song to the queue. The row springs back, the phone gives a confirm haptic, and a snackbar names the song. Swipe backgrounds draw only while a swipe is in progress, so they do not tint the anti-aliased row corners.
- The playing song row in a list (`TrackRow`) animates with the theme springs. Its highlight grows inward from the row edges, so the cover and text do not move. While the song plays, `PlayingBars` shows 3 moving bars on a scrim over the cover. When playback pauses, the bars spring down to dots. Lists pass `paused = !player.playing` with the current song ID. They do not pass the whole `PlayerState`, so rows do not recompose at each position update.
- Page layout: Album, Playlist, Liked songs, Downloads, Mix, and Artist pages have no title in the top bar. `PageHeader` centers the cover, title, and details, and `PlayButtons` draws equal-width Play and Shuffle buttons with one optional `PlayExtra` icon button. Album rows show track numbers. Liked songs and Downloads sort in memory by Recently added, Title, or Artist; the choice is not saved. Downloads shows the space its files use and can remove all downloads after a confirmation.
- Menus are bottom sheets. `ActionSheet` in `ui/Components.kt` takes a header and a list of `SheetAction`s, and puts destructive actions last, after a divider, in the error color. Song rows, playlists, Library settings (Suggestions, Backup and restore), and the sleep timer use it.
- `ui/`: Compose Material 3 Expressive. Navigation 3 with a list-detail scene strategy, and `NavigationSuiteScaffold`. On phones it sets `NavigationSuiteType.None` and `MuzikRoot` draws `FloatingNavBar`, a `HorizontalFloatingToolbar` whose selected tab shows its label. Larger screens keep the rail. `LocalMiniPlayerInset` includes the toolbar space. `MuzikTheme` in `MainActivity.kt` sets the Allo variable font (`res/font/allo.ttf`, Allo 1.1.1 from https://allo.joshpuckett.me/). Display and headline styles use optical size 32, other styles use 14. Its OFL license ships in `assets/licenses/Allo-OFL.txt`. Allo has no Cyrillic, Greek, or CJK glyphs; Android falls back to the system font for them.

## Rules

- Only validated YouTube IDs (`VIDEO_ID`, `LIST_ID`, `CHANNEL_ID` in `Music.kt`) reach file paths, URLs, or the player.
- LRCLIB gets the `Muzik/<version> ( https://github.com/kacigaya/muzik )` User-Agent. YouTube requests use a generic browser User-Agent. Send no personal data.
- GitHub update requests send only the generic `Muzik/<version>` User-Agent.
- Downloads are private to the app. Other apps cannot read them, and uninstalling Muzik deletes them.
- The app is GPL-3.0 because it ships NewPipeExtractor.
- `data/YouTube.kt` `artworkCandidates` requests Google artwork at 226, 544, or 1200 pixels and offers smaller fallbacks. Supported hosts include `yt3.googleusercontent.com`, `lh3.googleusercontent.com`, and `yt3.ggpht.com`. Radio reuses square covers cached for up to 512 video IDs. Other radio tracks use YouTube video frames.
- Tapping the artist in the full player calls `MuzikViewModel.artistOf`. It searches YouTube Music artists by name, then by the first credited name, then without suffixes such as " - Topic" or "VEVO", and caches up to 64 results in memory.
- For a square display, center-crop widescreen frames. Before that, `trimBands` removes solid bands (up to a quarter of the height on each side) from YouTube video frames, such as the white strips some lyric videos put in their thumbnails. `artworkCrop` describes the usual letterbox on unsigned `sddefault.jpg` and `hqdefault.jpg`. Apply its bounds before the center square when the downloaded frame has that padding. Older 4:3 frames can fill the image. Some videos return 404 for the larger variants, so Media3 and the widget use the reliable `hqdefault.jpg` for signed video frames. The widget gets its URL from Media3 when the player reports a track.
- Search suggestions show matching history first. NewPipe's `YoutubeSuggestionExtractor` adds remote suggestions after a 250 ms pause in typing.
- Search uses a Material `Surface` around its input field so both the Search tab and the field can open the Android keyboard. The Material `SearchBar` overload that takes a `SearchBarState` blocks platform text input.
- Search is one screen without a full-screen search view. With an empty field, `SearchBrowse` shows recent searches, `playedArtists` (play history grouped by the artist name, because tracks have no artist IDs), and fixed mood and genre terms. NewPipe cannot read the YouTube Music mood pages. While you type, `typedMatches` uses `searchLibrary` (likes, playlists, and finished downloads). `Track.matches` filters in Kotlin, because SQLite `lower()` changes only ASCII letters. After a failed search, `downloadMatches` follows the finished downloads that match the query. While the field has focus and text, `TypedSuggestions` replaces the page below the field. One `NavigationBackHandler` in `SearchScreen` clears the field focus, then resets the filter, then clears the results; its progress scales the results.
- View-model load failures write a warning under the `MuzikLoad` Logcat tag. The warning includes the exception class and allows only known fixed messages so it cannot expose private search terms or URLs.
- The redroid device has a release-signed `app.muzik`. A debug APK cannot replace it without an uninstall, which deletes its test data. For a live check, build `:app:assembleRelease` with the local key (`MUZIK_KEYSTORE=~/.config/muzik/muzik-release.p12`, alias `muzik`, the password file for both passwords) and run `adb install -r`.
- On Android 15 redroid, `adb shell dumpsys input_method` reports `mInputShown=true` when the keyboard opens. Check it after tapping the Search tab and after closing and reopening the search field.
- Release builds use R8. NewPipeExtractor reads protobuf-lite fields by reflection, so `proguard-rules.pro` keeps the fields of every `GeneratedMessageLite` subclass. Without it, album pages fail only in release builds. `proguard-rules.pro` also keeps every NewPipeExtractor class, because R8 made the radio mixes come back empty without an error. Debug builds and unit tests do not run R8, so check album pages and Home mixes on a release build.
- Live checks on this host: the redroid devices (`adb devices`) share the server's IP address, which YouTube blocks. Search and album pages work there, but playback and downloads fail with "Sign in to confirm that you're not a bot". Test playback on a real phone.
