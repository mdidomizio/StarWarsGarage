# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Run Commands

```bash
# Build debug APK
./gradlew assembleDebug

# Run unit tests, debug only (fast) or all variants
./gradlew testDebugUnitTest
./gradlew test

# Run instrumented tests (requires connected device/emulator)
./gradlew connectedAndroidTest

# Run a single unit test class
./gradlew testDebugUnitTest --tests "com.example.starwarsgarage.ui.ScreensTest"

# Lint
./gradlew lint
```

Unit tests run on the JVM, without an emulator. Robolectric covers Room, DataStore and the Compose screens (`ScreensTest`), and MockWebServer covers the APIs. Shared fakes are in `TestFakes.kt`. The first run downloads Robolectric's Android runtime.

Open in Android Studio and use Run > Run 'app' to launch on a device/emulator.

## Architecture

Clean architecture with three layers: `data`, `domain`, `ui`. DI is handled by Hilt throughout.

### Data Layer

**Two remote APIs** are used together and bridged via `STARSHIP_ID_MAP`:
- `StarshipApi` → `https://starwars-databank-server.onrender.com/api/v1/vehicles` — provides basic starship info (id, name, description, image). This is the catalog source.
- `StarshipVehicleDetailsApi` → `https://swapi.info/api/` — provides technical details (model, crew, hyperdrive rating, etc.). Only queried for the PDP screen.

The `STARSHIP_ID_MAP` in `domain/model/STARSHIP_ID_MAP.kt` maps a starship name (from the first API) to its numeric ID in the second API. Only starships present in this map get extended detail cards in the catalog and full detail pages.

**Room database** (`StarWarsDatabase`) is at version 4 and has two entities:
- `StarshipItemEntity` — cached catalog items (populated by `StarshipRepository.syncCatalog()`)
- `FavoriteStarshipEntity` — user-saved favorites

Favorites are user data, so never add `fallbackToDestructiveMigration()`. Every schema change needs a new version, a migration in `Migrations.kt`, a test in `FavoritesDatabaseTest`, and the exported schema from `app/schemas` committed.

`getStarshipsByIds()` reads favorites from Room. It syncs only when a starship is missing, and fails only when it has nothing to show.

**Catalog loading:** `syncCatalog()` downloads the whole catalog and replaces the `starship_items` table in one transaction. A failed or empty download leaves the saved data untouched. The UI only reads from Room, through Paging 3 and `StarshipDao.pagingSource(query)`, which serves both browsing and search.

**DataStore** (`ShowstopperDataStoreManager`) persists the "starship of the day" ID and the last fetch timestamp to avoid re-fetching on every app open.

### Domain Layer

`StarshipRepository` and `FavoritesRepository` interfaces defined here. The `Starship` domain model aggregates fields from both APIs; `isPdpLoaded` is `true` only when detail data from swapi.info was successfully merged.

### UI Layer

Five screens with their own ViewModels, all wired via `AppNavigation`:

| Screen | Route | ViewModel |
|---|---|---|
| Home | `home_screen` | `HomeViewModel` |
| Catalog | `catalog_screen` | `StarshipsCatalogViewModel` |
| PDP | `pdp_route/{starshipId}` | `StarshipPdpViewModel` |
| Favorites | `favorites_screen` | `FavoritesViewModel` |
| About | `about_screen` | — |

**`SharedViewModel`** is scoped to `MainActivity` and manages `TopAppBarState` (title visibility, etc.). Each screen sets its own top bar state via `LaunchedEffect`.

**Catalog search** is driven by a `_searchQuery: MutableStateFlow<String>` in `StarshipsCatalogViewModel`, debounced 300ms, fed into `starshipRepository.getStarshipsStream(query)`. The Paging stream is rebuilt via `flatMapLatest` on every distinct query change.

**Favorites** are tracked by ID only in the catalog. The `CatalogUiState.favoriteIds: Set<String>` is used for recomposition rather than `starship.isFavourite` on the paged item (which would be stale).

### DI Modules

- `AppModule` — Moshi
- `NetworkModule` — OkHttpClient, two `@Qualifier`-distinguished Retrofit instances (`@StarshipRetrofit`, `@StarshipVehicleDetailsRetrofit`)
- `DatabaseModule` — Room database
- `RepositoryModule` — binds repository interfaces to implementations
