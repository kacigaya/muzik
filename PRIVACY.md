# Privacy

Muzik has no server, no account, no analytics, no crash reporting, and no ads. Your phone talks to the services below directly, so they see your IP address.

## Data sent

| Service | When | Data sent |
|---|---|---|
| YouTube and YouTube Music | Search, the typing preview and suggestions, artist, album, and playlist pages, Home mixes, playback, downloads, cover images, playlist import. A background check of followed albums and playlists every 12 hours. | The search text, and the typed text for the preview and suggestions. The IDs of the songs, albums, and playlists that you open, play, download, or follow, and the names of the artists that you open. Song titles and artists from a Spotify or CSV import that you start. A generic browser or player User-Agent, or OkHttp's default `okhttp/<version>` for cover images. |
| Spotify (`open.spotify.com`) | Import of a public Spotify playlist | The playlist ID from the link that you enter, with a generic browser User-Agent. |
| LRCLIB (`lrclib.net`) | Lyrics, when you open them or download a song | The title, artist, album, and duration of the song, and the User-Agent `Muzik/<version> ( https://github.com/kacigaya/muzik )`. |
| GitHub (`api.github.com`, `github.com`, `objects.githubusercontent.com`, `release-assets.githubusercontent.com`) | Update check when the app starts, at most once in 24 hours after a successful check (after a failed check, at the next start), or when you tap Check in Settings or Check for updates in About. Update download when you accept it. | The User-Agent `Muzik/<version>`. |

All these requests use HTTPS. Muzik has no account, and its code adds no device or advertising identifier to a request.

## Data stored on the phone

- A database with songs, likes, playlists, follows, downloads, the saved queue, the play history with skips, and hidden suggestions. For each play, it keeps where you started the song, such as Search or a mix. It keeps which songs Home suggested, and deletes entries older than 90 days when Home shows new ones.
- Settings for the theme, playback, suggestions, lyric timing, the update check, the follow check status, and up to 10 recent searches.
- Downloaded songs and their lyrics in the app's private storage. Other apps cannot read them, and uninstalling Muzik deletes them.
- Streamed audio in a cache of up to 256 MB, and a downloaded update file until you restart the app.
- Cover images in the image disk cache.

## Data that leaves the phone in other ways

- **Android backup**: cloud backup is off for all app data. On Android 12 and later, a device-to-device transfer copies the database, but not downloads or settings.
- **Library backup**: when you save a backup in Settings, Muzik writes a JSON file to the place you pick. It holds liked songs, playlists, follows, the play history with skips and where each play started, and hidden suggestions. It does not hold downloads, the queue, recent searches, or the list of songs Home suggested.
- **Song export**: when you export a downloaded song, Muzik writes a tagged copy to `Music/Muzik` on Android 10 and later, or to the place you pick on older versions. Other apps can read that copy.
- **Media controls**: the notification, the system media controls, the home-screen widget, the Quick Settings tile, and Android Auto show the current song. Any app on the phone can connect to the media session, read the current song and queue, with where you started each song, and control playback. Only Muzik and Android Auto can browse your library.
