# Project: Vapour

A native Android app (Kotlin, Jetpack Compose, Material 3) that shows my AniList
PLANNING list (about 206 anime) with sharp posters and a dynamic design.

- AniList username: `kusokohei`
- API: AniList GraphQL, public, no login or key needed: `https://graphql.anilist.co`
- Package name stays `com.example.myapplication`. Do not rename it.
- I am a beginner. I cannot run Gradle locally. GitHub Actions builds the app
  after I push, and I install the APK on my phone to test.

## Rules for the AI (read every time)

1. Do ONE step at a time. Only do the step I name. Never start the next one.
2. The build must compile. No half-finished code, no TODOs that break the build.
3. Do not touch `.github/workflows/build.yml` or the Gradle wrapper.
4. Keep new libraries to the minimum. Use only the ones named in the step.
   Add versions in `gradle/libs.versions.toml` and use stable, widely used versions.
   Do not invent APIs. If unsure something exists in a library, say so.
5. Prefer simple code a beginner can follow. Short comments on non-obvious parts.
6. When done, tell me: (a) the list of files you created or changed, (b) what I
   should see on my phone, (c) a suggested commit message. Keep it short.
7. If I paste a build error, fix ONLY that error. Do not refactor anything else.

## Design direction

- Dark theme first. Poster-first: big, sharp cover art is the hero of the app.
- Rounded corners, generous spacing, smooth motion. Clean, modern, not cluttered.
- Use each anime's `coverImage.color` (a hex colour from AniList) as an accent
  or placeholder so the app feels dynamic.

## AniList data (use this query shape)

```graphql
query ($user: String) {
  MediaListCollection(userName: $user, type: ANIME, status: PLANNING) {
    lists {
      entries {
        media {
          id
          title { romaji english }
          coverImage { extraLarge large color }
          bannerImage
          genres
          averageScore
          episodes
          format
          seasonYear
          description(asHtml: false)
        }
      }
    }
  }
}
```

Variables: `{"user": "kusokohei"}`. Request it with a POST (JSON body with `query`
and `variables`). Use `coverImage.extraLarge` for posters so they stay sharp.

## Steps

### A1. Data layer + proof it works
- Add INTERNET permission to `AndroidManifest.xml`.
- Use OkHttp for the request and `org.json` (built into Android) to parse. No
  extra JSON libraries.
- Create a data class `Anime` and a repository that fetches the PLANNING list,
  merging all `lists` into one flat list. Prefer the English title, fall back
  to romaji.
- Create a ViewModel with a state: Loading, Error(message), Success(list).
- UI: just show text like "Loaded 206 anime" (or the error). Nothing fancy.
- Done when: the phone shows the correct number of anime.

### A2. List screen
- Show the anime as a scrolling list (LazyColumn): title, format, episodes.
- Add Coil (Compose) and show a small cover image on each row.
- Done when: I can scroll through all titles with small covers.

### A3. Poster grid (the big visual jump)
- Replace the list with a poster grid (LazyVerticalGrid, adaptive columns, 2:3
  poster ratio, rounded corners, `extraLarge` covers).
- While loading, show a placeholder filled with the anime's `coverImage.color`.
- Title under or overlaid on the poster, readable on dark.
- Done when: the home screen looks like a poster wall.

### A4. Detail screen
- Tapping a poster opens a detail screen: banner or big cover, title, score,
  genres, episodes, season year, description.
- Back button returns to the grid. Keep navigation simple.

### A5. Search, sort, filter
- Search box by title. Sort by title, score, year. Filter by genre chips.

### A6. Dynamic design
- Material 3 dark theme with a custom colour scheme. Use each anime's
  `coverImage.color` as an accent on its detail screen.
- Smooth transitions and small animations (item appear, press feedback).

### A7. Polish
- Cache the last successful list on the device so the app opens instantly and
  works offline, then refresh in the background.
- Proper loading and error screens with a retry button.
- Set the app name to "Vapour" in `strings.xml`.
