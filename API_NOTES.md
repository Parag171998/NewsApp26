# API notes

Only the gaps that needed a product decision.

## No GET subscription by id
List/create/edit/delete exist; no `GET /news-subscriptions/{id}`.  
**App:** detail/edit loads the list and picks by id.

## Cadence fields on PATCH
Omit usually means “leave alone,” but changing cadence must clear unused fields.  
**App:** when `cadence` is in the patch, only fields valid for that cadence stay.

## Empty filter lists on PATCH
Empty list clears a filter, but at least one filter must remain.  
**App:** fake returns `400` if nothing would be left.

## Push window matches in the fake backend
Only one seeded window is guaranteed.  
**App:** unknown `window_id` → `404`; seeded ids are in the README.

## Notification tap when the app is not running
System tray may open the app without `onMessageReceived`.  
**App:** `MainActivity` reads `subscription_id` / `window_id` from the launcher intent so cold start still opens the right screen.
