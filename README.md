<div align="center">

<img src="docs/vapour-mark.svg" alt="Vapour flower logo" width="144" height="144">

<h1 align="center">Vapour</h1>

<p><strong style="font-size: 1.3em;">An AniList planning app to lower your backlog and to make you watch shows that are in your watchlist.</strong></p>

<p><strong style="font-size: 1.05em;">Offline-first anime discovery, tracking and airing calendar for Android.</strong></p>
<p><strong>An AniList planning app to lower your backlog and make you watch shows that are in your watchlist.</strong></p>

<p><sub>AniList · MyAnimeList · Kitsu — one library, wrapped in Gilded Night.</sub></p>

<img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white&style=for-the-badge">
<img alt="Version 2.7.5" src="https://img.shields.io/badge/Version-2.7.5-F2CE7A?style=for-the-badge&labelColor=0B0E12">
<img alt="Kotlin 2.2" src="https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white&style=for-the-badge">
<img alt="Jetpack Compose" src="https://img.shields.io/badge/Compose-Material%203-4FB7E8?logo=jetpackcompose&logoColor=white&style=for-the-badge">

<br><br>

<a href="#preview"><img src="https://img.shields.io/badge/PREVIEW-E8B86D?style=for-the-badge" alt="Preview"></a>
<a href="#features"><img src="https://img.shields.io/badge/FEATURES-7B6CF6?style=for-the-badge" alt="Features"></a>
<a href="#gilded-night"><img src="https://img.shields.io/badge/DESIGN-4FB7E8?style=for-the-badge" alt="Design"></a>
<a href="#build"><img src="https://img.shields.io/badge/BUILD-F59E6C?style=for-the-badge" alt="Build"></a>
<a href="#setup"><img src="https://img.shields.io/badge/SETUP-5BBFA3?style=for-the-badge" alt="Setup"></a>

</div>

---

## Preview

<div align="center">

<table>
  <tr>
    <td align="center" width="25%">
      <a href="docs/screenshots/01-discover.svg"><img src="docs/screenshots/01-discover.svg" alt="Vapour Discover screen with hero, Continue Watching and seasonal rails" width="100%"></a>
      <br><br>
      <strong>Discover</strong><br>
      <sub>Hero, rails and Continue Watching.</sub>
    </td>
    <td align="center" width="25%">
      <a href="docs/screenshots/02-details.svg"><img src="docs/screenshots/02-details.svg" alt="Vapour Details screen with progress, actions and related titles" width="100%"></a>
      <br><br>
      <strong>Details</strong><br>
      <sub>Progress, actions and related titles.</sub>
    </td>
    <td align="center" width="25%">
      <a href="docs/screenshots/03-library.svg"><img src="docs/screenshots/03-library.svg" alt="Vapour Library screen with stats, filters and a poster grid" width="100%"></a>
      <br><br>
      <strong>Library</strong><br>
      <sub>Stats, filters and offline status.</sub>
    </td>
    <td align="center" width="25%">
      <a href="docs/screenshots/04-calendar.svg"><img src="docs/screenshots/04-calendar.svg" alt="Vapour Calendar screen with weekly airing schedule" width="100%"></a>
      <br><br>
      <strong>Calendar</strong><br>
      <sub>Airing schedule in local time.</sub>
    </td>
  </tr>
</table>

</div>

> [!NOTE]
> UI concept preview of the Gilded Night interface. Real screens render your own library data.

---

## Features

| | |
| --- | --- |
| 🧭 **Discover** | Hero, Continue Watching, trending, seasonal and For You rails. |
| 🔎 **Search** | AniList, MyAnimeList and Kitsu with filters, genres and live badges. |
| 📚 **Library** | Offline-first Room library with stats, sorting and grid/list views. |
| 🎯 **Watch Plan** | Daily picks from your AniList Planning list, one-tap episode logging, drop triage and a backlog queue. |
| ⏳ **Backlog Buster** | Shows how many Planning titles are waiting, suggests one at random, and can move it to Watching. |
| 🗓️ **Calendar** | Month, Week and Upcoming views with next-episode countdown. |
| 🎬 **Details & credits** | Artwork, synopsis, trailers, characters, staff and studios. |
| ✨ **For You & collections** | On-device recommendations and custom collections with covers. |
| 🔔 **Alerts & activity** | Airing and watchlist reminders, quiet hours, streaks and stats. |
| 🎨 **Appearance** | Themes, accents, motion and layout controls. |

---

## Gilded Night

<p align="center"><img src="docs/gilded-night-palette.svg" width="760" alt="Gilded Night palette: Canvas #0B0E12, Surface #151E28, Gold #F2CE7A, Porcelain #F4F2EC, Muted #AAB3BE, Success #72C6A1"></p>

<p align="center"><sub>Charcoal canvas · champagne gold accent · selective glass · Poppins + Roboto</sub></p>

<p align="center"><a href="docs/GILDED_NIGHT_DESIGN_SYSTEM.md">Design system</a> · <a href="docs/OFL_Poppins.txt">Poppins licence</a> · <a href="docs/OFL_Roboto.txt">Roboto licence</a></p>

---

## Build

Requires **JDK 17** and **Android SDK platform 36**.

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug -x exportVersionedDebugApk
```

Debug APK → `app/build/outputs/apk/debug/app-debug.apk`

<sub>Kotlin 2.2 · Jetpack Compose · Material 3 · Room 5 · Hilt · Retrofit/OkHttp · WorkManager · Gradle 8.14.3 · min SDK 26</sub>

---

## Setup

<details>
<summary><strong>Provider credentials</strong></summary>

Copy [secrets.properties.example](secrets.properties.example) to ignored `secrets.properties` or set `VAPOUR_*` environment variables. Browsing and search work without credentials.

| Provider | Variables |
| --- | --- |
| AniList | `VAPOUR_ANILIST_CLIENT_ID`, optional `VAPOUR_ANILIST_CLIENT_SECRET`, `VAPOUR_ANILIST_REDIRECT_URI` |
| MyAnimeList | `VAPOUR_MAL_CLIENT_ID`, optional `VAPOUR_MAL_REDIRECT_URI` |
| Kitsu | `VAPOUR_KITSU_CLIENT_ID`, `VAPOUR_KITSU_CLIENT_SECRET` |

Default redirects use `vapour://`. Never commit real credentials.

</details>

<details>
<summary><strong>Signed release &amp; GitHub Actions</strong></summary>

`:app:assembleRelease` refuses to build unsigned. Set `RELEASE_KEYSTORE_FILE`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` locally, or configure `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` as GitHub Actions secrets. The manual **Signed release APK** job builds, verifies and uploads the APK. Full rules: [CONTRIBUTING.md](CONTRIBUTING.md).

</details>

<details>
<summary><strong>Technical identity</strong></summary>

`app.vapour.android` · `vapour.db` · `VapourDatabase` · `vapour://` · `vapour-release.jks` · alias `vapour` · version `2.7.5` (`24`)

</details>

---

<div align="center">

<a href="https://github.com/kusokohei/Vapour"><img src="https://img.shields.io/badge/Star-Vapour-F2CE7A?style=for-the-badge&logo=github&logoColor=white" alt="Star Vapour on GitHub"></a>

<br><br>

<sub>Offline-first anime discovery and tracking for Android.</sub>

</div>
