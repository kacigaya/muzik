import type { ReactNode } from "react";
import { DownloadCard, DownloadIcon } from "./download";
import { Icon } from "./icons";
import { Covers, Deck, Phone, SongColors } from "./player";
import { Reveal } from "./reveal";
import { REPO, latestDownloads, type Downloads } from "./release";
import { rootStyle } from "./theme";

const base = process.env.BASE_PATH;
const repoUrl = `https://github.com/${REPO}`;
const fileUrl = (path: string) => `${repoUrl}/blob/main/${path}`;

const iconProps = {
  viewBox: "0 0 24 24",
  fill: "none",
  stroke: "currentColor",
  strokeWidth: 2,
  strokeLinecap: "round",
  strokeLinejoin: "round",
} as const;

const FEATURES: { name: string; text: string; accent: string; icon: ReactNode }[] = [
  {
    name: "Search and stream",
    text: "Find songs, artists, albums, and playlists on YouTube Music, and open artist pages with their releases.",
    accent: "a1",
    icon: (
      <svg {...iconProps} aria-hidden="true" focusable="false">
        <circle cx="7" cy="18" r="3.5" />
        <path d="M10.5 18V5l8.5 3.2" />
      </svg>
    ),
  },
  {
    name: "Play in the background",
    text: "Lock-screen and Bluetooth controls. Reorder the queue, play next, repeat, and set a sleep timer. The queue survives restarts.",
    accent: "a2",
    icon: (
      <svg {...iconProps} aria-hidden="true" focusable="false">
        <circle cx="12" cy="12" r="8.5" />
        <path d="M10 8.8v6.4l5.4-3.2z" />
      </svg>
    ),
  },
  {
    name: "Download for offline",
    text: "Songs, albums, and playlists stay in the app's private storage. Export a song as a tagged M4A for other music apps.",
    accent: "a3",
    icon: (
      <svg {...iconProps} aria-hidden="true" focusable="false">
        <path d="M12 4v10" />
        <path d="m8 10.5 4 4 4-4" />
        <path d="M5 19h14" />
      </svg>
    ),
  },
  {
    name: "Likes and playlists",
    text: "Build your library on the phone. Back it up to a JSON file and restore it on another device, or import a YouTube, Spotify, or CSV playlist.",
    accent: "a1",
    icon: (
      <svg {...iconProps} aria-hidden="true" focusable="false">
        <path d="M12 20.5C7 16.5 3.5 13 3.5 9.5 3.5 7 5.5 5 8 5c1.7 0 3.2 1 4 2.5C12.8 6 14.3 5 16 5c2.5 0 4.5 2 4.5 4.5 0 3.5-3.5 7-8.5 11Z" />
      </svg>
    ),
  },
  {
    name: "Follow new releases",
    text: "Follow an album, playlist, or artist. Muzik checks it every 12 hours and downloads new tracks for you.",
    accent: "a2",
    icon: (
      <svg {...iconProps} aria-hidden="true" focusable="false">
        <path d="M20 12a8 8 0 1 1-2.3-5.6" />
        <path d="M20 3v4h-4" />
      </svg>
    ),
  },
  {
    name: "Synced lyrics",
    text: "Lyrics from LRCLIB, synced to the song. Tap a line to jump to it, and nudge lines that drift out of sync.",
    accent: "a3",
    icon: (
      <svg {...iconProps} aria-hidden="true" focusable="false">
        <rect x="3.5" y="5.5" width="17" height="13" rx="3.5" />
        <path d="M7.5 10h9" />
        <path d="M7.5 13h6" />
      </svg>
    ),
  },
];

const SCREENS = [
  { file: "home_mixes", name: "Home", text: "Mixes and suggestions from what you play.", alt: "Home with two mixes and a list of suggested songs" },
  { file: "search_results", name: "Search", text: "Songs, albums, artists, and playlists.", alt: "Search results with a top result, songs, and albums" },
  { file: "artist", name: "Artist", text: "Top songs, releases, and a Follow button.", alt: "Artist page with a photo, Play and Shuffle buttons, and top songs" },
  { file: "lyrics", name: "Lyrics", text: "The current line fills as the song plays.", alt: "Synced lyrics with the current line highlighted" },
  { file: "queue", name: "Queue", text: "Reorder songs, or let Autoplay go on.", alt: "Queue with upcoming songs and the Autoplay switch turned on" },
  { file: "library", name: "Library", text: "Likes, downloads, playlists, and follows.", alt: "Library with liked songs, downloads, a playlist, and followed music" },
];

const SERVICES = [
  {
    name: "YouTube",
    href: "https://www.youtube.com/",
    use: "Search, artist, album, and playlist pages, audio streams, downloads, cover images, playlist import",
    sent: "Search text, the IDs of the songs, albums, playlists, and artists you open, play, download, or follow, and titles and artists from an import you start",
  },
  {
    name: "Spotify",
    href: "https://open.spotify.com/",
    use: "Public playlist import",
    sent: "The playlist ID from the link you enter",
  },
  {
    name: "LRCLIB",
    href: "https://lrclib.net/",
    use: "Synced lyrics",
    sent: "The title, artist, album, and duration of the song",
  },
  {
    name: "GitHub",
    href: `${repoUrl}/releases`,
    use: "Update checks and APK downloads",
    sent: "A generic User-Agent with the app version",
  },
];

const SQUIGGLE = "M0 6" + Array.from({ length: 25 }, (_, k) => `Q${k * 8 + 4} ${k % 2 ? 11 : 1} ${(k + 1) * 8} 6`).join("");

function fallbackDownloads(): Downloads {
  return {
    tag: "",
    notesUrl: `${repoUrl}/releases`,
    publishedAt: null,
    prerelease: false,
    apk: { url: `${repoUrl}/releases/latest`, size: 0 },
  };
}

export default async function Home() {
  const d = await latestDownloads(process.env.GITHUB_TOKEN).catch(fallbackDownloads);
  return (
    <>
      <style>{rootStyle()}</style>
      <SongColors />
      <Reveal />

      <header className="top">
        <div className="bar">
          <a className="brand" href={`${base}/`}>
            <img src={`${base}/logo.svg`} alt="" width={40} height={40} />
            Muzik
          </a>
          <a className="nav-cta nav-icon" href={repoUrl} aria-label="Source code on GitHub" title="Source code on GitHub">
            <Icon name="github" />
          </a>
          <a className="button nav-dl" href="#download">
            <DownloadIcon />
            <span className="label">Download</span>
          </a>
        </div>
      </header>

      <main>
        <section className="hero" aria-labelledby="title">
          <div className="panel hero-in">
            <div className="hero-text rv">
              <h1 id="title">
                <span className="hl">
                  Open-source
                  <svg className="squiggle" viewBox="0 0 200 12" preserveAspectRatio="none" aria-hidden="true" focusable="false">
                    <path d={SQUIGGLE} />
                  </svg>
                </span>{" "}
                music for Android.
              </h1>
              <p className="lead">
                Muzik searches, streams, and downloads YouTube Music on your phone. Likes, playlists, downloads, and play
                history stay on your device. No ads, no analytics.
              </p>

              <DownloadCard initial={d} />
            </div>
            <Phone />
          </div>
        </section>

        <section className="covers" aria-labelledby="covers-title">
          <div className="panel rv">
            <h2 id="covers-title">Every song in its own colors.</h2>
            <p>The player takes its colors from the cover art. Pick a cover.</p>
            <Covers />
          </div>
        </section>

        <section className="feel" aria-labelledby="feel-title">
          <div className="panel rv">
            <div>
              <h2 id="feel-title">Buttons that push back.</h2>
              <p>
                Press a button and it grows while its neighbours make room. Play turns square while a song plays, the
                seek line waves, and the heart bursts when you like a song. With haptics on, each tap gives a short buzz.
              </p>
            </div>
            <Deck />
          </div>
        </section>

        <section className="shots" aria-labelledby="shots-title">
          <div className="panel rv">
            <h2 id="shots-title">See the app.</h2>
            <div className="strip" role="region" aria-labelledby="shots-title" tabIndex={0}>
              {SCREENS.map((s) => (
                <figure key={s.file}>
                  <picture>
                    <source srcSet={`${base}/screens/${s.file}_dark.webp`} media="(prefers-color-scheme: dark)" />
                    <img src={`${base}/screens/${s.file}_light.webp`} alt={s.alt} width={600} height={1301} loading="lazy" />
                  </picture>
                  <figcaption>
                    <b>{s.name}</b>
                    {s.text}
                  </figcaption>
                </figure>
              ))}
            </div>
          </div>
        </section>

        <section className="features" aria-labelledby="features-title">
          <div className="head rv">
            <h2 id="features-title">What it does</h2>
          </div>
          <dl className="grid">
            {FEATURES.map((f) => (
              <div key={f.name} className={`card rv ${f.accent}`}>
                <span className="ico" aria-hidden="true">
                  {f.icon}
                </span>
                <dt>{f.name}</dt>
                <dd>{f.text}</dd>
              </div>
            ))}
          </dl>
          <p className="aside rv">
            Works on phones, tablets, and foldables, in light and dark themes with Material You colors on Android 12 and
            later.
          </p>
        </section>

        <section className="privacy" aria-labelledby="privacy-title">
          <div className="privacy-inner">
            <div className="head rv">
              <h2 id="privacy-title">What leaves your phone</h2>
            </div>
            <p className="rv">
              Likes, playlists, follows, downloads, and play history stay on your device. Muzik has no server: your
              phone talks to YouTube directly, so YouTube sees your own IP address, as it does in its own app. The app
              sends requests to four services only:
            </p>
            <div className="table-wrap rv">
              <table>
                <thead>
                  <tr>
                    <th scope="col">Service</th>
                    <th scope="col">Use</th>
                    <th scope="col">Data sent</th>
                  </tr>
                </thead>
                <tbody>
                  {SERVICES.map((s) => (
                    <tr key={s.name}>
                      <th scope="row">
                        <a href={s.href}>{s.name}</a>
                      </th>
                      <td data-label="Use">{s.use}</td>
                      <td data-label="Data sent">{s.sent}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <p className="rv">
              Read the <a href={`${repoUrl}/blob/main/README.md#privacy`}>privacy section of the README</a> for backup,
              import, and data deletion.
            </p>
          </div>
        </section>

        <section className="install" aria-labelledby="install-title">
          <div className="head rv">
            <h2 id="install-title">Install</h2>
          </div>
          <ol className="steps">
            <li className="rv">
              <span>
                On your Android phone, select <a href="#download">Download APK</a>.
              </span>
            </li>
            <li className="rv">
              <span>Open the file. If Android asks, allow installs from your browser or file manager.</span>
            </li>
            <li className="rv">
              <span>Open Muzik. No account needed. If playback fails with a bot check, try another network.</span>
            </li>
          </ol>
          <div className="panel press-play rv">
            <h2>Start listening.</h2>
            <div className="row">
              <a className="button" href={d.apk.url}>
                <DownloadIcon />
                Download APK
              </a>
              <a className="button alt" href={repoUrl}>
                <Icon name="github" />
                Source code
              </a>
            </div>
          </div>
        </section>
      </main>

      <footer>
        <div className="cols">
          <div>
            <p>
              Muzik is free software under the <a href={fileUrl("LICENSE")}>GNU GPL, version 3 or later</a>.
            </p>
            <p className="credits">
              YouTube search, pages, and streams:{" "}
              <a href="https://github.com/TeamNewPipe/NewPipeExtractor">NewPipeExtractor</a>. Lyrics:{" "}
              <a href="https://lrclib.net">LRCLIB</a>. Typeface: Google Sans Flex,{" "}
              <a href="https://github.com/google/fonts/tree/main/ofl/googlesansflex">SIL Open Font License 1.1</a>.
            </p>
          </div>
          <ul className="links">
            <li>
              <a href={repoUrl}>Source code</a>
            </li>
            <li>
              <a href={fileUrl("CHANGELOG.md")}>Changelog</a>
            </li>
            <li>
              <a href={fileUrl("ROADMAP.md")}>Roadmap</a>
            </li>
            <li>
              <a href={`${repoUrl}/releases`}>All releases</a>
            </li>
          </ul>
        </div>
      </footer>
    </>
  );
}
