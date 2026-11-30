import type { Metadata, Viewport } from "next";
import localFont from "next/font/local";
import "./globals.css";

const sans = localFont({
  src: "./fonts/google-sans-flex.woff2",
  weight: "300 800",
  display: "swap",
  variable: "--font-sans",
});

const description =
  "Muzik is a YouTube Music app for Android that runs on your phone. No server, no account, no ads. Open source.";

export const metadata: Metadata = {
  metadataBase: new URL("https://kacigaya.github.io/"),
  title: "muzik: YouTube Music for Android",
  description,
  icons: { icon: `${process.env.BASE_PATH}/logo.svg` },
  openGraph: {
    title: "muzik",
    description,
    type: "website",
    images: [{ url: `${process.env.BASE_PATH}/muzik-og.png`, width: 1200, height: 630 }],
  },
};

export const viewport: Viewport = {
  themeColor: [
    { media: "(prefers-color-scheme: light)", color: "#FEF7FF" },
    { media: "(prefers-color-scheme: dark)", color: "#141218" },
  ],
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en" className={sans.variable}>
      <body>
        <script dangerouslySetInnerHTML={{ __html: `document.documentElement.classList.add("js")` }} />
        {children}
      </body>
    </html>
  );
}
