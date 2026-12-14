# Cyber News and News Subscriptions API

Base path: `/api/v1`. Every endpoint needs `Authorization: Bearer <access token>`. Timestamps are ISO 8601 UTC. IDs are UUIDs.

| # | Method | Path | Purpose |
|---|---|---|---|
| 1 | GET | `/cyber-news/sections` | Category dropdown |
| 2 | GET | `/cyber-news/filter-options?field=` | Values for one filter dropdown |
| 3 | GET | `/cyber-news` | News feed (cards or full stories) |
| 4 | GET | `/cyber-news/{activity_key}` | One story |
| 5 | POST | `/notification-devices` | Register or refresh the phone's FCM token |
| 6 | DELETE | `/notification-devices/{device_id}` | Revoke a device |
| 7 | GET | `/news-subscriptions` | List my subscriptions |
| 8 | POST | `/news-subscriptions` | Create a subscription |
| 9 | PATCH | `/news-subscriptions/{id}` | Edit, pause or resume |
| 10 | DELETE | `/news-subscriptions/{id}` | Delete (soft) |
| 11 | GET | `/news-subscriptions/{id}/matches` | Preview current matching stories |
| 12 | GET | `/news-subscriptions/{id}/matches/{activity_key}` | One matched story |
| 13 | GET | `/news-subscriptions/{id}/windows/{window_id}/matches` | Stories behind one sent notification |

## How notifications work

A backend cron job runs every minute. For each subscription that is due (its `next_fire_at` has passed, and it is not paused or deleted), it:

1. Builds a **window**: the time range from the end of that subscription's previous window up to its `next_fire_at`. A subscription's first window starts at its `created_at`.
2. Finds the stories whose `published_ts` falls inside the window and match the subscription's filters, and saves them with the window (at most 200 stories).
3. If any stories matched, sends a push to every active device of the subscription's owner. The push carries the `window_id`.
4. Advances `next_fire_at` according to the cadence.

A window is saved on every run, even when nothing matched; in that case no push is sent.

```
users 1 --- n news_subscriptions 1 --- n push windows
users 1 --- n notification devices

cron (every minute)
   -> due subscriptions (next_fire_at <= now, not paused, not deleted)
   -> window = [last window end, next_fire_at) by story published_ts
   -> save window -> FCM push to the user's active devices -> next_fire_at advances
```

---

## 1. GET /cyber-news/sections

Query: `sort` (optional, `asc` or `desc`, by newest story time; omit for alphabetical).

```json
{
  "items": [
    { "key": "general_threat_activity", "label": "General Threat Activity" },
    { "key": "geopolitical_nation_state_watch", "label": "Geopolitical / Nation-State Watch" },
    { "key": "incidents_and_breaches", "label": "Incidents and Breaches" },
    { "key": "law_enforcement_takedowns", "label": "Law Enforcement & Takedowns" },
    { "key": "notable_vulnerabilities", "label": "Notable Vulnerabilities" },
    { "key": "ransomware_activity", "label": "Ransomware Activity" },
    { "key": "third_party_supply_chain_risk", "label": "Third-Party / Supply Chain Risk" }
  ]
}
```

## 2. GET /cyber-news/filter-options

Query:
- `field` (required): one of `categories`, `actors`, `ransomware_families`, `products`, `vendors`, `tools`, `techniques`, `target_sectors`, `target_countries`.
- `sort`: `desc` (default) or `asc`.
- `q`: starts-with text.

Send `value` in the subscription filter and show `label` to the user. For `categories`, `value` is the section key.

`GET /cyber-news/filter-options?field=target_countries&q=In`

```json
{
  "items": [
    { "value": "India", "label": "India" },
    { "value": "Indonesia", "label": "Indonesia" }
  ]
}
```

`GET /cyber-news/filter-options?field=categories`

```json
{
  "items": [
    { "value": "incidents_and_breaches", "label": "Incidents and Breaches" },
    { "value": "ransomware_activity", "label": "Ransomware Activity" }
  ]
}
```

## 3. GET /cyber-news

Query:
- `is_expand` (default `false`)
- `limit` (1-50, default 20)
- `offset` (0-10000)
- Optional filters: `section_key`, `actor_names`, `malware`, `tools`, `techniques`, `cves`, `vendors`, `products`, `target_sectors`, `target_countries`, `source`, `confidence`, `tlp` (repeat a parameter to match any value), `is_ransomware`, `has_actor`, `published_from`, `published_to`, `q`.

`is_expand=false` (cards):

```json
{
  "count": 42,
  "page": 1,
  "size": 20,
  "total_pages": 3,
  "limit": 20,
  "offset": 0,
  "has_next": true,
  "has_previous": false,
  "is_expand": false,
  "items": [
    {
      "activity_key": "source_campaign_shadow:srcdoc_rss_feed_ab4963e66fc6e993ecd2fc21",
      "title": "Ransomware group claims breach of regional hospital network",
      "at_a_glance": "A ransomware group listed the network on its leak site and published sample patient records.",
      "published_ts": "2026-10-23T13:32:00Z",
      "section_label": "Incidents and Breaches",
      "read_time_minutes": 3
    }
  ]
}
```

`is_expand=true` (full stories): the same page fields with `"is_expand": true`, and items like the one in endpoint 4.

## 4. GET /cyber-news/{activity_key}

Query: `is_expand` (default `true`). With `is_expand=false` the response is a card as in endpoint 3.

```json
{
  "activity_key": "source_campaign_shadow:srcdoc_rss_feed_ab4963e66fc6e993ecd2fc21",
  "title": "Ransomware group claims breach of regional hospital network",
  "summary": "The group posted the victim on its leak site and released sample records.",
  "source": "rss_feed",
  "source_url": "https://example.com/article",
  "tlp": "Clear",
  "is_ransomware": true,
  "actor_names": ["LockBit"],
  "section_label": "Incidents and Breaches",
  "malware": ["LockBit 3.0"],
  "tools": ["Cobalt Strike"],
  "techniques": ["T1486"],
  "cves": ["CVE-2026-12345"],
  "vendors": ["Fortinet"],
  "products": ["FortiOS"],
  "target_sectors": ["Healthcare"],
  "target_countries": ["India"],
  "published_ts": "2026-10-23T13:32:00Z",
  "icounter_observation": "Observed exploitation of the edge device before encryption.",
  "at_a_glance": "A ransomware group listed the network on its leak site.",
  "how_the_attack_works": "Initial access through an exposed VPN appliance, then credential theft and encryption.",
  "read_time_minutes": 3
}
```

## 5. POST /notification-devices

Request:

```json
{ "platform": "ios", "fcm_token": "<token from the app>", "device_label": "Nilesh iPad" }
```

`platform` is `ios`, `android` or `web`. Registering a token that already exists moves it to the current user.

Response (200):

```json
{
  "id": "5b0e2c4e-3a8d-4a52-a9a4-0b9e6f0d1c11",
  "platform": "ios",
  "device_label": "Nilesh iPad",
  "created_at": "2026-10-23T12:20:00Z",
  "updated_at": "2026-10-23T12:20:00Z",
  "last_seen_at": "2026-10-23T12:20:00Z",
  "revoked_at": null
}
```

## 6. DELETE /notification-devices/{device_id}

```json
{ "status": "revoked" }
```

A device is also revoked by the backend when FCM reports its token as invalid.

## 7. GET /news-subscriptions

Query: `limit` (1-50, default 20), `offset` (0-10000). Newest first.

```json
{
  "count": 2,
  "page": 1,
  "size": 20,
  "total_pages": 1,
  "limit": 20,
  "offset": 0,
  "has_next": false,
  "has_previous": false,
  "items": [
    {
      "id": "13ece4e4-3007-48df-95e2-face400a0ae1",
      "name": "All",
      "categories": [
        "general_threat_activity",
        "geopolitical_nation_state_watch",
        "incidents_and_breaches",
        "law_enforcement_takedowns",
        "notable_vulnerabilities",
        "ransomware_activity",
        "third_party_supply_chain_risk"
      ],
      "actors": [],
      "ransomware_families": [],
      "products": [],
      "tools": [],
      "techniques": [],
      "vendors": [],
      "target_sectors": [],
      "target_countries": [],
      "cadence": "hourly",
      "cadence_minute": 0,
      "cadence_time": null,
      "cadence_day_of_week": null,
      "cadence_day_of_month": null,
      "cadence_month": null,
      "timezone": "Asia/Kolkata",
      "next_fire_at": "2026-10-23T18:30:00Z",
      "is_paused": false,
      "created_at": "2026-10-23T14:01:03.657923Z",
      "updated_at": "2026-10-23T17:31:00.952931Z"
    },
    {
      "id": "8127922c-a1f5-47c1-ac3e-9886058a9dce",
      "name": "Incident alert",
      "categories": ["incidents_and_breaches"],
      "actors": [],
      "ransomware_families": [],
      "products": [],
      "tools": [],
      "techniques": [],
      "vendors": [],
      "target_sectors": [],
      "target_countries": [],
      "cadence": "realtime",
      "cadence_minute": null,
      "cadence_time": null,
      "cadence_day_of_week": null,
      "cadence_day_of_month": null,
      "cadence_month": null,
      "timezone": "Asia/Kolkata",
      "next_fire_at": "2026-10-23T17:04:16.518678Z",
      "is_paused": false,
      "created_at": "2026-10-23T12:55:51.905842Z",
      "updated_at": "2026-10-23T17:04:16.518678Z"
    }
  ]
}
```

## 8. POST /news-subscriptions (201)

Request fields: `name` (required), the nine filter lists (all optional, at least one must be set), `cadence` (required), the cadence fields below, and `timezone` (IANA name, default `UTC`).

| cadence | Required cadence fields | Must be unset |
|---|---|---|
| `realtime` | none | all |
| `hourly` | `cadence_minute` (0-59) | the others |
| `daily` | `cadence_time` | the others |
| `weekly` | `cadence_time`, `cadence_day_of_week` (0-6, Monday = 0) | the others |
| `monthly` | `cadence_time`, `cadence_day_of_month` (1-28) | the others |
| `yearly` | `cadence_time`, `cadence_day_of_month` (1-28), `cadence_month` (1-12) | the others |

`cadence_time` is a local time in the subscription's `timezone`.

**Filter rules:** values inside one filter are OR-ed, different filters are AND-ed, matching is case-insensitive, and at least one filter must be set.

Request:

```json
{
  "name": "Healthcare ransomware",
  "categories": ["ransomware_activity", "incidents_and_breaches"],
  "target_sectors": ["Healthcare"],
  "target_countries": ["India"],
  "cadence": "weekly",
  "cadence_time": "09:00:00",
  "cadence_day_of_week": 0,
  "timezone": "Asia/Kolkata"
}
```

Response: a subscription object (same shape as one item in endpoint 7):

```json
{
  "id": "cc82c80f-4f8f-4ff4-8faa-92f71fb71a8a",
  "name": "Healthcare ransomware",
  "categories": ["ransomware_activity", "incidents_and_breaches"],
  "actors": [],
  "ransomware_families": [],
  "products": [],
  "tools": [],
  "techniques": [],
  "vendors": [],
  "target_sectors": ["Healthcare"],
  "target_countries": ["India"],
  "cadence": "weekly",
  "cadence_minute": null,
  "cadence_time": "09:00:00",
  "cadence_day_of_week": 0,
  "cadence_day_of_month": null,
  "cadence_month": null,
  "timezone": "Asia/Kolkata",
  "next_fire_at": "2026-10-26T03:30:00Z",
  "is_paused": false,
  "created_at": "2026-10-23T12:25:58.581023Z",
  "updated_at": "2026-10-23T12:25:58.581023Z"
}
```

## 9. PATCH /news-subscriptions/{subscription_id}

Send only what changes. An omitted field is left alone. An empty list clears that filter (at least one filter must remain). Send `cadence` together with all of its cadence fields. Changing the cadence, the timezone, or resuming a paused subscription recomputes `next_fire_at`.

Request examples:

```json
{ "is_paused": true }
```

```json
{ "name": "Incident alert (India)", "target_countries": ["India"] }
```

```json
{ "cadence": "hourly", "cadence_minute": 15, "timezone": "Asia/Kolkata" }
```

Response: the full subscription object, as in endpoint 8.

## 10. DELETE /news-subscriptions/{subscription_id}

Response: `204 No Content`, no body. The subscription is soft-deleted: it is kept on the server but no longer listed and no longer fires.

## 11. GET /news-subscriptions/{subscription_id}/matches

Query: `limit` (1-50, default 20), `offset` (0-10000). A live preview of the stories that match the saved filters now.

```json
{
  "count": 1,
  "page": 1,
  "size": 20,
  "total_pages": 1,
  "limit": 20,
  "offset": 0,
  "has_next": false,
  "has_previous": false,
  "items": [
    {
      "activity_key": "source_campaign_shadow:srcdoc_rss_feed_ab4963e66fc6e993ecd2fc21",
      "title": "Ransomware group claims breach of regional hospital network",
      "at_a_glance": "A ransomware group listed the network on its leak site.",
      "published_ts": "2026-10-23T13:32:00Z",
      "section_label": "Incidents and Breaches",
      "read_time_minutes": 3
    }
  ]
}
```

## 12. GET /news-subscriptions/{subscription_id}/matches/{activity_key}

Query: `is_expand` (default `true`). The response is a full story (as in endpoint 4), or a card with `is_expand=false`.

## 13. GET /news-subscriptions/{subscription_id}/windows/{window_id}/matches

Query: `limit` (1-50, default 20), `offset`. Open this from a push notification: the push carries `window_id` and `subscription_id`. It returns the stories saved when that notification was sent.

```json
{
  "count": 1,
  "page": 1,
  "size": 20,
  "total_pages": 1,
  "limit": 20,
  "offset": 0,
  "has_next": false,
  "has_previous": false,
  "window": {
    "id": "0d6b5c0e-9d57-4c8a-bd5a-6f3a7a3f2b10",
    "window_start_at": "2026-10-23T13:31:00Z",
    "window_end_at": "2026-10-23T13:33:00Z",
    "matched_count": 1,
    "sent_at": "2026-10-23T17:23:56.633701Z"
  },
  "items": [
    {
      "activity_key": "source_campaign_shadow:srcdoc_rss_feed_ab4963e66fc6e993ecd2fc21",
      "title": "Ransomware group claims breach of regional hospital network",
      "at_a_glance": "A ransomware group listed the network on its leak site.",
      "published_ts": "2026-10-23T13:32:00Z",
      "section_label": "Incidents and Breaches",
      "read_time_minutes": 3
    }
  ]
}
```

---

## Push notification content (FCM)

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

`title` is the subscription name. `body` is the first story title, plus "and N more" when several stories matched.
