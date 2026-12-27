"use client";

import { useEffect, useRef, useState } from "react";

const SCREENS = [
  { id: "home", name: "Home", text: "Mixes and suggestions from what you play." },
  { id: "album", name: "Album", text: "Songs slide over the cover as you scroll." },
  { id: "artist", name: "Artist", text: "Top songs, releases, and a Follow button." },
  { id: "menu", name: "Song menu", text: "Why you see a song, and what to do with it." },
  { id: "player", name: "Player", text: "Pause, and the cover goes back to a card." },
  { id: "lyrics", name: "Lyrics", text: "The current line fills. Tap a line to jump." },
  { id: "queue", name: "Queue", text: "Drag a handle to move a song." },
  { id: "library", name: "Library", text: "Likes, downloads, playlists, and follows." },
];

const PHONE_WIDTH = 411;

export function Demo({ src }: { src: string }) {
  const frame = useRef<HTMLIFrameElement>(null);
  const wanted = useRef<string>(undefined);
  const [screen, setScreen] = useState("home");

  useEffect(() => {
    const listen = (e: MessageEvent) => {
      if (e.origin !== location.origin || e.source !== frame.current?.contentWindow) return;
      if (typeof e.data?.screen === "string") setScreen(e.data.screen);
    };
    addEventListener("message", listen);
    return () => removeEventListener("message", listen);
  }, []);

  useEffect(() => {
    const phone = frame.current;
    if (!phone?.parentElement) return;
    const fit = new ResizeObserver(([box]) => phone.style.setProperty("--fit", `${box.contentRect.width / PHONE_WIDTH}`));
    fit.observe(phone.parentElement);
    return () => fit.disconnect();
  }, []);

  const show = (id: string) => frame.current?.contentWindow?.postMessage({ show: id }, location.origin);

  return (
    <div className="demo">
      <div className="demo-list" role="group" aria-label="Screens">
        {SCREENS.map((s) => (
          <button
            key={s.id}
            type="button"
            aria-pressed={screen === s.id}
            onClick={() => {
              wanted.current = s.id;
              setScreen(s.id);
              show(s.id);
            }}
          >
            <b>{s.name}</b>
            <span>{s.text}</span>
          </button>
        ))}
      </div>
      <div className="demo-phone">
        <div className="demo-glass">
          <iframe
            ref={frame}
            src={src}
            title="Interactive Muzik demo"
            loading="lazy"
            onLoad={() => wanted.current && show(wanted.current)}
          />
        </div>
      </div>
    </div>
  );
}
