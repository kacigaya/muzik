# Muzik website

Single-page Next.js 16 static export (`output: "export"`) in `app/`. It uses the Material 3
baseline color scheme as CSS custom properties in `app/globals.css` — the same scheme the
app shows without dynamic color — with the Google Sans Flex variable font bundled in
`app/fonts/`. `app/release.ts` reads the GitHub releases API at build time and
`app/release.test.ts` tests it with `node --test`. `public/logo.svg` is generated from
`assets/logo.svg` by the `predev`/`prebuild` scripts.

The page follows `docs/mockups/site/index.html` with every switch on. `app/theme.ts` holds the
`MotionScheme.expressive()` springs as CSS `linear()` curves, the app's CIELAB `artworkScheme` tones,
and the five demo songs; `rootStyle()` writes the springs and the first song's colors into a `<style>`
on the page, so nothing changes color after load. `app/theme.test.ts` checks 4.5:1 contrast for every
song and both themes. `app/player.tsx` is the one client player: a module store shared by the Pixel
phone in the hero (`Phone`), the cover carousel (`Covers`), and the large controls (`Deck`).
`SongColors` writes the playing song's colors to the root element, and `globals.css` maps the accent roles (`primary`, and the primary, secondary, and tertiary containers with their `on-` colors) to them, so every accent on the page follows the song; the neutral surface and text roles stay baseline. `scheme()` builds the secondary containers from the seed hue with less chroma and the tertiary containers from the hue turned 60 degrees. `Phone` copies the app's full player at 282px for 411dp:
the card cover grows to the screen edges while a song plays, and `--skip` holds the app's Previous and
Next color. The More button and the bottom row are decoration. The seek lines draw outside React
at about 30 fps, like the app, and the frame loop stops when playback stops. `app/icons.tsx` copies
the path data of the app's `ic_*.xml` drawables, plus the GitHub mark from Primer Octicons
(`mark-github-24.svg`) for the top bar; regenerate it after an icon change. Buttons show
hover as an 8% state layer and change shape only on press; round corners use half the button
height in px, never `9999px`, so the press morph is visible over its whole duration.

The "Try the app here" section is the depth mockup itself, `docs/mockups/depth/index.html`, in an
iframe. The `predev`/`prebuild` scripts copy it to `public/phone/index.html`, which is gitignored:
edit the mockup, not the copy. `#embed` hides its panel, follows the system theme, and stops its
frames while the phone is off screen. `app/demo.tsx` scales the 411 by 860 page to the frame and
lists the screens. It sends `{ show: <screen> }` with `postMessage`; the phone answers with
`{ screen: <screen> }` after each change, so the buttons follow taps in the phone. A new screen needs
an entry in `SCREENS` and in the mockup's `Show()`. `public/phone/allo.woff2` is a Basic Latin subset
of the app font, because the site does not ship the full font. Build it from the repository root:

```sh
uv run --with fonttools --with brotli pyftsubset app/src/main/res/font/allo_variable.ttf \
  --unicodes=U+0020-007E,U+00B7 --layout-features='*' --name-IDs='*' --flavor=woff2 \
  --output-file=site/public/phone/allo.woff2
```

<!-- BEGIN:nextjs-agent-rules -->

# This is NOT the Next.js you know

This version has breaking changes — APIs, conventions, and file structure may all differ from your training data. Read the relevant guide in `node_modules/next/dist/docs/` (resolved from this file's directory; in monorepos the `next` package may not be visible from the repo root) before writing any code. Heed deprecation notices.

This block is written and re-added by `next dev` — verify at `node_modules/next/dist/server/lib/generate-agent-files.js`. Removing it from a diff only re-creates the uncommitted change; committing it with your work keeps the tree clean.

<!-- END:nextjs-agent-rules -->
