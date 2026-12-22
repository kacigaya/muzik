"use client";

import { useEffect, useRef, useState, useSyncExternalStore, type CSSProperties, type KeyboardEvent } from "react";
import { Icon } from "./icons";
import { TRACKS, songVars } from "./theme";

type Song = { i: number; playing: boolean; liked: ReadonlySet<number>; dir: number; turn: number };

let song: Song = { i: 0, playing: false, liked: new Set([1]), dir: 0, turn: 0 };
const listeners = new Set<() => void>();
const subscribe = (l: () => void) => {
  listeners.add(l);
  return () => {
    listeners.delete(l);
  };
};
const read = () => song;
const useSong = () => useSyncExternalStore(subscribe, read, read);

const clock = { pos: 41, amp: 0, phase: 0 };
const painters = new Set<() => void>();
let raf = 0;
let last = 0;

function update(next: Partial<Song>) {
  song = { ...song, ...next };
  listeners.forEach((l) => l());
  loop();
}

const buzz = (ms: number) => navigator.vibrate?.(ms);
const reduced = () => matchMedia("(prefers-reduced-motion: reduce)").matches;
const time = (s: number) => `${Math.floor(s / 60)}:${String(Math.floor(s % 60)).padStart(2, "0")}`;

function go(i: number, dir: number) {
  clock.pos = 0;
  update({ i: (i + TRACKS.length) % TRACKS.length, dir, turn: song.turn + 1 });
}

const actions = {
  play() {
    buzz(song.playing ? 8 : 12);
    update({ playing: !song.playing });
  },
  next() {
    buzz(6);
    go(song.i + 1, 1);
  },
  previous() {
    buzz(6);
    if (clock.pos > 3) {
      clock.pos = 0;
      painters.forEach((p) => p());
    } else go(song.i - 1, -1);
  },
  like() {
    const liked = new Set(song.liked);
    if (liked.has(song.i)) liked.delete(song.i);
    else liked.add(song.i);
    buzz(liked.has(song.i) ? 14 : 8);
    update({ liked });
  },
  pick(i: number) {
    buzz(8);
    if (i !== song.i) go(i, i > song.i ? 1 : -1);
    if (!song.playing) update({ playing: true });
  },
};

// The app's frame clock waits 25 ms between frames (ANIMATION_FRAME_MS in ui/Player.kt).
function frame(now: number) {
  if (painters.size === 0) {
    raf = 0;
    return;
  }
  if (now - last < 25) {
    raf = requestAnimationFrame(frame);
    return;
  }
  const dt = Math.min(0.1, (now - last) / 1000);
  last = now;
  const target = song.playing ? 1 : 0;
  const still = reduced();
  clock.amp += (target - clock.amp) * Math.min(1, dt * (still ? 100 : 8));
  if (!still) clock.phase += (dt * 2 * Math.PI) / 1.8;
  if (song.playing) {
    clock.pos += dt;
    if (clock.pos >= TRACKS[song.i].dur) go(song.i + 1, 1);
  }
  painters.forEach((p) => p());
  raf = song.playing || Math.abs(clock.amp - target) > 0.01 ? requestAnimationFrame(frame) : 0;
}

function loop() {
  if (!raf && painters.size > 0) {
    last = performance.now();
    raf = requestAnimationFrame(frame);
  }
}

const art = (value: string) => ({ "--art": value }) as CSSProperties;

export function SongColors() {
  const { i } = useSong();
  useEffect(() => {
    const dark = matchMedia("(prefers-color-scheme: dark)");
    const apply = () => {
      for (const [k, v] of Object.entries(songVars(TRACKS[i].seed, dark.matches))) document.documentElement.style.setProperty(k, v);
    };
    apply();
    dark.addEventListener("change", apply);
    return () => dark.removeEventListener("change", apply);
  }, [i]);
  return null;
}

// Draws the app's song line (drawSongLine in ui/Player.kt). dp is the number of CSS pixels per app dp.
function Seek({ dp }: { dp: number }) {
  const svg = useRef<SVGSVGElement>(null);
  const pos = useRef<HTMLSpanElement>(null);
  useEffect(() => {
    const el = svg.current;
    const label = pos.current;
    if (!el || !label) return;
    const [act, trk, dot, knob] = Array.from(el.children);
    const paint = () => {
      label.textContent = time(clock.pos);
      const w = el.clientWidth;
      const h = el.clientHeight;
      if (!w) return;
      const mid = h / 2;
      const start = 5 * dp;
      const end = w - start;
      const x = start + (end - start) * Math.min(1, clock.pos / TRACKS[song.i].dur);
      const wavelength = 36 * dp;
      let d = `M${start} ${mid}`;
      for (let px = start; px < x; px += 2) {
        const taper = Math.min(1, (px - start) / (wavelength / 2), (x - px) / (wavelength / 2));
        d += `L${px.toFixed(2)} ${(mid + 3.5 * dp * clock.amp * taper * Math.sin(((px - start) / wavelength) * 2 * Math.PI - clock.phase)).toFixed(2)}`;
      }
      d += `L${x.toFixed(2)} ${mid}`;
      el.setAttribute("viewBox", `0 0 ${w} ${h}`);
      act.setAttribute("d", d);
      trk.setAttribute("x1", String(Math.min(x + 8 * dp, end)));
      trk.setAttribute("x2", String(end));
      trk.setAttribute("y1", String(mid));
      trk.setAttribute("y2", String(mid));
      dot.setAttribute("cx", String(end));
      dot.setAttribute("cy", String(mid));
      knob.setAttribute("x", String(x - 5 * dp));
    };
    painters.add(paint);
    paint();
    const resize = new ResizeObserver(paint);
    resize.observe(el);
    loop();
    return () => {
      painters.delete(paint);
      resize.disconnect();
    };
  }, [dp]);
  const { i } = useSong();
  return (
    <>
      <svg ref={svg} className="seek" style={{ height: 44 * dp }} strokeWidth={10 * dp} aria-hidden="true">
        <path className="act" />
        <line className="trk" />
        <circle className="dot" r={2 * dp} />
        <rect className="knob" width={10 * dp} height={44 * dp} rx={5 * dp} />
      </svg>
      <div className="times">
        <span ref={pos}>{time(clock.pos)}</span>
        <span>{time(TRACKS[i].dur)}</span>
      </div>
    </>
  );
}

const slide = (s: Song) => (s.turn ? { className: "slide", style: { "--dx": `${s.dir * 48}px` } as CSSProperties } : {});

function Title({ more = false }: { more?: boolean }) {
  const s = useSong();
  const t = TRACKS[s.i];
  const liked = s.liked.has(s.i);
  const [burst, setBurst] = useState(0);
  return (
    <div className="ttl">
      <div key={s.turn} {...slide(s)}>
        <b>{t.title}</b>
        <span>{t.artist}</span>
      </div>
      <button
        type="button"
        className="like"
        aria-label="Like"
        aria-pressed={liked}
        onClick={() => {
          if (!liked) setBurst((b) => b + 1);
          actions.like();
        }}
      >
        <svg key={burst} className={burst ? "burst go" : "burst"} viewBox="-1.3 -1.3 2.6 2.6" aria-hidden="true">
          <path d={COOKIE} />
        </svg>
        <Icon name={liked ? "favorite" : "favorite_outline"} />
      </button>
      {more && (
        <span className="more" aria-hidden="true">
          <Icon name="more_vert" />
        </span>
      )}
    </div>
  );
}

// shortcut: a 7-lobed polar curve stands in for MaterialShapes.Cookie7Sided; port the real path if the burst needs to match the app exactly.
const COOKIE =
  Array.from({ length: 141 }, (_, k) => {
    const a = (k / 140) * 2 * Math.PI;
    const r = 1 + 0.1 * Math.cos(7 * a);
    return `${k ? "L" : "M"}${(r * Math.cos(a)).toFixed(3)} ${(r * Math.sin(a)).toFixed(3)}`;
  }).join("") + "Z";

const BUTTONS = [
  { key: "previous", label: "Previous", icon: "skip_previous" },
  { key: "play", label: "", icon: "play" },
  { key: "next", label: "Next", icon: "skip_next" },
] as const;

function Controls() {
  const { playing } = useSong();
  const [pressed, setPressed] = useState<number | null>(null);
  useEffect(() => {
    if (pressed === null) return;
    const release = () => setPressed(null);
    window.addEventListener("pointerup", release);
    window.addEventListener("pointercancel", release);
    window.addEventListener("keyup", release);
    return () => {
      window.removeEventListener("pointerup", release);
      window.removeEventListener("pointercancel", release);
      window.removeEventListener("keyup", release);
    };
  }, [pressed]);
  const onKey = (k: number) => (e: KeyboardEvent) => {
    if (e.key === " " || e.key === "Enter") setPressed(k);
  };
  return (
    <div className={pressed === null ? "grp" : "grp squeeze"}>
      {BUTTONS.map((b, k) => (
        <button
          key={b.key}
          type="button"
          className={[b.key === "play" && "play", pressed === k && "press"].filter(Boolean).join(" ") || undefined}
          aria-label={b.key === "play" ? (playing ? "Pause" : "Play") : b.label}
          onPointerDown={() => setPressed(k)}
          onKeyDown={onKey(k)}
          onClick={actions[b.key]}
        >
          <Icon name={b.key === "play" ? (playing ? "pause" : "play") : b.icon} />
        </button>
      ))}
    </div>
  );
}

export function Phone() {
  const s = useSong();
  const t = TRACKS[s.i];
  return (
    <div className="phone" role="group" aria-label="Muzik player preview">
      <div className={s.playing ? "screen playing" : "screen"}>
        <div className="backdrop" style={art(t.art)} />
        <div className="status" aria-hidden="true">
          <span>9:30</span>
          <i />
          <svg viewBox="0 0 44 14">
            <path d="M2 13 13 2v11z" />
            <path d="M24 13 16.5 5.5a10.6 10.6 0 0 1 15 0z" />
            <rect x="32" y="3.75" width="12" height="6.5" rx="2" />
          </svg>
        </div>
        <div className="handle" aria-hidden="true" />
        <div key={s.turn} className={s.turn ? "cover-wrap slide" : "cover-wrap"} style={{ "--dx": `${s.dir * 48}px` } as CSSProperties}>
          <div className="cover" style={art(t.art)} />
        </div>
        <Title more />
        <Seek dp={282 / 411} />
        <Controls />
        <div className="row4" aria-hidden="true">
          <Icon name="shuffle" />
          <span>
            <Icon name="lyrics" />
            Lyrics
          </span>
          <span>
            <Icon name="queue_music" />
            Queue
          </span>
          <Icon name="repeat" />
        </div>
      </div>
    </div>
  );
}

export function Deck() {
  const { playing } = useSong();
  return (
    <div className={playing ? "deck playing" : "deck"} role="group" aria-label="Player controls">
      <Title />
      <Seek dp={1} />
      <Controls />
    </div>
  );
}

export function Covers() {
  const s = useSong();
  const t = TRACKS[s.i];
  return (
    <>
      <div className="carousel" role="group" aria-label="Covers">
        {TRACKS.map((c, k) => (
          <button
            key={c.title}
            type="button"
            style={art(c.art)}
            aria-label={`${c.title}, ${c.artist}`}
            aria-pressed={k === s.i}
            onClick={() => actions.pick(k)}
          >
            <span>
              <b>{c.title}</b>
              {c.artist}
            </span>
          </button>
        ))}
      </div>
      <p className="caption" aria-live="polite">
        <b>{t.title}</b> · {t.artist}
      </p>
    </>
  );
}
