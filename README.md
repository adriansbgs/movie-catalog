# Movie Catalog

[![CI](https://github.com/OWNER/REPO/actions/workflows/ci.yml/badge.svg)](https://github.com/OWNER/REPO/actions/workflows/ci.yml)

<!-- Replace OWNER/REPO in the badge above with the GitHub repository path after creating the repo. -->

An Android app for browsing movies from [TMDB](https://www.themoviedb.org/). Home shows a "New and popular" pager and an endless grid of popular movies. Tapping a movie opens a detail screen with the trailer, the overview and user reviews. Everything you have seen is cached in Room, so the app still works offline.

Kotlin, Jetpack Compose, MVVM with Clean Architecture layering, Hilt, Retrofit, Room and Paging 3.

## Screenshots

| Home | Hero swiped | Detail |
|---|---|---|
| <img src="docs/screenshots/home.jpg" width="240" alt="Home screen with the New and popular pager and the poster grid"> | <img src="docs/screenshots/home-hero-swiped.jpg" width="240" alt="Home pager on its last page"> | <img src="docs/screenshots/detail.jpg" width="240" alt="Detail screen with trailer hero, title block, genres and overview"> |

| Collapsed bar | Offline, cached | Offline, not cached |
|---|---|---|
| <img src="docs/screenshots/detail-collapsed-bar.jpg" width="240" alt="Detail scrolled down with the collapsed bar and reviews"> | <img src="docs/screenshots/offline-cached.jpg" width="240" alt="Cached detail shown offline with a snackbar"> | <img src="docs/screenshots/offline-not-cached.jpg" width="240" alt="Full-screen offline state with a Try again button"> |

Screenshots were taken on a Pixel 9a emulator with live TMDB data.

This product uses the TMDB API but is not endorsed or certified by TMDB.

## Features

### User stories

| # | Story | How it is covered |
|---|---|---|
| 1 | Main screen shows movie posters in a grid | `HomeScreen`: a `LazyVerticalGrid` with adaptive columns (3 on a phone, more on a tablet or in landscape). Each card has a 2:3 poster, the title and a `2024 · ★ 7.8` line. Above the grid is a swipeable "New and popular" pager (movies released in the last 60 days). |
| 2 | Tapping a movie opens a new screen with its main information | `DetailScreen` via type-safe Navigation Compose. It shows the backdrop, poster, title, year, runtime, rating with vote count, genres and overview. The poster animates from the grid with a shared element transition. |
| 3 | User reviews | The detail screen lists the first page of TMDB reviews (up to 20) with author, avatar or initial, date and rating. Long reviews collapse to 4 lines with "Show more" / "Show less". |
| 4 | YouTube trailer | The official YouTube trailer is picked from TMDB videos (official trailer first, then any trailer). The amber play button opens it in the YouTube app or the browser. A smaller play button stays in the collapsed bar after scrolling. If there is no trailer, the button is hidden and the screen says so. |
| 5 | Endless scrolling | Paging 3 with a `RemoteMediator` loads the next TMDB page as you reach the end of the grid. The footer shows a spinner while loading and "Couldn't load more movies. Try again" if a page fails. |
| 6 | Positive and negative cases | Loading skeletons, offline with and without cache, empty list, bad token (401), movie not found (404), failed page append and unknown errors each have their own screen or message. See [Negative cases handled](#negative-cases-handled). |

### Plus points

| Point | What is in the code |
|---|---|
| Coroutines | Suspend Retrofit calls, Room `Flow`s, `StateFlow` with `stateIn(WhileSubscribed(5_000))` in the view models, and `viewModelScope` for refreshes. A newer detail refresh cancels the older one, so a stale response cannot overwrite fresh data. `CancellationException` is always rethrown. |
| Online-offline storage | Room is the single source of truth. The grid, the "New and popular" pager and every opened movie (with its reviews) are cached. A cached list is shown at once on launch, then refreshed from the network behind it. See [Architecture](#architecture). |
| Unit, UI and integration tests | 74 JVM tests: mappers, the Retrofit client against MockWebServer, the `RemoteMediator` and DAO against an in-memory Room database, the repository, both view models, and Compose UI tests for Home, Detail and navigation (Robolectric). There are no instrumented tests on a device. |
| Clean, readable code | `data`, `domain` and `ui` packages with a one-way dependency rule, use cases per action, no Android `Context` in view models, design tokens in `ui/theme` instead of hard-coded colors and sizes. |
| UI/UX | A written design spec: dark "cinema lobby" theme with one amber accent, Archivo SemiCondensed for titles (the type of movie-poster credits), a parallax trailer hero, a collapsed bar, skeletons shaped like the real layout, content descriptions and 48dp touch targets. Motion follows the system "Remove animations" setting. |

## Architecture

Single Gradle module, layered by package:

```mermaid
flowchart LR
    subgraph ui
        HomeScreen --> HomeViewModel
        DetailScreen --> DetailViewModel
    end
    subgraph domain
        UseCases[Use cases] --> Repo[MovieRepository interface]
        Models[Movie, MovieDetail, Review]
    end
    subgraph data
        RepoImpl[MovieRepositoryImpl] --> TmdbApi[TmdbApi, Retrofit]
        RepoImpl --> MovieDao[MovieDao, Room]
        Mediator[MovieRemoteMediator] --> TmdbApi
        Mediator --> MovieDao
    end
    HomeViewModel --> UseCases
    DetailViewModel --> UseCases
    RepoImpl -. implements .-> Repo
```

`ui` depends on `domain`, `data` implements `domain`, and `domain` depends on nothing Android-specific. Hilt wires the implementation in `di/AppModule.kt`.

### Offline-first with REPLACE

The UI never reads from the network directly. It observes Room, and the network only writes into Room.

```
             observe (Flow / PagingSource)
  UI  <------------------------------------  Room
   |                                          ^
   | refresh / scroll                         | one transaction:
   v                                          | delete old rows, insert new rows
  ViewModel --> use case --> repository --> TMDB API
```

- **Grid:** `Pager` reads `MovieDao.pagingSource()`. `MovieRemoteMediator` fetches TMDB pages. On REFRESH it clears the table and inserts page 1 in a single transaction (REPLACE), so the list is never half old and half new. On APPEND it adds the next page and stores the next page number. If a cache exists, the mediator skips its own initial refresh so the cached grid appears at once, and the screen starts one sync per session behind it.
- **New and popular and Detail:** the repository fetches and then replaces the cached rows (the movie detail plus its reviews) in one transaction. The view model observes the cached row and shows it while the refresh runs. If the refresh fails and there is a cache, the cached content stays and a snackbar says it is offline. If there is no cache, a full-screen error is shown.

### Key libraries

| Area | Library |
|---|---|
| UI | Jetpack Compose (BOM 2026.11.01), Material 3, Navigation Compose 2.10 (type-safe routes), Coil 3 |
| DI | Hilt 2.60 |
| Network | Retrofit 3, OkHttp 5, kotlinx.serialization |
| Storage | Room 2.8 |
| Paging | Paging 3.5 with `RemoteMediator` |
| Tests | JUnit 4, Robolectric, Compose UI test, Turbine, kotlinx-coroutines-test, Paging testing, MockWebServer |
| Build | AGP 9.5, Kotlin 2.4, KSP |

## Setup

1. Create a free account on [themoviedb.org](https://www.themoviedb.org/signup).
2. Go to Settings, then API, and copy the **API Read Access Token** (the long token, not the short "API Key").
3. Add it to `local.properties` in the project root (this file is git-ignored):

   ```properties
   TMDB_TOKEN=your_read_access_token
   ```

4. Open the project in Android Studio, or build from the command line:

   ```bash
   ./gradlew assembleDebug
   ```

Requirements:

- JDK 17.
- Android SDK platform **37.1** (`compileSdk` is 37 with minor API level 1). Install it from the SDK Manager if the build reports a missing platform.
- minSdk 26 (Android 8.0).

If the token is missing or wrong, the app shows "TMDB rejected the API token." instead of crashing.

## Running the tests

```bash
./gradlew testDebugUnitTest
```

All tests run on the JVM (Robolectric for Room and Compose), so no emulator is needed. The HTML report is written to `app/build/reports/tests/testDebugUnitTest/index.html`.

GitHub Actions (`.github/workflows/ci.yml`) runs the same tests plus `assembleDebug` on every push and pull request, without a TMDB token.

## Negative cases handled

| Case | What the user sees |
|---|---|
| First launch, still loading | A skeleton in the shape of the real layout plus a thin amber progress bar |
| Offline, nothing cached (Home) | "You're offline." with how to fix it and a Try again button |
| Offline, cache available (Home or Detail) | Cached content stays on screen, with a snackbar "Offline. Showing movies saved on this device." and Try again |
| Offline, movie never opened (Detail) | "You're offline. This movie hasn't been saved yet." with Try again and a Back button |
| Next page fails while scrolling | Footer "Couldn't load more movies." with Try again; the loaded movies stay |
| TMDB returns an empty list | "No movies right now." with a hint to pull down to refresh |
| Invalid or missing token (HTTP 401) | "TMDB rejected the API token. Check TMDB_TOKEN in local.properties, then rebuild." |
| Movie removed from TMDB (HTTP 404) | "Movie not found." with a Back button |
| Any other error | "Something went wrong." with Try again |
| No trailer | The play button is hidden and the screen says "No YouTube trailer for this movie." |
| No YouTube app and no browser | Snackbar "Couldn't open YouTube." instead of a crash |
| No overview or no reviews | A short line saying TMDB has no synopsis or no reviews yet |
| Missing poster or backdrop | Backdrop falls back to the poster; a missing poster shows a neutral placeholder |
| Rapid repeated taps on a movie | Only one detail screen opens |
| Rotation and process death | Scroll position and expanded text are kept |

## Known limitations

- **The launcher icon is a placeholder**: an "MC" monogram, not a final design.
- **A fresh install fetches page 1 twice.** With an empty cache, the `RemoteMediator` runs its initial refresh and the once-per-session sync also refreshes. Both write the same page through REPLACE, so the result is correct, it is only one extra request.
- **Trailers open in YouTube instead of an embedded player.** Many TMDB trailers block embedding, so an in-app player would fail for a large share of movies. Opening the YouTube app (or the browser) works for all of them.
- Reviews show only the first TMDB page (up to 20 per movie).
- Dark theme only, by design. Posters and backdrops read best on a dark background.
- The cache has no size limit or expiry. Opened movies stay until the app data is cleared.
- No search, favorites or filters. They are not part of the brief.
