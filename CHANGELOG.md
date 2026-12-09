# Changelog & OS Compatibility Roadmap — Plexo

All notable changes and periodic Android OS compatibility updates for **Plexo** (`https://github.com/Mohamad3id/Plexo.git`).

## [1.2.0] - 2026-12-09
### Added & Fixed
- **4K / 8K UHD & Ultra HDR Playback:** Hardware decoder fallback, boosted ExoPlayer/VLC buffers, GPU `RenderEffect` Ultra HDR picture preset, and automatic landscape orientation for Movies & Series.
- **Navigation & Crash Stability:** Fixed Lazy grid/list duplicate-key crashes across Home, Live TV, Catalog, Favorites, Smart Search, Media Detail, and Player; added safe `runCatching` player lifecycle guards and smooth spring TV focus animations.
- **Dedicated Screens & Scoped Discovery:** Dedicated Movies, Series, and Live TV screens with horizontal category strips, green category badges on cards, strict server order, folder-scoped version grouping, and origin/genre/year smart similar items.
- **Scoped Bilingual Search:** Scoped search inside Movies (movies only) and Series (series only) supporting Arabic & English names, actors, directors, genres, years, and ratings.
- **Live TV UX & Last Channel Memory:** Removed center stop/side arrows in Live TV HUD and persisted last watched channel & category scroll position.
- **Internet Speed Test & Mobile Screen Cast:** Added built-in real internet speed diagnostic screen (from Login & Home) and mobile-only Screen Cast / DLNA / Miracast helper for Samsung/LG TVs.

## [1.1.0] - 2026-12-08
### Added & Fixed
- **Multi-Engine Player:** ExoPlayer (primary), VLC, and System Player with remote color shortcuts (Red/Green/Yellow/Blue).
- **Strict Kids Mode & App Themes:** Dedicated Kids/Anime filtering, 6 customizable app themes, animated splash startup status bar, and automatic GitHub release update checker.

## [1.0.0] - 2026-12-06
### Added
- Multi-method Server Login (Username/Password, 12-Digit Code, M3U File/URL, Xtream Codes API) with interactive Setup Guide and saved connections.
- Multi-User Profiles per login with isolated Favorites, Watchlists, Watch History, and Player preferences.
- Media3 ExoPlayer (`1.11.1`) engine with quality cap, audio/dubbing track switcher, subtitle selection, playback speed (`0.5x–2.0x`), and Live Picture Enhancement presets.
- Multi-version Server Grouping (`نسخ مشابهة في السيرفر`) with explicit category & quality badges.
- Smart Search & Multi-filter discovery (Genre, Release Year, Rating) plus clickable Actor/Director full server filmography.
- Real offline downloader (`OfflineDownloadManager`) and Android 13+ notification alerts (`POST_NOTIFICATIONS`).
- Full RTL Arabic & LTR English adaptive UI targeting Android API 24 to API 36 (`compileSdk = 36`, `targetSdk = 36`).

### Periodic Compatibility Policy
- Automated weekly dependency and Android SDK compatibility checks via `.github/workflows/android-ci.yml`.
- Continuous alignment with latest AndroidX Media3, Compose BOM, and Google Play Developer Program policies.
