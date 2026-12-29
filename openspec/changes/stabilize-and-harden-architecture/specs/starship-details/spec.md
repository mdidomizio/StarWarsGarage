# Spec Delta

## Purpose

Shows one starship's image, description and, where available, its technical data.

## ADDED Requirements

### Requirement: Show starship details
The system SHALL show the name, image and description of the selected starship.

#### Scenario: Starship with technical data
- **WHEN** the user opens a starship that has technical data
- **THEN** crew, passengers and technical properties are shown with an expandable description

#### Scenario: Starship without technical data
- **WHEN** the user opens a starship that has no technical data
- **THEN** its full description is shown without a technical section

### Requirement: Technical data matches the starship
The system SHALL show technical data that belongs to the selected type of starship whenever the source has a record for it.

#### Scenario: TIE Fighter
- **WHEN** the user opens the TIE Fighter
- **THEN** the model shown is "Twin Ion Engine/Ln Starfighter"

#### Scenario: TIE Interceptor
- **WHEN** the user opens the TIE Interceptor
- **THEN** the model shown is "Twin Ion Engine Interceptor"

### Requirement: Degrade gracefully
The system SHALL show the saved image and description when technical data cannot be loaded.

#### Scenario: Technical source unavailable
- **WHEN** the user opens a saved starship and the technical source cannot be reached
- **THEN** the name and description are shown

#### Scenario: Unknown starship
- **WHEN** the requested starship does not exist
- **THEN** an understandable error message is shown with a way back
