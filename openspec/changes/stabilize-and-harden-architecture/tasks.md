# Tasks

Finding IDs refer to [review.md](review.md). "Checks pass" means `./gradlew assembleDebug testDebugUnitTest lintDebug` succeeds with no new lint errors.

## 1. Restore a working app (Critical: B1, B2, B5, B17)

- [x] 1.1 Merge `main` into `refactoring` (C10) and verify that the README and screenshots are present and no source file conflicts remain
- [x] 1.2 Add test dependencies (coroutines-test, MockWebServer, Robolectric) and verify that a sample test of each kind runs
- [x] 1.3 Change the catalog host to `starwars-databank-server.onrender.com`, correct the `info` DTO to the live fields, and verify with MockWebServer tests using recorded responses, including the `null` body
- [x] 1.4 Implement the full catalog sync (D1): follow `next`, page cap, mutex, empty result is a failure; verify with tests for several pages, a repeated page 1, an empty result and a failure halfway
- [x] 1.5 Page the catalog from Room with one escaped name query for browse and search (B18); verify with DAO tests for case, `%`, `_` and empty query
- [x] 1.6 Delete `StarshipPagingSource`, `StarshipItemRemoteMediator`, `getAllStarships` and the unimplemented interface method (A1); verify that checks pass
- [x] 1.7 Connect the catalog screen to sync and paging, including loading, error, no-match and failed-refresh states; verify with ViewModel tests and by browsing, searching and refreshing on an emulator
- [x] 1.8 Update the catalog section of `CLAUDE.md` and verify that it names no deleted class

## 2. Add a safety net for current behavior (High: A3)

- [x] 2.1 Add ViewModel tests with fakes for Favorites, Details and Home covering today's correct behavior; verify that they pass
- [x] 2.2 Add Compose tests that open each of the five screens; verify that they pass on the JVM
- [x] 2.3 Document the test commands in `CLAUDE.md` and verify that each runs as written

## 3. Protect user data (Critical and High: B3, B4, A2, S4, B16)

- [x] 3.1 Turn on schema export, create database version 4 (D2) and verify that the schema file is generated and tracked
- [x] 3.2 Add migrations from versions 1, 2 and 3 and remove the destructive fallback; verify with tests that favorites survive from each version
- [x] 3.3 Load favorites with one Room query, syncing only when data is missing, and report failures as errors; verify with tests for offline, missing data and empty garage
- [x] 3.4 Make the favorite toggle one transaction and verify with a test for two parallel toggles
- [x] 3.5 Install the `main` build, add favorites, update to the new build and verify that the favorites remain

## 4. Correct Home and Details (High: B6, B7, B8, B13, B14, A5, A8)

- [x] 4.1 Add the suspend-call helper and typed errors (D7) and use them in all repositories; verify with a test that cancellation is rethrown
- [x] 4.2 Add `StarshipOfTheDayRepository` (D5); verify with a fake clock for same day, next day, offline and first open
- [x] 4.3 Make `HomeViewModel` use it and load once; verify with a test that first open chooses exactly one starship
- [x] 4.4 Let the detail map name a SWAPI collection and correct both TIE entries (D4); verify with a test per collection and by opening both ships
- [x] 4.5 Load details from Room first and combine them with favorites in one flow (D3); verify with tests for retry, technical source down and unknown ID

## 5. Clean layer boundaries and screens (Medium: A4, A6, A7, A9, A10, B9 to B12, B15, C2 to C6, C9)

- [x] 5.1 Remove JSON annotations and unused fields from the domain model, add `hasExtendedDetails`, and move the detail map to the data layer; verify that `domain` imports no Moshi and `ui` imports nothing from `data`
- [x] 5.2 Replace `SharedViewModel` with `GarageTopBar` (D6); verify with Compose tests that Details shows a back button while loading and on error
- [x] 5.3 Pass navigation callbacks instead of `NavController`, use one route definition, and save and restore bottom bar state; verify that the catalog scroll position returns
- [x] 5.4 Use the ViewModel's query as the only search state; verify with a state restoration test
- [x] 5.5 Merge the image composables into one with loading, success and error states; verify with a Compose test for a failing image
- [x] 5.6 Move all visible text to string resources and map typed errors to them; verify by searching `ui` for remaining string literals
- [x] 5.7 Handle links that no app can open; verify with a test
- [x] 5.8 Correct accessibility: decorative images, favorite state, scrollable Home, non-clickable driver card; verify with semantics tests and in landscape at the largest font size
- [x] 5.9 Move the search field and pull to refresh to Material 3, remove Material 2, and use lifecycle-aware collection; verify that checks pass and the five screens match the README screenshots
- [x] 5.10 Update the architecture section of `CLAUDE.md` and README and verify that every class they name exists

## 6. Release safety and hygiene (S1 to S3, S5, C1, C7, C8, C10)

- [x] 6.1 Limit HTTP logging and Timber's debug tree to debug builds; verify that a release build logs no network content
- [x] 6.2 Move all dependencies and plugins into the version catalog with the versions now in use; verify that the resolved dependency list is unchanged
- [x] 6.3 Remove dead code, unused imports and resources, the tracked `.kotlin` log and the stray mipmap folder; verify that checks pass with fewer than the 96 baseline lint warnings
- [x] 6.4 Remove the unused backup rules and show the build's version on About; verify on the About screen
- [x] 6.5 Generate Moshi adapters, then enable R8 (D9); verify that a release build loads the catalog, details and favorites

## 7. Final integration check

- [x] 7.1 Run all checks from a clean checkout and verify that they succeed
- [x] 7.2 Walk through every scenario in `specs/` on an emulator, online and offline, and record the result in the pull request

## Workflow follow-up

- Confirm that the Bitrise workflow runs unit tests and lint. Its configuration is not in this repository.
- Archive the change after all phases are merged.
- Plan SDK and library upgrades as a separate change.
