# Decisions

## Contract-first: fake BE at HTTP level

There is no live backend. The app talks only to the shapes in `news-api.md` through Retrofit. The fake backend is an OkHttp interceptor that returns real HTTP responses, so serialization, auth headers, error handling, and retry all exercise the production networking stack.

Switching to a real backend is the `real` product flavor + `API_BASE_URL` — not a rewrite of UI or repositories. What still needs a real plug-in later is the token source (`TokenProvider`); screens and API clients stay the same. Gaps in the API doc are recorded in `API_NOTES.md` so we do not invent a private protocol.

## Architecture: single-module UI / domain / data

Considered multi-module. Chose one `:app` module with clear packages (`ui`, `domain`, `data`, `fake`, `di`, `push`) for depth over breadth on a three-day timeline.

## UI: MVI with events

Each screen ViewModel exposes immutable `UiState` (`StateFlow`), accepts `onEvent`, and emits one-shot `UiEffect` via `Channel`. Compose only sends events and renders state. This makes search cancellation, optimistic pause, and navigation testable without UI.

## DI: Hilt

Standard Android choice; pairs cleanly with `@HiltViewModel` and Navigation Compose.

## Networking: Retrofit + OkHttp + Kotlin Serialization

Chosen so the same clients work against fake and real. Fake is registered as an **application** interceptor (`addInterceptor`) and short-circuits without a network call. Enabled only when `BuildConfig.USE_FAKE_BACKEND` is true (`fake` flavor). Avoided MockWebServer so we do not bind a localhost port.

## Auth: TokenProvider + 401 retry in AuthInterceptor

No login UI. `TokenProvider` issues short-lived tokens (~3 min), refresh sleeps ~1s, and concurrent refreshers share one mutex (single-flight).

Because the fake short-circuits as an application interceptor, OkHttp’s `Authenticator` never sees those 401s. Refresh + one retry therefore run inside `AuthInterceptor` when `chain.proceed()` returns 401. A `TokenAuthenticator` remains wired for a real network path; the fake path does not rely on it.

## Paging: manual offset

Page size 20 with load-more near list end. Enough to show paging without Paging 3 complexity.

## Subscription detail partial failure

Subscription and matches load in parallel. If one fails, the successful half still renders and the failed half shows an inline error. Documented here as the product choice when the brief left it open.

## Delete undo

API soft-delete has no undelete. Undo recreates the subscription from the cached object via `POST`.

## Form persistence

Editor fields are mirrored into `SavedStateHandle` so rotation and process death keep draft input.

## Firebase

`google-services.json` is wired for this project so FCM and Crashlytics work. Reviewers get Editor access as required by the brief.

## AGP / Gradle

Pinned to AGP 8.8.2 + Gradle 8.12.1 for Hilt compatibility (AGP 9’s new extension model broke the Hilt plugin available at time of writing).
