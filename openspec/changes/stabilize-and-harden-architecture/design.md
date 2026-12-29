# Design

## Context

See [proposal.md](proposal.md) for motivation and [review.md](review.md) for the findings (IDs such as B1 refer to it).

Facts that shape the approach, checked against the live services on 2026-12-29:

- The catalog has 267 items. One request with `limit=500` returned all of them.
- Responses carry `info.total`, `page`, `limit`, `next` and `prev`. A page past the end returns page 1 again, so only `next == null` marks the end.
- An unknown ID returns HTTP 200 with body `null`.
- Database versions: 1 on `main` (favorites only), 2 and 3 on `refactoring`. No schema files were exported.
- `main` builds; `refactoring` stops at `compileDebugKotlin`.

## Goals / Non-Goals

**Goals:**
- One source of truth: screens read starships from Room, the network only fills Room.
- Each phase compiles, passes its tests and can be merged or reverted on its own.
- Fewer moving parts than today.

**Non-Goals:**
- Use-case classes, extra modules or generic base classes. The app is too small to benefit.
- Upgrading SDK levels or major libraries.

## Decisions

### D1. Full sync into Room, no RemoteMediator
The repository downloads the catalog, then replaces the table in one transaction. Paging 3 reads from Room, and the same query serves browsing and search.

- *Why:* search must cover all starships, and a mediator only stores pages already scrolled. The data is small and rarely changes. Favorites, the daily starship and offline use all get their data from the same table.
- *Alternative:* finish the `RemoteMediator`. It needs remote keys, sorts by name while the API pages in its own order, and search would still be incomplete.
- *Limit:* if the catalog grew to many thousands of items, revisit this choice behind the same repository interface.

Rules for the sync:
- Follow `info.next` until it is null, with a fixed page cap as a safety stop.
- An empty result counts as a failure and never clears the table.
- A mutex prevents parallel syncs. A sync runs when the catalog opens, on pull to refresh, and when Home or favorites find missing data.

### D2. Real migrations to version 4
Version 4 contains `favorite_starships` and `starship_items` without the `page` column. Migrations 1→4, 2→4 and 3→4 leave favorites untouched, drop `remote_keys` and the cached `starship_items` if present, and create the new table. Cached data is reloaded by the next sync.

`fallbackToDestructiveMigration()` is removed and schema export is turned on.

- *Alternative:* keep the destructive fallback and back favorites up elsewhere. More code and still risky.

### D3. Details read from Room first
The base starship comes from Room, or from the API if it is missing. Technical data is then added from SWAPI. If that request fails, the page shows the base data.

### D4. The detail map names a SWAPI collection
Map values become a small type holding the collection (`starships` or `vehicles`) and the ID. TIE Fighter points to `vehicles/8` and TIE Interceptor to `vehicles/26`. These records have no hyperdrive or MGLT values, so those rows show "N/A".

The two Resistance ships keep pointing at the classic X-wing and Y-wing, because SWAPI has no closer record. The map gets a comment saying so. The map moves to the data layer, and the domain model exposes `hasExtendedDetails`.

### D5. Starship of the day behind a domain interface
`StarshipOfTheDayRepository` owns the rule: same day and saved ID means show that ship; otherwise pick a random row from Room and save it. A failure returns an error and leaves the saved ID alone. The clock is injected so that day changes can be tested. Existing DataStore keys are kept.

### D6. Each screen owns its top bar
Screens render a shared `GarageTopBar(title, onBack, actions)`. `SharedViewModel` and `TopAppBarState` are deleted.

- *Alternative:* keep the shared state but store only plain data. It still needs a way to send clicks back and can still show stale titles.

### D7. Typed errors
Repositories return a small sealed error type (no connection, not found, unknown). Screens map it to string resources. A single helper wraps suspend calls and rethrows `CancellationException`.

### D8. Test approach
JVM tests cover almost everything, so they run quickly and need no emulator: hand-written fakes for ViewModels, MockWebServer for API parsing, Robolectric for Room, migrations and a few Compose tests. Old databases for migration tests are created with SQL, since versions 1 to 3 have no exported schema.

### D9. Shrinking comes last
Moshi currently uses reflection, which is fragile with R8. Switch the DTOs to generated adapters first (KSP is already in the build), then enable R8 and smoke test a release build.

## Risks / Trade-offs

- [The catalog host may move again] → Base URLs live in one place, and saved data keeps the app usable offline.
- [Old installs may hold a database that differs from the source history] → Migrations use `IF EXISTS`, and tests cover all three versions.
- [A full sync downloads more than one page] → One small request; skipped automatically when offline.
- [Top bar and navigation changes touch every screen] → Their own phase, checked screen by screen against the README screenshots.
- [R8 can break JSON parsing only in release] → Last phase, separate commit, release smoke test.

## Migration Plan

1. Merge `main` into `refactoring` before any change, so that history and docs match.
2. Do one phase per branch and pull request. Do not start a phase while the previous one is red.
3. After each phase run build, unit tests and lint, then check the five screens.
4. Rollback: revert the phase's pull request. After phase 3 has reached real devices, do not go back to a lower database version; fix forward instead.
5. Before phase 3 is released, install the `main` build with favorites, update to the new build and confirm that they remain.
