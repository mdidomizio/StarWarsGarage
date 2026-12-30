# Final verification

Done on 2026-12-30 with `main` at `8ff3ebd`.

## Clean checkout

Fresh clone, then `clean assembleDebug testDebugUnitTest testReleaseUnitTest lintDebug assembleRelease`: successful. 73 tests in debug and 73 in release, 0 failures. Lint: 0 errors, 102 warnings. 84 of them only report newer library versions; that number depends on whether Gradle is online (an offline run showed 94 warnings in all).

## Scenarios

Emulator with API 33 and the shrunken release build, signed with a debug key. Method: **E** seen on the emulator, **T** covered by automated tests only, **C** read in the code only.

| Scenario | Result | How |
|---|---|---|
| Return to the catalog | Pass | E |
| Details page loading or failing | Pass | T |
| Network failure | Pass | E |
| No app can open the link | Pass | E |
| Image fails | Pass | E |
| Screen reader on a favorite button | Pass | E, from the accessibility data; no real screen reader |
| Decorative image | Pass | C |
| Home in landscape | Pass | E with text at 130%; T at 200% |
| Release build loads data (private log) | Pass | E |
| Add from the catalog | Pass | E |
| Fast repeated taps | Pass | T |
| Update from an earlier version | Pass | E for database versions 1 and 3; T for 2 |
| Offline with favorites | Pass | E; the order T, see "Fixed after the check" |
| Favorites without loaded data | Pass | E |
| Empty garage | Pass | E |
| First open with a connection | Pass | E; the loading indicator T |
| Card types | Pass | E |
| Offline with saved data | Pass | E |
| Offline without saved data | Pass | E |
| Match outside the visible part | Pass | E |
| Special characters | Pass | E, no name contains one; T with matching names |
| No match | Pass | E |
| Rotation during a search | Pass | E |
| Successful refresh | Pass | E |
| Failed refresh | Pass | E for no connection; T for an empty list |
| Starship with technical data | Pass | E |
| Starship without technical data | Pass | E |
| TIE Fighter | Pass | E |
| TIE Interceptor | Pass | E |
| Technical source unavailable | Pass | E |
| Unknown starship | Pass | T |
| Reopen on the same day | Pass | E |
| New day | Pass | E, by moving the time zone past midnight |
| First open of Home | Pass | E |
| Offline on the same day | Pass | E |
| Nothing available | Pass | E |
| Tap the starship of the day | Pass | E |

## Fixed after the check

My Garage sorted names that start with a small letter after all others: "treadable" came after "Zygerrian Slave Ship". It now ignores case, as the catalog does. The fix is covered by a test and was not seen on the emulator.

## Not checked

A real phone, a real screen reader, and other Android versions.
