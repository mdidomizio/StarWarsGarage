# Spec Delta

## Purpose

Lets users keep a personal garage of favorite starships that survives restarts, app updates and lost connections.

## ADDED Requirements

### Requirement: Add and remove favorites
The system SHALL let users add or remove a favorite from the catalog, the details page and the garage, and show the new state on all of them.

#### Scenario: Add from the catalog
- **WHEN** the user taps the rocket icon on a starship that is not a favorite
- **THEN** the icon shows it as a favorite and it appears in My Garage

#### Scenario: Fast repeated taps
- **WHEN** the user taps the icon twice quickly
- **THEN** the starship ends in its original state

### Requirement: Keep favorites across updates
The system MUST preserve all favorites when the app is updated from any earlier database version.

#### Scenario: Update from an earlier version
- **WHEN** a user with favorites updates from database version 1, 2 or 3
- **THEN** the same favorites are present after the update

### Requirement: Show favorites offline
The system SHALL show saved favorites without a network connection and MUST NOT present a loading failure as an empty garage.

#### Scenario: Offline with favorites
- **WHEN** the user opens My Garage offline with favorites that were loaded before
- **THEN** those favorites are shown, ordered by name

#### Scenario: Favorites without loaded data
- **WHEN** favorites exist but their starship data was never loaded and loading fails
- **THEN** an error message with a retry action is shown

#### Scenario: Empty garage
- **WHEN** the user has no favorites
- **THEN** the empty garage message is shown
