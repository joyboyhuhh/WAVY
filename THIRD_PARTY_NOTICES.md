# Third-party notices

WAVY's Kotlin source, UI composition and vector branding are original project implementation. No third-party application's source code, layouts, icons, screenshots or artwork were copied into WAVY.

The following direct dependencies are used. Their published artifacts identify Apache License 2.0 unless noted; obtain the full license text from each linked project before redistributing a binary. Transitive AndroidX dependencies retain their own notices and are not exhaustively enumerated here.

| Dependency | Purpose | License / project |
|---|---|---|
| Android Gradle Plugin 8.13.2 | Android build | [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0) |
| Kotlin / Compose compiler plugin 2.4.21 | Language and Compose compiler | [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0) |
| Kotlin Symbol Processing 2.3.14 | Room code generation | [Apache License 2.0](https://github.com/google/ksp) |
| AndroidX Compose BOM 2026.03.00, UI, Foundation, Material 3 | UI toolkit | [Apache License 2.0](https://github.com/androidx/androidx) |
| AndroidX Activity Compose 1.13.0, Core SplashScreen 1.2.0, Lifecycle 2.10.0 | Android lifecycle and app integration | [Apache License 2.0](https://github.com/androidx/androidx) |
| Preferences DataStore 1.2.1 | Local preferences | [Apache License 2.0](https://github.com/androidx/androidx) |
| Media3 ExoPlayer and Session 1.11.1 | Local playback and media session | [Apache License 2.0](https://github.com/androidx/media) |
| Room 2.8.5 (runtime, KTX, compiler, testing) | Local database | [Apache License 2.0](https://github.com/androidx/androidx) |
| kotlinx-coroutines-test 1.10.2 | Unit-test coroutine scheduler | [Apache License 2.0](https://github.com/Kotlin/kotlinx.coroutines) |
| JUnit 4.13.2 | Unit tests | [EPL 1.0](https://github.com/junit-team/junit4) |

This file records the direct dependency set used by Gradle. For distribution, generate and review a complete transitive notice bundle from the resolved release runtime dependency graph; this project does not bundle a separate notice-generation plugin.
