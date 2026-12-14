# AI usage

I used Cursor’s **Plan** feature to turn the assessment brief and `news-api.md` into a detailed implementation plan (screens, fake backend, auth, FCM, tests, docs), then implemented against that plan.

AI drafted most of the scaffold (Gradle/Hilt, networking, screens, tests, docs). I treated that output as a draft and changed several plan/code decisions before shipping.

## Where I changed what AI produced

1. **Architecture: MVI over MVVM**  
   The plan leaned toward a typical MVVM/`StateFlow` setup. I chose **MVI** (events → state → effects) so each screen has one clear event path and UI state is easier to reason about under concurrency (search, pause/resume, token refresh).

2. **Fake backend + 401 refresh**  
   The plan preferred registering the fake as a **network** interceptor (`addNetworkInterceptor(fakeBackendInterceptor)`). That path did not fit cleanly with OkHttp’s `Authenticator` for our short-circuit fake responses.  
   I asked instead to **handle 401 + refresh inside `AuthInterceptor`** when `chain.proceed()` returns 401, and not rely on `Authenticator` for the fake. The shipped setup uses an application interceptor for the fake and retries once after refresh in `AuthInterceptor`.

3. **Compose previews for every screen**  
   The first plan/scaffold did not emphasize Design-time previews. I asked to add **`@Preview` for each UI screen** (and shared loading/empty/error states) so screens can be checked without running the full app.

## What I kept from AI

Package layout, Retrofit surface aligned to `news-api.md`, fake seed strategy (≥60 stories + fixed window ids), FCM/Crashlytics wiring pattern, and the required docs structure from the brief.

All repository decisions remain mine; AI output was reviewed and corrected before commit.
