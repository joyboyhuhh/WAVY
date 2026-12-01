# WAVY Architecture

## Shape

WAVY is a single Android Gradle module (`:app`) organized into responsibility-based packages. That is sufficient for the current team/build boundary; splitting modules now would add configuration overhead without independent reuse or build ownership.

- `core.design`: centralized colors, dimensions, typography, themes, glass surface, common controls and local artwork cache.
- `domain`: immutable audio models, permission state and preference types.
- `data`: MediaStore query adapter, Room schema/DAO/local repository, Preferences DataStore repository.
- `playback`: Media3 `MediaSessionService`, playback-state persistence and controller-facing ViewModel state/commands.
- `feature.app`: composition root, runtime permissions and destination routing.
- `feature.home`, `feature.library`, `feature.player`, `feature.settings`: screen-level UI and ViewModels where applicable.
- `app/schemas`: Room's exported schema snapshot.

`WavyApplication` owns application-context-backed repositories, the Room database and an IO application scope. Activity-scoped ViewModels are created through factories. Hilt was not added because this graph is small and explicit factories avoid introducing another plugin/runtime.

## Local media and data

`MediaStoreMusicRepository` observes MediaStore changes and an explicit refresh signal, queries metadata and content URIs away from the main thread, and emits distinct song lists. It avoids file-path construction for playback. Relative paths are used for folders where available; a legacy data-column fallback is used on older Android releases. The UI gates library observation behind the appropriate runtime media permission and represents permission, loading, error, empty and ready states.

Room stores favorites, playlists with metadata snapshots, and recently played snapshots. Playlist rows deliberately have no foreign key to transient MediaStore rows, preserving playlist references when files disappear. Favorites likewise remain visible but unavailable entries cannot be played until their URI appears in the current library again. The initial database is schema v1 and is exported. Any future schema change must add and test an explicit migration; there is no pre-existing Room schema to migrate from in this implementation.

Preferences DataStore contains appearance/library choices and playback preferences. `PlaybackStateStore` stores queue metadata/URIs, current index, position, shuffle and repeat. It restores only entries still present in the actual device library. The resume setting controls restoration/resume behavior; no synthetic track data is used in production.

## Playback

`WavyPlaybackService` owns one ExoPlayer and a MediaSession. UI connects through a MediaController. ExoPlayer handles audio focus and becoming-noisy behavior; the service exports the media playback foreground-service type and session notification. Controller state drives Home, mini-player, queue and Now Playing; seek commands go to the player. Service events/checkpoints persist local queue state and actual transitions are recorded as history. The sleep timer pauses the connected player. Android notification permission affects notification visibility, not media audio permission.

No equalizer/audio-effects UI is exposed because no supported device-bound effects implementation exists yet. The app has no network permission, scan of arbitrary files, or playback simulation.

## Compose and rendering

Screens collect state through lifecycle-aware APIs at the app composition root. Work derived from library collections is performed off-main; MediaStore query work uses `Dispatchers.IO`. Lists use stable keys. Artwork uses a bounded in-memory bitmap cache and sampled decode on IO; glass surfaces use translucent solid fills and borders without large-area blur or continuous animations. Device frame-rate profiling has not been run, so no measured performance claim is made.

## Build stack

- Android Gradle Plugin 8.13.2; Gradle wrapper 8.14.3.
- Kotlin/Compose compiler plugin 2.4.21; KSP 2.3.14.
- Compose BOM 2026.03.00; AndroidX Activity 1.13.0, Lifecycle 2.10.0, DataStore 1.2.1, Core SplashScreen 1.2.0.
- Media3 1.11.1; Room 2.8.5.
- Java 17; compile/target SDK 36, minSdk 26.

The wrapper currently emits a forward-compatibility warning that Kotlin 2.5.0 will require Gradle 8.14.4. It is a warning for a future Kotlin upgrade, not a present build failure. Direct dependencies and license references are in `THIRD_PARTY_NOTICES.md`.
