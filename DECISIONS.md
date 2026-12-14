# Decisions

## Architecture: single-module UI / domain / data

Considered multi-module. Chose one `:app` module with clear packages (`ui`, `domain`, `data`, `fake`, `di`, `push`) for depth over breadth on a three-day timeline.

## UI: MVI with events

Each screen ViewModel exposes immutable `UiState` (`StateFlow`), accepts `onEvent`, and emits one-shot `UiEffect` via `Channel`. Compose only sends events and renders state. This makes search cancellation, optimistic pause, and navigation testable without UI.

## DI: Hilt

Standard Android choice; pairs cleanly with `@HiltViewModel` and Navigation Compose.

## Networking: Retrofit + OkHttp + Kotlin Serialization

Matches a real backend switch. Fake backend is an OkHttp interceptor so serialization, auth headers, and `Authenticator` all run for real.

## Fake backend: interceptor (not MockWebServer)

Avoids binding a localhost port and works the same in instrumented and unit-adjacent flows. Enabled only when `BuildConfig.USE_FAKE_BACKEND` is true (`fake` flavor).

## Auth: TokenProvider + OkHttp Authenticator

No login UI. Tokens expire (~3 minutes); refresh sleeps ~1 second and is mutex-single-flight. Concurrent 401s share one refresh. Debug can force expiry / 401.

## Paging: manual offset

Page size 20 with load-more near list end. Enough to show paging without Paging 3 complexity.

## Subscription detail partial failure

Subscription and matches load in parallel. If one fails, the successful half still renders and the failed half shows an inline error. Documented here as the product choice when the brief left it open.

## Delete undo

API soft-delete has no undelete. Undo recreates the subscription from the cached object via `POST`.

## Form persistence

Editor fields are mirrored into `SavedStateHandle` so rotation and process death keep draft input.

## Firebase stub JSON

Committed stub so `./gradlew assembleDebug` works before a real project is wired. Reviewers replace the file and grant Editor access.

## AGP / Gradle

Pinned to AGP 8.8.2 + Gradle 8.12.1 for Hilt compatibility (AGP 9’s new extension model broke the Hilt plugin available at time of writing).
