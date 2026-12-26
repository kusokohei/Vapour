# Contributing to Vapour

## Technical identity — do not change casually

Repository migration and branding updates must keep these identifiers intact so existing installations, local databases and release signatures remain valid:

- Application ID / namespace: `app.anibasic.android`
- Room database name and schema name: `anibasic.db` / `AniBasicDatabase`
- OAuth redirect scheme: `anibasic://`
- Release keystore file: `anibasic-release.jks`
- Release key alias: `anibasic`
- Version: `2.7.5` (versionCode `24`); bump only when preparing a new release

Do not perform package renames, regenerate signing keys or bulk-rename database/data-store identifiers without an explicit migration plan.

## Development setup

- JDK 17 (Gradle 8.14.3, AGP 8.11.1, Java 17 target)
- Android SDK platform 36
- Optional provider credentials: copy `secrets.properties.example` to `secrets.properties` (gitignored) or set `ANIBASIC_*` environment variables. Never commit real credential values.

## Checks before opening a pull request

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug -x exportVersionedDebugApk
```

Keep changes focused, preserve existing screens and data migrations, and add or update tests when behaviour changes.

## Release and APK rules

- Never overwrite an existing APK or place multiple versions in one release folder.
- Versioned exports go to `releases/v<versionName>/AniBasic-<versionName>-<buildType>.apk` (the `AniBasic-` prefix is retained technical naming).
- If `releases/v<versionName>/AniBasic-<versionName>-<buildType>.apk` already exists, bump `versionName` and `versionCode` in `app/build.gradle.kts` before exporting a new build.
- `releases/` and `ci-artifacts/` are gitignored; do not commit generated APKs, AABs, build outputs or signing files.
- Release signing requires `RELEASE_KEYSTORE_FILE`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` from ignored local configuration or environment variables. Missing signing fails `:app:assembleRelease` by design.

## GitHub Actions secrets

Configure these repository secrets in GitHub (Settings → Secrets and variables → Actions). Values are never transferred automatically between repositories and must never be printed, pasted into issues or committed:

| Secret | Required for | Notes |
|---|---|---|
| `RELEASE_KEYSTORE_BASE64` | Signed release APK | Base64 of the existing `anibasic-release.jks` |
| `RELEASE_KEYSTORE_PASSWORD` | Signed release APK | Keystore password |
| `RELEASE_KEY_ALIAS` | Signed release APK | `anibasic` |
| `RELEASE_KEY_PASSWORD` | Signed release APK | Key password |
| `ANIBASIC_MAL_CLIENT_ID` | MyAnimeList sign-in | Optional for debug builds; required for MAL sign-in |
| `ANIBASIC_ANILIST_CLIENT_ID` | AniList override | Optional; bundled client ID works by default |
| `ANIBASIC_ANILIST_CLIENT_SECRET` | AniList override | Optional |
| `ANIBASIC_ANILIST_REDIRECT_URI` | AniList override | Optional; default `anibasic://anilist-callback` |
| `ANIBASIC_MAL_REDIRECT_URI` | MyAnimeList override | Optional; default `anibasic://mal-callback` |
| `ANIBASIC_KITSU_CLIENT_ID` | Kitsu sign-in | Optional for builds; required for Kitsu sign-in |
| `ANIBASIC_KITSU_CLIENT_SECRET` | Kitsu sign-in | Optional for builds; required for Kitsu sign-in |

Only the four `RELEASE_*` secrets are required for the signed release workflow. Provider secrets are optional at build time and only needed for the corresponding sign-in/sync features. Never commit keystores, `secrets.properties`, `local.properties` or password files.

## Git workflow

- Work on a feature branch and keep pull requests focused.
- Do not force-push shared branches or overwrite existing release artifacts.
- Run `git diff --check` before committing.
