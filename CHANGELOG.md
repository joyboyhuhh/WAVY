# Changelog

## 1.2.0 — Local library and playback foundation

- Replaced production sample tracks with a permission-gated MediaStore library, live content-change refresh, metadata fallbacks, albums/artists/folders, recently added, search and sorting.
- Added Media3 ExoPlayer and MediaSessionService with controller-driven playback, queue commands, shuffle/repeat, actual seeking, audio focus/noisy handling, persisted queue state and playback history.
- Added Room persistence for favorites, playlists and history; stored metadata snapshots to tolerate missing files.
- Added functional library/queue/Now Playing surfaces, real favorites/playlists actions, sleep timer and local preference wiring. Unsupported equalizer effects and unavailable audio entries are not presented as operational playback features.
- Kept local-only permissions and removed production sample content; no `INTERNET` permission.
- Added domain/repository/playback logic unit tests and exported Room schema v1.
- Build and device verification status is reported separately for this release; connected-device scanning/playback and profiling are not inferred from compilation.

## 1.1.0 — Performance, Branding & UI Completion

- Added the WAVY wave vector mark, adaptive launcher icon, monochrome icon layer, in-app wordmark and ocean-themed splash screen.
- Used opaque translucent glass fills and subtle outlines without real-time blur or continuous animation.
- Added persistent theme, accent, sorting/artwork and playback preference values with safe defaults.
- Added Home, Settings and app foundation. At that point Home used illustrative sample content and playback/library functions were not implemented.

## 1.0.0 — Milestone 1 Foundation

- Established a single-module Android project using Kotlin, Compose, Material 3 and minSdk 26.
- Added initial WAVY design tokens/components, edge-to-edge Home, wrapper and documentation.
