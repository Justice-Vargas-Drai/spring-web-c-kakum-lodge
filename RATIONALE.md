# Kakum Lodge: Design Rationale

Why the guest booking feature is built the way it is. The contract itself is in `DESIGN.md`; the evidence is in `TESTING.md`.

## 1. Retry safety: an Idempotency-Key

A guest's app retries a slow request because it cannot tell whether the first one arrived. The server therefore has to tell **"you already did this"** apart from **"someone else has these nights"**.

| Option | Why not, or why |
| --- | --- |
| Natural key (cabin + dates) | A retry of a booking that succeeded would clash with itself and get `409`, telling the guest they failed when they did not. |
| Client-chosen id with `PUT` | Would give new bookings UUIDs beside the front desk's numeric ids, so `/api/bookings/{id}` could not serve both without a second id scheme. |
| **Idempotency-Key (chosen)** | The key answers "seen before?"; the overlap check answers "is the cabin available?". A retry replays the original `201`; only a real clash gets `409`. Bookings keep the existing numeric ids. |

**After a retry the state is exactly what it was after the first call**: one booking, one `CREATED` event, one key record. The replay is rebuilt from the `CREATED` event, so it is byte-for-byte the first response, even if the front desk has since edited or deleted the booking. Check and save happen under one lock per cabin, so ten simultaneous copies still give one booking (`GuestBookingConcurrencyTest`).

## 2. Status codes

| Code | Why this one |
| --- | --- |
| `201` + `Location` | A new resource exists and the client is told where: `/api/bookings/{id}`, the address the front desk already reads. |
| `201` on a replay | The client should follow the same success path whether or not its first response was lost. `Idempotent-Replayed: true` tells it apart if it cares. A `200` would make a correct retry look like a different outcome. |
| `400` | The request is malformed or breaks a date rule: the client must change the request itself. Field errors name the field. |
| `404` | The cabin in the path does not exist. Putting the cabin in the path makes this the natural answer. |
| `409` | The request is valid but conflicts with the server's current state: the nights are taken. Kept for this meaning only, so a client can branch on it. |
| `422` | The request is well formed, but the key it carries was already used for a different request. Not `409`, so "cabin taken" and "you reused a key" never look alike. |
| `200` with `available: false` (quote) | The client asked a question and got a full answer. A question cannot conflict with anything, so `409` would be wrong. |

## 3. Extending without breaking

- **Only new routes**, in new controllers. The front desk's endpoints keep their paths, codes and bodies; the 14 shipped tests are untouched and green.
- The old `POST /api/bookings` still does **not** check overlaps. Adding the check would change what the front desk sees, so I left it and documented it.
- History for the old `PUT` and `DELETE` is written silently: the old `DELETE` still makes `GET /api/bookings/{id}` return `404`.
- The inherited OpenAPI description was wrong (it listed `200` where the API returns `201` and `204`, and no errors). I corrected it with annotations only, and `OpenApiContractTest` now fails the build if the committed spec drifts from the code.
- - Requests the guest endpoints cannot even read (malformed JSON, a badly formatted date, a non-numeric id) get `ApiError` from a handler limited to the two guest controllers. Applying it to every controller would have changed the front desk's existing error bodies.

## 4. Seasonal pricing without a rewrite

Rates come from `NightlyRatePolicy.rateFor(cabin, night)`, priced night by night. Today `FlatNightlyRatePolicy` returns the cabin's rate.

When seasonal pricing arrives: **add** `SeasonalNightlyRatePolicy` with its season data, and switch the bean. **Unchanged:** `GuestBookingService`, every controller, every DTO, the response shape, and the tests other than new pricing tests. The response already lists a rate per night, so the guest app sees nothing break, and the quote endpoint shows seasonal prices with no change.

The price is **locked in** when the booking is made, so a later rate change never rewrites an old booking and a replay never quotes a second price.

## 5. History

An append-only log records every write from both channels and has no update or delete method. Bookings that existed before the log began get an honest `IMPORTED` entry instead of an invented creation time. A disputed stay can be reconstructed from `GET /api/bookings/{id}/history`, even after the booking was deleted.

## 6. The improvement: a quote before booking

`GET /api/cabins/{cabinId}/quote` tells the guest app whether nights are available and what they cost, **before** the guest commits. The app can grey out taken dates instead of learning from a `409`, so fewer bookings are abandoned; and once rates vary by season, a guest sees the per-night price up front. It reuses the booking's own date, overlap and pricing code, so a quote cannot disagree with the booking that follows. It writes nothing, so it needs no key and adds no way to create a duplicate. It is not a hold or a price guarantee: another guest can take the nights in between, and that booking then gets `409` as usual.

## 7. Found and fixed while building

Pricing builds one rate per night, so an unbounded check-out (year 9999) made one request price millions of nights. Both endpoints now refuse stays longer than `kakum.booking.max-nights` (default 30, my assumption for a lodge, hence configurable).

## 8. What I would change with a database

The per-cabin lock becomes a transaction plus a database constraint that forbids overlapping date ranges per cabin, which also covers the front desk's endpoints. Key records move to a table with a unique key and a scheduled purge, and history to an insert-only table, so both survive a restart.
