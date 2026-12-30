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

# Build the shrunken release APK (unsigned)
./gradlew assembleRelease
```

Unit tests run on the JVM, without an emulator. Robolectric covers Room, DataStore and the Compose screens (`ScreensTest`), and MockWebServer covers the APIs. Shared fakes are in `TestFakes.kt`. The first run downloads Robolectric's Android runtime.

**Release builds** are shrunk with R8 and write nothing to the log. Unit tests do not run shrunken code, so after changing a network interface, a library or `proguard-rules.pro`, install a release build and check that the catalog and details load. Every JSON class needs `@JsonClass(generateAdapter = true)`.

**Versions** of all plugins and libraries are in `gradle/libs.versions.toml`.

Open in Android Studio and use Run > Run 'app' to launch on a device/emulator.

## Architecture

Clean architecture with three layers: `data`, `domain`, `ui`. DI is handled by Hilt throughout.

### Data Layer

**Two remote APIs** are used together and bridged via `STARSHIP_ID_MAP`:
- `StarshipApi` → `https://starwars-databank-server.onrender.com/api/v1/vehicles` — provides basic starship info (id, name, description, image). This is the catalog source.
- `StarshipVehicleDetailsApi` → `https://swapi.info/api/` — provides technical details (model, crew, hyperdrive rating, etc.). Only queried for the PDP screen. A record is in its `starships` or `vehicles` collection.

The `STARSHIP_ID_MAP` in `data/remote/STARSHIP_ID_MAP.kt` maps a starship name (from the first API) to its `SwapiRecord` (collection and ID) in the second API. Only starships present in this map get extended detail cards and full detail pages; the UI sees this as `Starship.hasExtendedDetails`.

**Room database** (`StarWarsDatabase`) is at version 4 and has two entities:
- `StarshipItemEntity` — cached catalog items (populated by `StarshipRepository.syncCatalog()`)
- `FavoriteStarshipEntity` — user-saved favorites

Favorites are user data, so never add `fallbackToDestructiveMigration()`. Every schema change needs a new version, a migration in `Migrations.kt`, a test in `FavoritesDatabaseTest`, and the exported schema from `app/schemas` committed.

`getStarshipsByIds()` reads favorites from Room. It syncs only when a starship is missing, and fails only when it has nothing to show.

**Catalog loading:** `syncCatalog()` downloads the whole catalog and replaces the `starship_items` table in one transaction. A failed or empty download leaves the saved data untouched. The UI only reads from Room, through Paging 3 and `StarshipDao.pagingSource(query)`, which serves both browsing and search.

**DataStore** (`ShowstopperDataStoreManager`) saves the "starship of the day" ID and its local date, as a day number. `StarshipOfTheDayRepository` owns the rule: one random starship from Room per local day, never replaced because of a loading failure. Its `Clock` is injected so that tests can change the day.

**Details** come from Room first, or from the catalog API if the starship is not saved. They are a flow: the starship is shown at once and technical data is added when it loads; without it the page still shows the image and description.

**Errors:** wrap suspend calls in repositories in `resultOf`. It returns failures as `GarageError` and never swallows cancellation. Home, PDP and Favorites turn them into text with `GarageError.messageRes()`.

### Domain Layer

`StarshipRepository`, `StarshipOfTheDayRepository` and `FavoritesRepository` interfaces defined here. The `Starship` domain model aggregates fields from both APIs; `hasExtendedDetails` says that swapi.info has a record for it, and `isPdpLoaded` is `true` only when that data was successfully merged. `domain` knows nothing about JSON or the `data` layer, and `ui` imports nothing from `data`.

### UI Layer

Five screens with their own ViewModels, all wired via `AppNavigation`:

| Screen | Route | ViewModel |
|---|---|---|
| Home | `home_screen` | `HomeViewModel` |
| Catalog | `catalog_screen` | `StarshipsCatalogViewModel` |
| PDP | `pdp_route/{starshipId}` | `StarshipPdpViewModel` |
| Favorites | `favorites_screen` | `FavoritesViewModel` |
| About | `about_screen` | — |

**Shared parts:** each screen shows its own `GarageTopBar` in every state (Home has none). `GarageImage` handles loading and failed images, and `StarshipCard` picks the basic or extended card. All visible text is in `strings.xml`.

**Navigation:** `Screen` defines the routes. Screens get callbacks, never the `NavController`. `openTab` saves and restores each tab, and closes PDP first, because it would otherwise be restored in place of the tab.

**Catalog search** is driven by a `_searchQuery: MutableStateFlow<String>` in `StarshipsCatalogViewModel`, debounced 300ms, fed into `starshipRepository.getStarshipsStream(query)`. The Paging stream is rebuilt via `flatMapLatest` on every distinct query change.

**Favorites** are tracked by ID only in the catalog. The `CatalogUiState.favoriteIds: Set<String>` is used because the paged items do not know whether they are favorites.

### DI Modules

- `AppModule` — Moshi, `Clock`
- `NetworkModule` — OkHttpClient, two `@Qualifier`-distinguished Retrofit instances (`@StarshipRetrofit`, `@StarshipVehicleDetailsRetrofit`)
- `DatabaseModule` — Room database, DataStore
- `RepositoryModule` — binds repository interfaces to implementations
