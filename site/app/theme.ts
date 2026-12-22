export type Rgb = readonly [number, number, number];
export type Scheme = {
  primary: Rgb;
  onPrimary: Rgb;
  container: Rgb;
  onContainer: Rgb;
  secondary: Rgb;
  onSecondary: Rgb;
  tertiary: Rgb;
  onTertiary: Rgb;
  skip: Rgb;
};
export type Track = { title: string; artist: string; dur: number; seed: Rgb; art: string };

const clamp = (v: number, lo: number, hi: number) => Math.min(hi, Math.max(lo, v));
const lin = (c: number) => ((c /= 255) <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4);
const gam = (c: number) => Math.round(255 * clamp(c <= 0.0031308 ? 12.92 * c : 1.055 * c ** (1 / 2.4) - 0.055, 0, 1));
const labF = (t: number) => (t > 0.008856 ? Math.cbrt(t) : 7.787 * t + 16 / 116);
const labG = (t: number) => (t ** 3 > 0.008856 ? t ** 3 : (t - 16 / 116) / 7.787);

function toLab(rgb: Rgb): Rgb {
  const [r, g, b] = rgb.map(lin);
  const x = labF((0.4124 * r + 0.3576 * g + 0.1805 * b) / 0.95047);
  const y = labF(0.2126 * r + 0.7152 * g + 0.0722 * b);
  const z = labF((0.0193 * r + 0.1192 * g + 0.9505 * b) / 1.08883);
  return [116 * y - 16, 500 * (x - y), 200 * (y - z)];
}

function fromLab(l: number, a: number, b: number): Rgb {
  const fy = (l + 16) / 116;
  const x = labG(fy + a / 500) * 0.95047;
  const y = labG(fy);
  const z = labG(fy - b / 200) * 1.08883;
  return [
    gam(3.2406 * x - 1.5372 * y - 0.4986 * z),
    gam(-0.9689 * x + 1.8758 * y + 0.0415 * z),
    gam(0.0557 * x - 0.204 * y + 1.057 * z),
  ];
}

export function tone(seed: Rgb, lightness: number, maxChroma: number, turn = 0): Rgb {
  const [, a0, b0] = toLab(seed);
  const r = (turn * Math.PI) / 180;
  const a = a0 * Math.cos(r) - b0 * Math.sin(r);
  const b = a0 * Math.sin(r) + b0 * Math.cos(r);
  const chroma = Math.hypot(a, b);
  const scale = chroma > maxChroma ? maxChroma / chroma : 1;
  return fromLab(lightness, a * scale, b * scale);
}

// The CIELAB tones of the app's artworkScheme (ui/ArtworkColors.kt). The secondary containers
// are the seed hue with less chroma, and the tertiary containers turn the hue by 60 degrees.
export function scheme(seed: Rgb, dark: boolean): Scheme {
  return dark
    ? {
        primary: tone(seed, 82, 48),
        onPrimary: tone(seed, 18, 40),
        container: tone(seed, 26, 36),
        onContainer: tone(seed, 94, 12),
        secondary: tone(seed, 30, 12),
        onSecondary: tone(seed, 92, 10),
        tertiary: tone(seed, 30, 24, 60),
        onTertiary: tone(seed, 92, 12, 60),
        skip: tone(seed, 26, 36),
      }
    : {
        primary: tone(seed, 38, 48),
        onPrimary: [255, 255, 255],
        container: tone(seed, 90, 24),
        onContainer: tone(seed, 12, 24),
        secondary: tone(seed, 90, 12),
        onSecondary: tone(seed, 12, 16),
        tertiary: tone(seed, 90, 24, 60),
        onTertiary: tone(seed, 12, 24, 60),
        skip: tone(seed, 80, 20),
      };
}

export const css = (c: Rgb) => `rgb(${c.join(" ")})`;

export function contrast(a: Rgb, b: Rgb): number {
  const lum = (c: Rgb) => 0.2126 * lin(c[0]) + 0.7152 * lin(c[1]) + 0.0722 * lin(c[2]);
  const [hi, lo] = [lum(a), lum(b)].sort((x, y) => y - x);
  return (hi + 0.05) / (lo + 0.05);
}

const SONGS: [string, string, number, Rgb][] = [
  ["Seventeen Windows", "Okan Bell", 243, [124, 58, 237]],
  ["Low Tide Radio", "The Harbor Lights", 187, [14, 116, 144]],
  ["Paper Lanterns", "Mira Solène", 214, [194, 65, 12]],
  ["Glass Orchard", "Nova Ferrand", 201, [190, 24, 93]],
  ["Night Bus Home", "Tall Pines", 226, [77, 124, 15]],
];

export const TRACKS: Track[] = SONGS.map(([title, artist, dur, seed], i) => {
  const hi = css(tone(seed, 80, 60));
  const mid = css(tone(seed, 50, 70));
  const lo = css(tone(seed, 22, 44));
  const art = `radial-gradient(circle at ${26 + i * 11}% ${30 + i * 8}%, ${hi} 0 17%, transparent 17.6%), conic-gradient(from ${i * 67}deg at 66% 70%, ${lo}, ${mid}, ${hi}, ${lo})`;
  return { title, artist, dur, seed, art };
});

export function songVars(seed: Rgb, dark: boolean): Record<string, string> {
  const s = scheme(seed, dark);
  const d = scheme(seed, true);
  return {
    "--sp": css(s.primary),
    "--sop": css(s.onPrimary),
    "--spc": css(s.container),
    "--sopc": css(s.onContainer),
    "--ssc": css(s.secondary),
    "--sosc": css(s.onSecondary),
    "--stc": css(s.tertiary),
    "--sotc": css(s.onTertiary),
    "--skip": css(s.skip),
    "--dp": css(d.primary),
    "--dop": css(d.onPrimary),
    "--dpc": css(d.container),
    "--dopc": css(d.onContainer),
  };
}

// A damped spring sampled into a CSS linear() curve, with its settle time.
export function spring(damping: number, stiffness: number): [string, number] {
  const w = Math.sqrt(stiffness);
  const wd = w * Math.sqrt(Math.max(1e-6, 1 - damping * damping));
  const x = (t: number) =>
    damping < 1
      ? 1 - Math.exp(-damping * w * t) * (Math.cos(wd * t) + ((damping * w) / wd) * Math.sin(wd * t))
      : 1 - Math.exp(-w * t) * (1 + w * t);
  let end = 0.02;
  for (let t = 0; t < 3; t += 0.004) if (Math.abs(1 - x(t)) > 0.002) end = t + 0.004;
  const pts = Array.from({ length: 41 }, (_, i) => x((end * i) / 40).toFixed(4));
  pts[40] = "1";
  return [`linear(${pts.join(", ")})`, Math.round(end * 1000)];
}

// MotionScheme.expressive(): fast spatial, default spatial, default effects.
const SPRINGS: [string, number, number][] = [
  ["fs", 0.6, 800],
  ["ds", 0.8, 380],
  ["de", 1, 1600],
];

const block = (vars: Record<string, string>) =>
  Object.entries(vars)
    .map(([k, v]) => `${k}: ${v};`)
    .join(" ");

export function rootStyle(): string {
  const motion: Record<string, string> = {};
  for (const [k, d, s] of SPRINGS) {
    const [curve, ms] = spring(d, s);
    motion[`--${k}`] = curve;
    motion[`--${k}-ms`] = `${ms}ms`;
  }
  const seed = TRACKS[0].seed;
  return `:root { ${block(motion)} ${block(songVars(seed, false))} } @media (prefers-color-scheme: dark) { :root { ${block(songVars(seed, true))} } }`;
}
