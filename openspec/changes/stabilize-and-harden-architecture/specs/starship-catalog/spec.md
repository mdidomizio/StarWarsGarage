# Spec Delta

## Purpose

Lets users browse, search and refresh the complete list of starships, with or without a network connection.

## ADDED Requirements

### Requirement: Browse the complete catalog
The system SHALL show every starship provided by the catalog source, ordered by name.

#### Scenario: First open with a connection
- **WHEN** the user opens the catalog for the first time while online
- **THEN** a loading indicator is shown, followed by the list ordered by name
- **AND** scrolling to the end reaches the last starship of the source

#### Scenario: Card types
- **WHEN** a starship has technical data available
- **THEN** it is shown as an extended card, and otherwise as a basic card

### Requirement: Use the catalog offline
The system SHALL show the last successfully loaded catalog when the source cannot be reached.

#### Scenario: Offline with saved data
- **WHEN** the user opens the catalog offline after an earlier successful load
- **THEN** the saved list is shown and can be searched

#### Scenario: Offline without saved data
- **WHEN** the user opens the catalog offline and nothing was ever loaded
- **THEN** an error message with a retry action is shown

### Requirement: Search by name
The system SHALL filter the complete catalog by a case-insensitive part of the starship name.

#### Scenario: Match outside the visible part
- **WHEN** the user searches for a starship they have not scrolled to
- **THEN** the starship appears in the results

#### Scenario: Special characters
- **WHEN** the user searches for `%` or `_`
- **THEN** only names containing that character are shown

#### Scenario: No match
- **WHEN** no name matches the search
- **THEN** a message says that no starship was found and the search field stays available

#### Scenario: Rotation during a search
- **WHEN** the device is rotated while a search is active
- **THEN** the search text and the filtered list both remain

### Requirement: Refresh safely
The system SHALL let users refresh the catalog by pulling down, and MUST keep saved data if the refresh fails or returns no starships.

#### Scenario: Successful refresh
- **WHEN** the user pulls to refresh while online
- **THEN** the list shows the source's current data

#### Scenario: Failed refresh
- **WHEN** a refresh fails or returns an empty list
- **THEN** the saved list stays visible and the user is told that the refresh failed
