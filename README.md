<div align="center">
  <img src="docs/vapour-mark.svg" width="112" height="112" alt="Vapour five-petal flower mark" />
  <h1>Vapour</h1>
  <p><strong>Your anime. Your journey.</strong></p>
  <p>An offline-first anime discovery and tracking app for Android.<br/>
  AniList, MyAnimeList and Kitsu behind one library, wrapped in <strong>Gilded Night</strong>.</p>
  <p>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white&style=flat-square" />
    <img alt="Kotlin 2.2" src="https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white&style=flat-square" />
    <img alt="Jetpack Compose" src="https://img.shields.io/badge/Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white&style=flat-square" />
    <img alt="Version 2.7.5" src="https://img.shields.io/badge/version-2.7.5-F2CE7A?style=flat-square&labelColor=0B0E12" />
    <a href="https://github.com/kusokohei/Vapour/actions/workflows/build-apk.yml"><img alt="Build workflow" src="https://github.com/kusokohei/Vapour/actions/workflows/build-apk.yml/badge.svg?branch=main&style=flat-square" /></a>
  </p>
</div>

## What it does

| | |
|:--|:--|
| **Discover** | Featured hero, Continue Watching, trending and seasonal rails, plus a For You feed tuned to your library. |
| **Search** | Debounced search across AniList, MyAnimeList and Kitsu with filters, genre chips, suggestions and live tracking badges. |
| **Library** | Stats, filters, sorting, grid/list views, progress and status badges — offline-first in Room. |
| **Calendar** | Airing schedule in local time with Month, Week and Upcoming views and a next-episode countdown. |
| **Details & credits** | Artwork hero, synopsis, trailers, related titles, characters, staff and studios in one place. |
| **Recommendations & collections** | Explainable on-device picks, plus custom collections with covers, accents and manual ordering. |
| **Notifications & activity** | WorkManager airing and watchlist reminders, quiet hours, streaks and watch-time insights. |
| **Profile & appearance** | Editable profile, connected accounts, sync history, and a studio for themes, accents and motion. |

## Gilded Night

<p align="center"><img src="docs/gilded-night-palette.svg" width="760" alt="Gilded Night palette: Canvas #0B0E12, Surface #151E28, Gold #F2CE7A, Porcelain #F4F2EC, Muted #AAB3BE, Success #72C6A1" /></p>

A calm, nocturnal reading environment: deep charcoal canvas, a restrained champagne-gold accent and selective glass for floating chrome. Poppins for headings and Roboto for body text, both bundled under the SIL Open Font License.

[Design system](docs/GILDED_NIGHT_DESIGN_SYSTEM.md) · [Poppins](docs/OFL_Poppins.txt) · [Roboto](docs/OFL_Roboto.txt)

## Run it

Requires **JDK 17** and **Android SDK platform 36**.

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug -x exportVersionedDebugApk
```

Debug APK → `app/build/outputs/apk/debug/app-debug.apk`. Drop `-x exportVersionedDebugApk` to also export `releases/v<version>/AniBasic-<version>-debug.apk`; existing files are never overwritten.

## Under the hood

| Layer | Stack |
|:--|:--|
| **UI** | Jetpack Compose, Material 3, Navigation Compose, Gilded Night tokens |
| **Data** | Hilt, Room (schema v5), Retrofit + OkHttp + kotlinx.serialization, DataStore, WorkManager |
| **Build** | Kotlin 2.2.0, Gradle 8.14.3, AGP 8.11.1, compile/target SDK 36, min SDK 26 |

Sources live in `app/src/main/java/app/anibasic/android/`; unit, Robolectric, Room and presentation tests in `app/src/test/`.

## Configure

<details>
<summary><strong>Provider credentials</strong></summary>

AniList, MyAnimeList and Kitsu work unauthenticated for browsing and search. Sign-in and sync use your own credentials via ignored `secrets.properties` (copy [secrets.properties.example](secrets.properties.example)) or `ANIBASIC_*` environment variables. No API secrets are bundled.

| Provider | Variables |
|:--|:--|
| AniList | `ANIBASIC_ANILIST_CLIENT_ID`, optional `ANIBASIC_ANILIST_CLIENT_SECRET`, `ANIBASIC_ANILIST_REDIRECT_URI` |
| MyAnimeList | `ANIBASIC_MAL_CLIENT_ID`, optional `ANIBASIC_MAL_REDIRECT_URI` |
| Kitsu | `ANIBASIC_KITSU_CLIENT_ID`, `ANIBASIC_KITSU_CLIENT_SECRET` |

Default redirects use the `anibasic://` scheme. Never commit real credentials.

</details>

<details>
<summary><strong>Signed release &amp; CI secrets</strong></summary>

`:app:assembleRelease` refuses to build unsigned. Provide `RELEASE_KEYSTORE_FILE`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` (`anibasic`) and `RELEASE_KEY_PASSWORD` locally, or set `RELEASE_KEYSTORE_BASE64` plus the password/alias secrets in GitHub Actions. The manual **Signed release APK** job verifies and uploads the APK; it never writes to `releases/` or bumps the version. Full rules: [CONTRIBUTING.md](CONTRIBUTING.md).

</details>

## Identity

Visible brand is **Vapour**; technical identity stays **`app.anibasic.android`** (application ID/namespace), `anibasic.db` / `AniBasicDatabase`, `anibasic://`, signing alias `anibasic`, keystore `anibasic-release.jks` and version **2.7.5** (`24`) so existing installs, local data and release signatures keep working.

<div align="center"><sub>Vapour · anime discovery &amp; tracking · made with Jetpack Compose</sub></div>
