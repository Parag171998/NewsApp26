# AI usage

AI assistance (Cursor) was used heavily to scaffold the assessment app: Gradle/Hilt wiring, fake HTTP backend, MVI screens, FCM/Crashlytics hooks, unit tests, and docs.

## Where AI output was corrected

- **Compose `Modifier` imports / named arguments:** generated code repeatedly used the wrong import path (`androidx.compose.ui.modifier.Modifier`) and capitalized named parameters (`Modifier =`), which does not compile. Corrected to `import androidx.compose.ui.Modifier` and lowercase `modifier =`.
- **AGP 9 + Hilt:** initial AGP 9 scaffold failed to apply Hilt (`Android BaseExtension not found`). Downgraded to AGP 8.8.2 / Gradle 8.12.1.
- **Pause/resume concurrency:** first draft cancelled in-flight jobs mid-mutex; revised so rapid toggles keep a latest-desired flag and only apply/rollback when that desire still matches.
- **Subscription undo:** snackbar undo initially lacked a full subscription payload; effect now carries the deleted object and recreates via POST.
- **Search staleness:** ensured debounce + in-flight job cancellation / query checks so older responses cannot overwrite newer queries.

## What was kept

- Overall package layout, MVI base class, Retrofit API surface aligned to `news-api.md`, fake seed strategy (≥60 stories + fixed window ids), and documentation structure from the brief.

All repository decisions remain owned by the candidate; AI output was treated as a draft under review.
