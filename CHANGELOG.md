# Changelog

All notable changes to **KV Suno (`kv-suno`)** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [2.0.8] - 2026-12-06

### 🎧 Unified Single Playback Player & Cross-Device Visual Polish
- **Unified Single Playback Player (`#kv-music-player`)**:
  - Retired the separate stacked `#kv-suno-embed-dock` popup box and consolidated the persistent player bar and the live official Suno player drawer (`.kv-player-embed-drawer`) into ONE unified Liquid Glass capsule (`#kv-music-player`).
  - Removed non-functional `<audio>` scrubber, `-10s`/`+10s`, repeat, and out-of-sync fake `0:00` timer when streaming via Suno embed so there is only ONE active set of controls.
  - Minimizing keeps `<iframe id="kv-suno-embed-frame">` mounted in DOM (zero audio interruption) and shows one clear green expand button (`▴`); expanding reveals the integrated Suno player cleanly without duplicating Prev/Next/Play headers or overlapping the Foldable Left Navigation Rail.
- **Visual Interface Polish Across Mobile, Foldable Portrait/Book, Tablet & Desktop**:
  - Compact Left Navigation Rail labels (`Studio`, `Wiki`, `Liked`) prevent truncation in `76px` Foldable/collapsed rail mode.
  - Eliminated double-pill border/padding inside `#kv-sp-search-input`, duplicate `✦` sparkle icon on Prompt Studio CTA, and duplicate `▾` arrow on Creator `<select>`.
  - Fixed Prompt Studio header action pill wrapping on narrow viewports, Sound Wiki `.line-clamp-2` vertical glyph clipping on mobile, mobile Liked Songs table text overflow, Desktop Songs table `STYLE DNA` column width (`1200–1540px`), Right Inspector track header crowding, and added horizontal edge-fade masks on scrollable subbars/chips.

---

## [2.0.7] - 2026-12-06

### ✨ Apple HIG & Studio Craft Web App + PWA Edition (`public/`)
- **Automatic Light & Dark Appearance (`apple-hig.css`)**:
  - Full semantic Light (`#F5F5F7` canvas, `#FFFFFF` elevated cards, `#0E8A3E` accent) and Dark (`#0B0D10` obsidian canvas, `#14171C`/`#171B21` elevated surfaces, `#24D166` accent) support across all native Zen views (`Songs`, `Creators`, `Liked Songs`, `Now Playing DNA & Lyrics`), React tabs (`Discover`, `Prompt Studio`, `Sound Wiki`), and modals.
  - Strict two-layer Liquid Glass discipline: translucent frosted glass exclusively on floating functional chrome (topbar, floating capsule bottom nav, floating capsule mini-player, embed dock, tools popover, and slide-up/slide-over Inspector drawers).
- **Adaptive Layouts Across Mobile, Foldable Phone, Tablet & Desktop + PWA**:
  - *Mobile (`<= 639px`)*: Floating Liquid Glass capsule bottom nav (`5` tabs) and capsule Mini-Player with inset progress track + scroll-edge fade.
  - *Foldable Portrait (`640–839px`) & Book (`840–959px` / dual-segment)*: Left navigation rail (`76px`), 2-column song & creator grids, hinge-constrained floating capsule Mini-Player, and slide-over glass Inspector.
  - *Tablet (`840–1199px`)*: Collapsible left sidebar, 3-column cover grids, floating capsule transport bar, and 360px overlay Inspector drawer.
  - *Desktop (`>= 1200px`)*: 3-pane Studio Craft workspace with PWA `window-controls-overlay` header support and keyboard shortcuts (`⌘/Ctrl+K`, `/`, `⌘/Ctrl+1..6`, `⌘/Ctrl+\`, `⌘/Ctrl+I`, `Esc`).
- **PWA Manifest & Service Worker (`v8.0`)**:
  - Added `launch_handler: { client_mode: "focus-existing" }`, `Sound Wiki` shortcut, adaptive `theme-color` metadata, and SW pre-caching for `apple-hig.css`.

---

## [2.0.6] - 2026-12-06

### 📱 Android App — Apple Design Skill Adaptive UI (`android-app/`)
- Redesigned all Jetpack Compose screens, floating capsule chrome, Light & Dark WCAG AA palettes, Foldable Portrait/Book/Tabletop layouts, Tablet sidebar, and Desktop 3-pane workspace with visual QC verification (`v2.0.6`).

---

## [2.0.3] - 2026-11-21

### 📱 Native Android App (Phone, Foldable Tabletop/Book & Tablet Edition)
- **Full Native Kotlin & Jetpack Compose Material 3 Android App (`android-app/`)**:
  - Designed on the proven KV Music phone/adaptable shell layout re-themed in **KV Suno Spotify Zen Emerald (`#000000`, `#121212`, `#181818`, `#1ED760`)**.
  - **Adaptive Foldable & Tablet Layouts (`WindowSize.kt` + `androidx.window:window:1.3.0`)**:
    - *Compact Phone (`<600dp`)*: `BottomNavBar` + full-width `MiniPlayer` + swipe-up `UP NEXT | LYRICS | DNA & RELATED` sheet.
    - *Unfolded Foldable Portrait (`600–839dp`)*: Left `AppNavigationRail` with live Studio tag counter, 2-column grids, and docked lower player tabs.
    - *Foldable Half-Open Tabletop (`FoldPosture.Tabletop`)*: Upper display shows Artwork / Harmonic Visualizer above the physical hinge crease; lower deck houses Tabletop Flex transport controls and docked `UP NEXT | LYRICS | DNA & RELATED` tabs.
    - *Foldable Half-Open Book & Tablet Landscape (`FoldPosture.Book` / `>=840dp`)*: Left `AppNavigationRail`, floating wide `MiniPlayer`, 3–4 column media grids, and 2-pane side-by-side Full Player honoring hardware hinge bounds.
  - **Media3 ExoPlayer Background Playback & Direct CDN Failover**:
    - 250 MiB LRU `SimpleCache` (`AudioCacheManager`) with 256 KiB preloading, automatic failover from `https://suno.khoavo.myds.me` to `https://cdn1.suno.ai/<id>.mp4` & `studio-api.prod.suno.com`, and offline saves to `Music/KV Suno`.
  - **Interactive Prompt Studio, Lyrics Engine & Style DNA Inspector**:
    - 5-pillar local Prompt Optimizer (`Genre`, `Mood`, `Instruments`, `Vocals`, `Mixing`), AI Lyrics Generator, Sound Wiki tag catalog, and 1-tap `+ tag` / `+ Load Full Style` injection from any playing track.

---

## [2.0.2] - 2026-11-17

### 🎨 Unified Brand Logo, PWA Manifest & Media Control Card Consistency
- **Unified Master Brand Icons (`icon.svg`, `logo.svg`, `favicon.svg`, `icon-maskable.svg`)**:
  - Standardized the 4x-supersampled **KV Suno Emerald Squircle (`#24E56A` → `#1ED760` → `#0D8A3B`)** with Obsidian Studio Disc (`#0B0E11`), 5 Harmonic Equalizer Bars, and 4-point AI Sparkle Star (`✦`) across all SVG and PNG sizes (`72×72` through `512×512` in `/icons/`, plus root PWA/Apple/Favicon/ICO/OG banner assets).
- **Reusable Brand Logo & Media Control Card Synchronization**:
  - Added `renderKvSunoLogo()` with unique SVG gradient IDs and two-tone **KV Suno** + `AI` badge styling across the topbar, left sidebar, right Now Playing inspector header, center stage badge, Liked Songs hero, and bottom/mobile mini-player metadata row.
  - Synchronized transport controls (`Prev`, `Play/Pause`, `Next`, `-10s`, `+10s`) across the OS `navigator.mediaSession` lock-screen card, bottom player bar, mobile floating mini-player (with live `currentTime / duration` readout), right Now-Playing Inspector card, and center stage lyrics card.
- **PWA Manifest & Service Worker Upgrade (`v6.6`)**:
  - Unified `#000000` theme/background colors across `public/index.html`, `public/site.webmanifest`, and `public/manifest.json`, upgraded `public/sw.js` with shell pre-caching (bypassing `Range` and `/api/` streams for uninterrupted background playback), and updated PWA install handling with `navigator.install()` + `beforeinstallprompt` fallback.

---

## [2.0.1] - 2026-10-14

### 🎨 Unified Brand Identity, Web App Logo, PWA & Synology DSM Icon Suite
- **Unified KV Suno Emblem (`gen_kvsuno_icon.py`)**:
  - Designed a cohesive 4x-supersampled **Spotify Encore Emerald Squircle (`#24e46a` → `#1ac456` → `#0a7a34`)** housing an **Obsidian Studio Disc (`#0b0f13`)**, **5 Harmonic Equalizer Bars**, and an **AI 4-Point Sparkle Star (`✦`)**.
  - Applied the exact same brand mark across the **Web App Topbar Logo (`#kv-sp-brand-home`)**, **Browser Favicons (`favicon.svg`, `favicon.ico`, `favicon-16x16.png`, `favicon-32x32.png`, `favicon.png`)**, **iOS Home Screen (`apple-touch-icon.png` 180×180)**, **PWA Standard & Maskable Icons (`pwa-192.png`, `pwa-512.png`, `pwa-maskable-192.png`, `pwa-maskable-512.png`)**, **Open Graph Social Banner (`og-image.png` 1200×630)**, and **Synology DSM SPK Package (`PACKAGE_ICON.PNG`, `PACKAGE_ICON_256.PNG`, `KVSuno-{16..256}.png`)**.
- **Complete PWA Manifest & Lock-Screen Artwork Fallbacks**:
  - Updated `public/site.webmanifest` and `public/index.html` with full SVG, standard PNG (`any`), and Android adaptive `maskable` icon definitions (`192×192` and `512×512`).

---

## [2.0.0] - 2026-10-14

### 🚀 Major Milestone Release — Spotify Zen Streaming & PWA Media Edition
Version 2.0.0 transforms **KV Suno** from a static prompt wiki into a full-fledged **Spotify Encore AI Music Streaming & Prompt Studio** platform, featuring a live **Hot & Most Played Songs Chart**, **32-Channel Vietnamese & Global Creators Leaderboard**, **Full Lyrics & Style DNA Inspector**, **Mobile-First Responsive Navigation**, **PWA Lock-Screen Media Session Controls** with uninterrupted screen-off background audio, and **1-Click Synology DSM SPK Packaging**.

### Added
- **🔥 Hot & Most Played Songs Chart (`#kv-zen-songs-view` — Default Landing View)**:
  - Made **Hot & Most Played Songs** the default home view on launch (`DEFAULT_ZEN_MODE = 'songs'`), while preserving full instant switching to **Discover**, **Creators**, **Prompt Studio**, **Sound Wiki**, and **Liked Songs**.
  - Added a Spotify Top-50 inspired **Hero Spotlight Banner** featuring a 2×2 dynamic cover art mosaic of the top-charting tracks, live aggregate stream counter, **Play Top Chart** CTA, and **Shuffle Chart** action.
  - Added dual display modes: **Chart Table (`☰`)** with gold/silver/bronze rank badges, cover art, 1-click **Full Lyrics Modal (`🎤 Lyrics`)**, Style DNA tags, play/like counters, and `+ Studio` prompt injection; and **Cover Grid (`⊞`)** with borderless square cards and floating Spotify green Play FABs.
  - Added backend `/api/suno-songs-chart` aggregation service sorting tracks by **Hot Score** (`plays + upvotes × 25`), **Most Played**, or **Most Upvoted**, filterable by creator and genre (`V-Pop`, `Ballad`, `Folk Trap`, `Lo-Fi`, `Remix / EDM`, `Cinematic`).

- **👑 Community Creators Leaderboard & Vietnamese Hot Hits Crawler (`#kv-zen-creators-view`)**:
  - Added dedicated **Creators** tab ranking **32 verified community creators** (`@futurescall`, `@muzikvn`, `@daoxudeo`, `@aimusiccreater`, `@saigonmusic`, `@phamphungoc`, `@neomusiccafe`, `@vietmusic`, `@tina_t`, `@minhanh99`, `@nhat_nam_2301`, `@dominh2025`, and more).
  - Built a **Top 3 Podium Spotlight** (`#1 Gold`, `#2 Silver`, `#3 Bronze`) in the Creators Hero Banner with 1-click **Play #1 Hit** actions.
  - Each Creator Rank Card includes an embedded **Top 3 Hot & Most Played Songs Mini-Chart** with instant inline playback, plus **Play Creator Radio** and **Explore All Songs** actions.
  - Added live Suno Creator Discovery script & enriched `vietnamese-suno-creators.csv` with Vietnamese hot-hit creators (`Nhạc Trẻ`, `V-Pop`, `Bolero`, `Vinahouse`, `Lofi Việt`, `Rap Việt`).

- **🎤 Full Song Lyrics Viewer & Unified Right Track DNA Inspector (`#kv-sp-right-sidebar`)**:
  - Added a permanent 3rd-pane **Now Playing DNA & Lyrics Inspector** on desktop (`>=1100px`) and slide-over sheet on mobile/tablet.
  - Interactive **Style DNA Tags**: click any acoustic tag pill to inject it directly into the active Prompt Studio cart (`#kv-sp-studio-count`), or click **+ Load Full Style into Studio**.
  - **Formatted Full Lyrics & Song Structure**: automatic highlighting for structural metatags (`[Intro]`, `[Verse]`, `[Chorus]`, `[Bridge]`, `[Drop]`, `[Outro]`) with 1-click **Copy Lyrics** and **Expand Full-Screen Lyrics Modal** (`window.kvShowSongLyrics`).

- **📱 Mobile View Architecture & History Back/Forward Navigation**:
  - Added a persistent **Mobile Bottom Tab Bar (`#kv-sp-mobile-nav`)** with 5 primary destinations (`Songs`, `Creators`, `Discover`, `Studio`, `Wiki`) and safe-area inset support (`env(safe-area-inset-bottom)`).
  - Engineered responsive mobile layouts (`<=900px` and `<=600px`) for the Top Bar, Hero Banners, Control Bars, Songs Chart Table (compact 3-column mobile card rows), Creators Podium, and floating mini-player bar.
  - Added stateful **Back (`Alt+←`)** and **Forward (`Alt+→`)** navigation buttons in the top bar integrated with the HTML5 History API (`pushState` / `popstate`) so hardware mobile back gestures and browser back buttons navigate cleanly between tabs and creator profiles.

- **🎧 PWA Lock-Screen Media Controller & Screen-Off Background Audio**:
  - Upgraded `public/site.webmanifest` and `public/index.html` with full standalone PWA capabilities, dark theme metadata (`#09090b`), and iOS/Android home-screen web-app meta tags.
  - Integrated the **W3C Media Session API (`navigator.mediaSession`)** in `enhancements.js`:
    - Synchronizes live song title, `@creator` artist name, album, and multi-resolution cover artwork (`96×96` to `512×512`) to the iOS Lock Screen / Dynamic Island, Android Media Notification, macOS/Windows Media Keys, and Bluetooth car/headphone displays.
    - Registered hardware & lock-screen handlers for `play`, `pause`, `previoustrack`, `nexttrack`, `seekbackward` (`-10s`), `seekforward` (`+10s`), `seekto` (lock-screen scrubbing), and `stop`.
    - Live lock-screen progress bar synchronization via `navigator.mediaSession.setPositionState`.
  - **Uninterrupted Screen-Off Background Playback**:
    - Seamless auto-advance (`ended` handler) that advances to the next track in the queue while the phone screen is locked without waiting for UI animation frames.
    - Web Audio API `AudioContext` keep-alive resume and Screen WakeLock support during active streaming.
    - Resilient network recovery (`stalled` / `waiting` auto-retry) when switching between Wi-Fi and mobile data with the screen off.

- **📦 Synology DSM SPK Package & Multi-Registry Docker Deployment**:
  - Added production `Dockerfile` (`node:20-alpine` with `ffmpeg` for `.m4a` audio stream extraction) and `.dockerignore`.
  - Added Synology DSM 7.x package definition (`kvsuno`) for 1-click installation via `https://syno.vndns.net` and `https://syno.vndns.net/package/kvsuno`.

### Changed
- **Eliminated Cover Art White Borders**: Applied `transform: scale(1.11)` with `overflow: hidden` and dark `#181818` surface tokens across all cover art thumbnails (`SunoExplorerTab`, Songs Chart Table, Cover Grid, Right Inspector, Bottom Player) to crop out baked-in white JPEG frames from upstream Suno thumbnails.
- **Consolidated 6-Block Clutter into Focused Zen Views**: Replaced the cluttered 6-section vertical stack with mode-scoped rendering (`body[data-zen-view]`) so only the active workspace (`songs`, `creators`, `discover`, `studio`, `wiki`, or `liked`) is rendered at any time.
- **De-Terminalized Prompt Studio & Sound Wiki**: Refactored the `nj` Prompt & Lyrics Composer into a static full-width Spotify Encore studio card inside `Prompt Studio` mode, made all 6 Acoustic Pillars interactive with 1-click tag injection, and distilled Sound Wiki cards to 3 clean visual layers.
- **Zero-Stale Asset Caching**: Updated Express static middleware (`server/index.js`) and Service Worker (`public/sw.js`) to serve fresh `.html`, `.js`, and `.css` bundles (`Cache-Control: no-store, no-cache, must-revalidate`) while allowing background audio streams to flow uninterrupted.

---

## [1.0.0] - 2026-09-23

### Added
- Initial standalone release of **KV Suno** (Node.js/Express backend + React SPA frontend).
- **Autonomous Built-In AI Engine** (`/api/generate-lyrics`, `/api/optimize-prompt`, `/api/explain-style`, `/api/generate-guide`) requiring zero external API keys.
- **Suno Audio & Metadata Proxy** (`/api/suno-showcase`, `/api/suno-profile`, `/api/suno-clip-info`, `/api/suno-audio-proxy`) bypassing CORS restrictions on `cdn1.suno.ai` and `audiopipe.suno.ai`.
- **HD Audio Enhancer & `.m4a` Transcoder** (`/api/download-suno-m4a`, `/api/decode-audio-file`) powered by `ffmpeg`.
- **Sound Wiki Catalog**: 200+ genres, instruments, 3D audio SFX tags, metatags, and 55 production masterclasses.
