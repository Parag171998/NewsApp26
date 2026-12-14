# NewsApp26

Android client for a cyber-threat news feed and scheduled **news subscriptions**. Built with Kotlin, Jetpack Compose (Material 3), and an HTTP-level fake backend so the networking stack matches a real API.

## Build and run

```bash
./gradlew :app:assembleFakeDebug
./gradlew :app:installFakeDebug
```

- **minSdk** 26, **targetSdk** 35
- Default flavor: `fake` (in-process fake HTTP backend)
- Open the project in current stable Android Studio and run the `fakeDebug` variant

### Switch backends

| Flavor | Meaning |
|--------|---------|
| `fake` | `BuildConfig.USE_FAKE_BACKEND = true`, requests handled by `FakeBackendInterceptor` |
| `real` | Points at `BuildConfig.API_BASE_URL` (`https://api.example.com/api/v1/` placeholder) |

```bash
./gradlew :app:assembleRealDebug
./gradlew :app:assembleFakeRelease
```

Changing flavor / `API_BASE_URL` is a configuration change only; UI and repository code stay the same. For a real backend you would also plug a real token source into `TokenProvider` (no login UI in this assessment).

## Firebase

- **Project ID:** `notification-test-42aef`
- Package: `com.example.newsapp26`
- **Cloud Messaging** and **Crashlytics** enabled
- `app/google-services.json` is the real Firebase config for this project

Before review, invite **akash.padampalle@icounter.com** as **Editor**  
(Firebase console → Project settings → Users and permissions → Add member).

## Seeded push window (test deep link)

Fake backend seeds:

| Field | Value |
|-------|-------|
| `subscription_id` | `8127922c-a1f5-47c1-ac3e-9886058a9dce` |
| `window_id` | `0d6b5c0e-9d57-4c8a-bd5a-6f3a7a3f2b10` |

### Send a test FCM data message

Use Firebase Console → Messaging, or the FCM HTTP API, with data payload:

```json
{
  "title": "Incident alert",
  "body": "Ransomware group claims breach of regional hospital network and 2 more",
  "data": {
    "window_id": "0d6b5c0e-9d57-4c8a-bd5a-6f3a7a3f2b10",
    "subscription_id": "8127922c-a1f5-47c1-ac3e-9886058a9dce",
    "matched_count": "3"
  }
}
```

Copy the device FCM token from the in-app **Debug** tab. Tapping the notification (cold start, background, or foreground) opens the window matches screen.

### Screen recording

Link a 2–3 minute recording of a cold-start push open here: `SCREEN_RECORDING_URL`.

## Debug screen

- Fake latency, force `401` / `500` / timeout
- Expire access token (refresh takes ~1s)
- Copy FCM token and registered device id
- Force a Crashlytics test crash

## Docs in this repo

- [DECISIONS.md](DECISIONS.md) — architecture and product choices
- [API_NOTES.md](API_NOTES.md) — API gaps / assumptions
- [AI_USAGE.md](AI_USAGE.md) — AI assistance notes
- [docs/news-api.md](docs/news-api.md) — API reference copy

## Debug APK

See [`apk/`](apk/) for a packaged debug build after `./gradlew :app:assembleFakeDebug`.

## Demo 

Notification: 

https://github.com/user-attachments/assets/a69ae26b-3a7d-4b65-b28e-1fa0b8c527d7

Full app: https://drive.google.com/file/d/1lSL_lJHK2oPRJG-MxohLh6gqEBIVzsNq/view?usp=sharing




