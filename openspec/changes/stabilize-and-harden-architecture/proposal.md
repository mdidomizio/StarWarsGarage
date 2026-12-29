# Proposal

## Why

The `refactoring` branch does not compile, and the catalog API host has been shut down, so even `main` can no longer show starships. The review ([review.md](review.md)) also found that favorites can be lost on upgrade and appear empty offline, with no tests to make fixes safe.

## What Changes

- Restore a compiling branch and move to the catalog API's current host.
- Load the whole catalog into the local database, then browse and search it there, including offline.
- Preserve favorites through every database upgrade and show them offline.
- Keep the starship of the day stable for the whole day.
- Show the right technical data for TIE Fighter and TIE Interceptor.
- Give every screen correct loading, error and back behavior, with translated-ready text and better accessibility.
- Tighten layer boundaries, remove duplicate loaders and dead code, and add tests in every phase.
- Stop logging network content in release builds and enable code shrinking.

No feature is removed. The five screens, their routes, visual style and the placeholder driver card stay.

Out of scope: a real driver feature, new screens, visual redesign, multi-module split, and SDK or major library upgrades. Upgrades should be a separate change once tests exist.

## Capabilities

### New Capabilities
- `starship-catalog`: browsing, searching and refreshing the starship list, online and offline
- `starship-details`: description and technical data for one starship
- `garage-favorites`: adding, removing, keeping and showing favorite starships
- `starship-of-the-day`: choosing and showing one starship per day on Home
- `app-shell`: navigation, top bar, error messages, external links, accessibility and release privacy

### Modified Capabilities

None. The project has no existing specs.

## Impact

- **Code:** all of `data`, most ViewModels, all screens' top bars, DI modules. `SharedViewModel`, `StarshipPagingSource`, `StarshipItemRemoteMediator` and the remote keys table are removed.
- **Data:** database version 4, with migrations from versions 1, 2 and 3.
- **APIs:** catalog host changes to `starwars-databank-server.onrender.com`; SWAPI `vehicles/{id}` is used in addition to `starships/{id}`.
- **Dependencies:** test-only additions (coroutines-test, MockWebServer, Robolectric) and `lifecycle-runtime-compose`. Material 2 is removed.
- **Docs:** `CLAUDE.md` and the README architecture notes.
