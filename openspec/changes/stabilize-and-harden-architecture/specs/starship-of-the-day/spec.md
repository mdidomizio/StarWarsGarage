# Spec Delta

## Purpose

Highlights one randomly chosen starship on the Home screen each calendar day.

## ADDED Requirements

### Requirement: One starship per day
The system SHALL choose one random starship per local calendar day and keep showing it for that whole day.

#### Scenario: Reopen on the same day
- **WHEN** the user returns to Home or restarts the app on the same day
- **THEN** the same starship is shown

#### Scenario: New day
- **WHEN** the user opens Home on a later day
- **THEN** a new starship is chosen from the complete catalog

#### Scenario: First open
- **WHEN** Home is opened for the first time
- **THEN** exactly one starship is chosen and it is not replaced while the screen loads

### Requirement: Failures do not change the choice
The system MUST NOT replace today's starship because of a loading failure.

#### Scenario: Offline on the same day
- **WHEN** Home is opened offline after today's starship was chosen
- **THEN** the same starship is shown

#### Scenario: Nothing available
- **WHEN** no catalog data was ever loaded and loading fails
- **THEN** an error with retry and dismiss actions is shown

### Requirement: Open details from Home
The system SHALL open the details page when the user taps the starship of the day.

#### Scenario: Tap the card
- **WHEN** the user taps the starship of the day
- **THEN** its details page opens
