# Codebase review

Reviewed on 2026-12-29, branch `refactoring` at `90223e4`. All paths are under
`app/src/main/java/com/example/starwarsgarage/` unless they start with another folder.

## Scorecard

Scores are the reviewer's judgement, not a measurement.

| Area | Score | Why |
|---|---|---|
| Builds and runs | 1/10 | Branch does not compile; the catalog host no longer exists |
| Architecture | 6/10 | Good data/domain/ui split and Hilt setup; several layer leaks |
| Data and offline | 3/10 | Network failures look like empty data; upgrades can wipe favorites |
| Clean code | 5/10 | Small, readable composables; dead code, duplication, hardcoded text |
| Tests | 1/10 | Only the two generated example tests |
| Scalability | 4/10 | One request per favorite, three competing catalog loaders, hardcoded catalog size |
| Release safety | 3/10 | Full HTTP logging in release, no shrinking, no exported DB schema |
| Accessibility | 4/10 | README already lists this as a TODO |

**Baseline:** `main` builds, its unit test passes and lint reports 0 errors (96 warnings).
The breakage is limited to the three commits that exist only on `refactoring`.

## Ratings

- **Critical**: the app cannot be built or used, or user data is lost.
- **High**: a main feature gives a wrong result in normal use.
- **Medium**: wrong in some situations, or makes safe change hard.
- **Low**: polish and hygiene.

Effort: S = a few lines, M = several files, L = a whole layer.
Evidence: **V** = verified by build, live request or git; **R** = found by reading the code, not reproduced on a device.

## Bugs

| ID | Rating | Effort | Evidence | Problem | Fix |
|---|---|---|---|---|---|
| B1 | Critical | M | V | Branch does not compile: 14 errors in `StarshipItemRemoteMediator`, `StarshipRepositoryImpl`, `FavoritesRepositoryImpl`, `StarshipsCatalogViewModel` | Finish the catalog refactor with one loading path (design D1) |
| B2 | Critical | S | V | Catalog host `starwars-databank-server.vercel.app` returns 404 `DEPLOYMENT_NOT_FOUND`. This breaks `main` too | Use `starwars-databank-server.onrender.com`, the host the API's own docs now list |
| B3 | Critical | M | V | `fallbackToDestructiveMigration()` with DB version 1 (`main`) to 3: upgrading deletes all favorites. `di/DatabaseModule.kt:28` | Real migrations that keep `favorite_starships` |
| B4 | High | M | R | Offline, favorites show "Your garage is empty": failed requests are dropped with `getOrNull()`. `data/repository/StarshipRepositoryImpl.kt:147` | Read favorites from Room |
| B5 | High | S | V | API returns `info.total`, but the DTO expects `count` and `pages`. Both are always null, so the unfinished sync would stop after page 1 of 6 | Follow `info.next` |
| B6 | High | S | R | Home loads twice on first open (`init` and `LaunchedEffect`): two random ships, the second replaces the first. `ui/viewmodel/HomeViewModel.kt:30`, `ui/home/HomeScreen.kt:50` | Load once |
| B7 | High | S | R | A network failure while loading today's saved ship picks a new one, so the ship of the day changes. `ui/viewmodel/HomeViewModel.kt:93` | Never replace a valid saved ID because of a failure |
| B8 | High | S | V | TIE Fighter and TIE Interceptor show the TIE Advanced x1's data (SWAPI starship 13). The right records are SWAPI `vehicles/8` and `vehicles/26` | Let the map point at either SWAPI collection |
| B9 | Medium | S | R | Details page keeps the previous screen's top bar, with no back button, while loading or on error. `ui/pdp/StarshipPdpScreen.kt:46` | Show the back button in every state |
| B10 | Medium | S | R | After rotation the search box is empty but the list is still filtered. `ui/catalog/StarshipsCatalogScreen.kt:59` | Use the ViewModel's query as the only source |
| B11 | Medium | S | R | Image spinner never stops when an image is missing or fails. `ui/pdp/StarshipImage.kt:36`, `ui/home/DriverShowstopper.kt:78` | Loading, success and error states |
| B12 | Medium | S | R | About links can crash when no app can open them. `ui/about/AboutScreen.kt:61` | Catch `ActivityNotFoundException` and show a message |
| B13 | Medium | S | R | `catch (e: Exception)` around suspend calls also swallows coroutine cancellation (repositories and ViewModels) | Rethrow `CancellationException` |
| B14 | Medium | S | R | Each details retry can start another favorites collector while an old one is active. `ui/viewmodel/StarshipPdpViewModel.kt:51` | One combined state flow |
| B15 | Medium | S | R | Home content does not scroll, so it can be cut off in landscape or with large fonts. `ui/home/HomeScreen.kt:65` | Make it scrollable |
| B16 | Low | S | R | Favorite toggle reads, then writes, without a transaction; fast double taps can race. `data/repository/FavoritesRepositoryImpl.kt:22` | Room `@Transaction` |
| B17 | Low | S | V | Unknown ship ID returns HTTP 200 with body `null`, which surfaces as a raw exception message | Map to "not found" |
| B18 | Low | S | R | Search adds `%` in both repository and DAO, and does not escape `%` or `_` | One escaped query |

## Architecture and scalability

| ID | Rating | Effort | Evidence | Problem | Fix |
|---|---|---|---|---|---|
| A1 | High | L | V | Three catalog loaders exist at once: `StarshipPagingSource`, `StarshipItemRemoteMediator` and the full sync | Keep one: full sync into Room |
| A2 | High | M | R | Favorites make one to two requests per ship on every change | One Room query |
| A3 | High | M | V | No real tests, so no refactor is safe | Tests land with each phase |
| A4 | Medium | M | R | `SharedViewModel` stores composables that capture `NavController`; it outlives the Activity, so it can leak it | Each screen owns its top bar; delete the ViewModel |
| A5 | Medium | S | V | `HomeViewModel` depends directly on `data.local.ShowstopperDataStoreManager` | Domain interface |
| A6 | Medium | S | V | Domain `Starship` has Moshi JSON annotations and unused `isFavourite` | Plain Kotlin model |
| A7 | Medium | S | V | UI reads `STARSHIP_ID_MAP` directly, duplicated in catalog and favorites | `hasExtendedDetails` on the model |
| A8 | Medium | S | V | Catalog size `267` hardcoded for the random pick | Pick from Room |
| A9 | Medium | S | R | ViewModels build English messages and show raw exception text | Typed errors, mapped to string resources |
| A10 | Low | S | V | Screens receive `NavController` | Pass navigation callbacks |

## Security and release

| ID | Rating | Effort | Evidence | Problem | Fix |
|---|---|---|---|---|---|
| S1 | Medium | S | V | Full HTTP bodies are logged in release builds. `di/NetworkModule.kt:38` | Debug builds only |
| S2 | Medium | S | V | `Timber.DebugTree` is planted in release. `StarWarsGarageApp.kt:13` | Debug builds only |
| S3 | Medium | M | V | Release build has no shrinking (`isMinifyEnabled = false`) | Enable R8 last, with a release smoke test |
| S4 | Medium | S | V | `exportSchema = false`, so migrations cannot be checked | Export and commit schemas |
| S5 | Low | S | V | Backup rules exclude a table name, not a file, and backup is off anyway | Remove the dead rules or decide to back up favorites |

No secrets were found in the tracked build and source files reviewed. Both APIs use HTTPS.

## Clean code and tooling

| ID | Rating | Effort | Evidence | Problem | Fix |
|---|---|---|---|---|---|
| C1 | Medium | S | V | Version catalog disagrees with the build: AGP 8.13.1 vs 8.3.0, Hilt 2.57.1 vs 2.51, KSP 1.0.21 vs 1.0.28 | One source, keeping the versions really in use |
| C2 | Medium | S | V | `StarshipImage` and `BaseImage` are near copies | One image composable |
| C3 | Medium | M | V | Hardcoded UI text: navigation labels, "Driver of the Day", "N/A", "Collapse", "Decorative" | String resources |
| C4 | Medium | S | R | Decorative images are announced as "Decorative"; the favorite button does not say its state | Null description; state description |
| C5 | Low | S | V | Material 2 and 3 are mixed (search field, pull to refresh) | Material 3 only |
| C6 | Low | S | R | `collectAsState` keeps collecting in the background | `collectAsStateWithLifecycle` |
| C7 | Low | S | V | Dead code, unused imports, commented blocks, `Log` next to Timber, `printStackTrace` | Remove |
| C8 | Low | S | V | `.kotlin/errors` log and a stray `mipmap-hdpi/mipmap-mdpi` folder are tracked | Remove and ignore |
| C9 | Low | S | V | Driver card is clickable but does nothing | Not clickable until the feature exists |
| C10 | Low | S | V | `refactoring` lacks 7 `main` commits (README and screenshots); About version is hardcoded | Merge `main`; use the build version |

## What is already good

- Clear data, domain and UI packages with repository interfaces and Hilt bindings.
- Favorites come from a single ID set, so list items do not go stale.
- UI states are sealed types, and composables are small and focused.
- All 22 names in the detail map exist in the live catalog, and all 267 items have every field.
