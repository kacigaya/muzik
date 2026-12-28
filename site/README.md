# Muzik website

The Next.js site published at <https://kacigaya.github.io/muzik/>. It is a single-page
static export built with npm and deployed to GitHub Pages.

## Local development

```bash
cd site
npm install
npm run dev
```

Open <http://localhost:3000>. The local server uses no base path by default.

## Project layout

- `app/` holds the single page, its components, the global CSS, and the GitHub release lookup.
- `app/globals.css` defines the Material 3 baseline tokens as CSS custom properties, light and dark.
- `app/release.ts` turns the GitHub releases API into the download card data. The card refetches on the client.
- `public/` holds files copied into the static export: the social card, the font of the live demo phone (`phone/`), `.nojekyll`, and the generated logo and demo page.

## Checks and static export

Run the same checks GitHub Actions runs:

```bash
npm ci
npm test
npm run typecheck
NEXT_PUBLIC_BASE_PATH=/muzik npm run build
```

The build writes the static site to `out/`. Set `NEXT_PUBLIC_BASE_PATH` when serving the
export below a subpath. GitHub Pages uses `/muzik`; a root-hosted deployment can leave it
unset.

`public/muzik-og.png` is the 1200x630 social card. `public/logo.svg` is generated from
`assets/logo.svg` by the `predev`/`prebuild` scripts and is gitignored. The same scripts copy
`docs/mockups/depth/index.html` to `public/phone/index.html`, the live demo phone.

## Deployment

The [Pages workflow](../.github/workflows/pages.yml) builds and deploys the site after a
push to `main` that changes the site or its build inputs, after a successful release, or when
started manually. Repository Pages settings must use GitHub Actions
as the source. Do not commit `out/`, `.next/`, or `public/logo.svg`; they are generated
and ignored.
