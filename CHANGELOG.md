# Changelog & OS Compatibility Roadmap — Plexo

All notable changes and periodic Android OS compatibility updates for **Plexo** (`https://github.com/Mohamad3id/Plexo.git`).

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
