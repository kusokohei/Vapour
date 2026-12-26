# Vapour

**Your anime. Your journey.**

Vapour is a native Android anime discovery and tracking app built with Kotlin, Jetpack Compose and Material 3, wrapped in the **Gilded Night** design language. It brings **AniList**, **MyAnimeList** and **Kitsu** together behind one domain model and an offline-first Room database. Posters are resolved from AniList only (MAL and Kitsu titles are matched to their AniList cover), and AniList sign-in happens inside the app.

- **Visible brand:** Vapour
- **Application ID / namespace:** `app.anibasic.android` (kept unchanged for installs, stored data and signing identity)
- **Version:** 2.7.5 (versionCode 24)

The AniBasic technical identifiers (package, database name, URI scheme, signing alias and release artifact prefix) are intentionally preserved.

## Features

| Area | What it does |
|---|---|
| **Discover** | Featured hero, Continue Watching, Trending, This Season, All-Time Popular, Recently Updated, a For You rail ranked by library genre affinity, and a Recommended for you entry. Section order and visibility are configurable. |
| **Search** | Debounced search across AniList, MyAnimeList and Kitsu with recent searches, suggestions, genre chips, filters, lazy pagination and real tracking badges. |
| **Library** | Personal collection with stats, in-library search, status filters, sorting, grid/list toggle, progress and status badges, plus custom collections. |
| **Calendar** | Airing calendar for titles in Watching, built from AniList schedules in local time, with Month / Week / Upcoming views, next-episode countdown, title filter, hide/unhide, offline cache and refresh. |
| **Details** | Artwork hero, formatted synopsis, trailer card (toggleable in Settings), related-anime rail, credits for authors, studios, characters and staff, tracking controls, episode jump, rating, favourites and notes. |
| **Staff & Credits** | Main Staff / Cast / Production segments, featured staff, portraits or initials, language-labelled voice actors and grouped studios/source material. |
| **Profile** | Editable identity, library stats, privacy toggles, Activity link, connected accounts, sync history and shortcuts to Profile Customize, Notifications, Settings and Appearance. |
| **Recommendations** | Six local, explainable sections computed on-device from library metadata and catalogue candidates, with Like, Dislike, Hide, Add to Planned, Add to collection, open Details and Refresh. |
| **Collections** | Create, edit and delete custom collections with optional cover, accent colour and public flag; add/remove titles and reorder manually. Deleting a collection never deletes library entries. |
| **Notifications** | Android 13+ permission flow, master/category toggles, lead time, check frequency, quiet hours, selected-titles-only mode, channel list and delivery log. Background checks use WorkManager. |
| **Activity** | Recent episode timeline, streak, status counts, average rating, genre/monthly breakdown and watch-time estimate built from real library data. |
| **Browse / Settings / Appearance** | Full-screen catalogue browsing, account and sync settings, and an appearance studio for themes, accents, backgrounds, motion, layout and Discover options. |

### Gilded Night design

Gilded Night is a calm, nocturnal reading environment: deep charcoal/midnight canvases, solid readable content surfaces, a restrained champagne-gold accent and selective layered glass for floating chrome. Poppins is used for headings and Roboto for body text, both bundled under the SIL Open Font License.

- Full design system: [docs/GILDED_NIGHT_DESIGN_SYSTEM.md](docs/GILDED_NIGHT_DESIGN_SYSTEM.md)
- Font licences: [docs/OFL_Poppins.txt](docs/OFL_Poppins.txt), [docs/OFL_Roboto.txt](docs/OFL_Roboto.txt)

## Architecture overview

- **UI:** Jetpack Compose, Material 3, Navigation Compose, Gilded Night theme tokens, shared components, skeletons and responsive layouts under `app/src/main/java/app/anibasic/android/ui/`.
- **Presentation:** ViewModels and screen state holders for Discover, Search, Library, Calendar, Details, Credits, Profile, Recommendations, Collections, Notifications, Settings, Appearance, Activity and Browse.
- **Domain:** models, use cases, artwork resolution, title preference, sync planning and matching under `domain/`.
- **Data:** repositories coordinate an offline-first Room database (schema v5 tracked in `app/schemas/`) with remote AniList, MyAnimeList and Kitsu sources via Retrofit, OkHttp and kotlinx.serialization. Preferences and session data use DataStore.
- **DI:** Hilt modules wire the database, DAOs, repositories, API clients and workers.
- **Background work:** WorkManager schedules notification checks for airing and watchlist reminders.
- **Build:** Gradle 8.14.3, Android Gradle Plugin 8.11.1, Kotlin 2.2.0, Java 17, compileSdk/targetSdk 36, minSdk 26.

## Build and run

Requirements: JDK 17 and an Android SDK with platform 36. The Gradle wrapper downloads the matching Gradle version.

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug -x exportVersionedDebugApk
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Without `-x exportVersionedDebugApk`, `assembleDebug` also runs the versioned export task, which writes `releases/v<versionName>/AniBasic-<versionName>-debug.apk` and refuses to overwrite an existing file. `releases/` is gitignored and generated APKs are not committed. See [CONTRIBUTING.md](CONTRIBUTING.md) for release artifact rules.

## Credentials

No API secrets are bundled or hardcoded. AniList, MyAnimeList and Kitsu work unauthenticated for catalogue browsing and search. To enable sign-in and sync, copy `secrets.properties.example` to `secrets.properties` (gitignored) or set environment variables prefixed with `ANIBASIC_`. Never commit real credential values.

| Provider | Build-time variable(s) | Notes |
|---|---|---|
| AniList | `ANIBASIC_ANILIST_CLIENT_ID`, optional `ANIBASIC_ANILIST_CLIENT_SECRET`, optional `ANIBASIC_ANILIST_REDIRECT_URI` | Vapour uses its bundled AniList client ID by default; override to use your own. Default redirect: `anibasic://anilist-callback`. |
| MyAnimeList | `ANIBASIC_MAL_CLIENT_ID`, optional `ANIBASIC_MAL_REDIRECT_URI` | Required to enable MyAnimeList browser sign-in. Default redirect: `anibasic://mal-callback`. |
| Kitsu | `ANIBASIC_KITSU_CLIENT_ID`, `ANIBASIC_KITSU_CLIENT_SECRET` | Required for Kitsu credential sign-in. |

The credential names are also supported in `secrets.properties` without the `ANIBASIC_` prefix (for example `ANILIST_CLIENT_ID`, `MAL_CLIENT_ID`, `KITSU_CLIENT_ID`, `KITSU_CLIENT_SECRET`).

## Release signing and GitHub Actions

Release APKs must be signed. `:app:assembleRelease` runs `validateReleaseSigning` and fails with a clear error when signing is not configured, so an unsigned release is never produced silently. Signing values are read from ignored `secrets.properties`, Gradle properties or environment variables:

| Value | Purpose |
|---|---|
| `RELEASE_KEYSTORE_FILE` | Path to the existing release keystore (`anibasic-release.jks`) |
| `RELEASE_KEYSTORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_ALIAS` | Key alias (`anibasic`) |
| `RELEASE_KEY_PASSWORD` | Key password |

Local signed build (with the four values available in the environment):

```powershell
.\gradlew.bat :app:assembleRelease
```

The build runs `exportVersionedReleaseApk`, writing `releases/v<versionName>/AniBasic-<versionName>-release.apk` and refusing to overwrite an existing file. Bump `versionName` and `versionCode` before a new release when that file exists; `releases/` is gitignored.

[.github/workflows/build-apk.yml](.github/workflows/build-apk.yml) runs unit tests and builds the debug APK on pushes to `main` and `anibasic-2.0-overhaul` and on pull requests to `main`, using Temurin JDK 17. On manual **Run workflow** (`workflow_dispatch`), the **Signed release APK (manual)** job runs after the debug job succeeds. It uses repository secrets:

- `RELEASE_KEYSTORE_BASE64`
- `RELEASE_KEYSTORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

The release job decodes the keystore to `$RUNNER_TEMP/anibasic-release.jks`, builds the signed release with `-x exportVersionedReleaseApk`, verifies signature, application ID and version with `apksigner`/`aapt2`, uploads the APK and SHA-256 as an Actions artifact, and removes the decoded keystore. CI does not write into `releases/` and does not bump the version.

Provider credentials are optional for CI builds and can be configured as GitHub Actions secrets using the same `ANIBASIC_*` names listed in [Credentials](#credentials). The release build keeps the existing signing identity; do not generate a replacement keystore as part of routine development.

## Repository layout

```text
app/                  Android application module
  schemas/            Room v5 schema
  src/main/           Kotlin sources, manifest, resources and fonts
  src/test/           Unit, Robolectric, Room and presentation tests
docs/                 Gilded Night design system and font licences
gradle/               Version catalog and Gradle wrapper
.github/workflows/    CI debug and manual signed-release builds
```

See [CONTRIBUTING.md](CONTRIBUTING.md) for development and release contribution rules.
