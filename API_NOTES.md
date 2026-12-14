# API notes

Gaps and inconsistencies found in `news-api.md`, and how this app handles them.

## No GET subscription-by-id

List and mutate endpoints exist, but there is no `GET /news-subscriptions/{id}`.  
**Handling:** load the subscription by listing (limit 50) and selecting by id for detail/edit. Acceptable for the fake seed set; real backend should add a get-by-id.

## Pagination metadata vs offset

Responses include both `page`/`size`/`total_pages` and `limit`/`offset`.  
**Handling:** clients drive paging with `limit`/`offset`; `page` is derived as `(offset / limit) + 1` in the fake backend.

## Card vs story item shape in lists

`GET /cyber-news` with `is_expand=false` returns cards; `true` returns full stories in `items`.  
**Handling:** feed always requests cards; detail uses the story endpoint. JSON elements are decoded as cards in the repository.

## Filter OR/AND

Values inside one filter are OR-ed; different filters AND-ed; case-insensitive.  
**Handling:** fake store implements this for subscription matches preview.

## Cadence field clearing on PATCH

“Send `cadence` together with all of its cadence fields.” Omitted fields on PATCH usually mean “leave alone,” but cadence changes must clear unrelated cadence fields.  
**Handling:** when `cadence` is present in PATCH, fake store sets only the fields valid for that cadence to non-null and clears the rest.

## Empty filter lists on PATCH

Empty list clears that filter; at least one filter must remain.  
**Handling:** fake returns 400 `invalid_patch` if the result would have no filters.

## `platform` on devices

Docs show `ios` in examples; Android apps must send `android`.  
**Handling:** app always registers `platform: "android"`.

## Soft delete response

`204 No Content` with no body.  
**Handling:** Retrofit `Unit` / empty body; fake returns 204.

## Window matches for arbitrary ids

Only the seeded window is guaranteed in the fake.  
**Handling:** unknown `window_id` → 404. Seeded ids are documented in README.

## Notification payload when app is killed

System tray may deliver notification payload without `onMessageReceived`.  
**Handling:** `MainActivity` reads `subscription_id` / `window_id` extras from the launcher intent (`singleTop` + `onNewIntent`) so cold start still opens the window screen. Data-only messages are handled in `NewsFirebaseMessagingService` when the app process is alive.
