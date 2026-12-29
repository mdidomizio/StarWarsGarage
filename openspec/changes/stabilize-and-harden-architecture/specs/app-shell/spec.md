# Spec Delta

## Purpose

Covers behavior shared by all screens: navigation, messages, external links, accessibility and privacy of released builds.

## ADDED Requirements

### Requirement: Main navigation
The system SHALL give access to Home, Catalog, My Garage and About from a bottom bar, and restore each screen's position when the user returns to it.

#### Scenario: Return to the catalog
- **WHEN** the user scrolls the catalog, opens About and returns to Catalog
- **THEN** the previous scroll position is restored

### Requirement: Top bar matches the screen
The system SHALL show the title and actions of the current screen in every state.

#### Scenario: Details page loading or failing
- **WHEN** the details page is loading or shows an error
- **THEN** a back button is shown and no title from another screen remains

### Requirement: Understandable messages
The system SHALL describe errors in plain language and MUST NOT show technical exception text.

#### Scenario: Network failure
- **WHEN** a request fails because there is no connection
- **THEN** the message says the data could not be loaded and offers a retry

### Requirement: Safe external links
The system SHALL open and share links without crashing.

#### Scenario: No app can open the link
- **WHEN** the user taps a link and no installed app can open it
- **THEN** a message is shown and the app keeps running

### Requirement: Image states
The system SHALL show a loading indicator only while an image loads, and a placeholder when it is missing or fails.

#### Scenario: Image fails
- **WHEN** an image cannot be loaded
- **THEN** the loading indicator is replaced by a placeholder

### Requirement: Accessible content
The system SHALL be usable with a screen reader, large text and landscape orientation.

#### Scenario: Screen reader on a favorite button
- **WHEN** a screen reader focuses a favorite button
- **THEN** it announces whether the starship is a favorite

#### Scenario: Decorative image
- **WHEN** a screen reader moves through a screen with a decorative image
- **THEN** the image is skipped

#### Scenario: Home in landscape
- **WHEN** Home is shown in landscape or with the largest font size
- **THEN** all content can be reached by scrolling

### Requirement: Private release builds
The system MUST NOT write network requests or responses to the device log in release builds.

#### Scenario: Release build loads data
- **WHEN** a release build loads the catalog
- **THEN** the device log contains no request or response content from the app
