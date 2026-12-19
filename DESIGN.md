# Kakum Lodge: Guest Booking Feature — API Design

> Status: design committed **before** any code change. Rationale: RATIONALE.md. Tests: TESTING.md

## 1. At a glance

| Decision | Choice |
| --- | --- |
| New endpoint | `POST /api/cabins/{cabinId}/bookings` |
| Retry safety | Required `Idempotency-Key` header; a repeat replays the original `201` |
| Overlap | Refused with `409`, checked in the service under a per-cabin lock |
| History | Append-only event log for **every** booking write, old endpoints included; read at `GET /api/bookings/{id}/history` |
| Price | Locked into the booking at creation, priced per night through `NightlyRatePolicy` |
| Existing endpoints | Unchanged in path, status codes and response bodies |
| Improvement | `GET /api/cabins/{cabinId}/quote`: availability and per-night price before booking, from the same rules |

## 2. Resource model

- **Booking**: one stay of one cabin for the nights `[checkIn, checkOut)`. Guest-app bookings also store a per-night price breakdown and a total.
- **Booking event**: an immutable record of one write to a booking (`CREATED`, `CHANGED`, `DELETED`), holding a full snapshot, the time, the channel (`FRONT_DESK`, `GUEST_APP` or `SYSTEM`) and, for guest-app creates, the idempotency key. Bookings that already existed when the log started get one `IMPORTED` event (channel `SYSTEM`) at start-up, rather than an invented creation time.
- **Idempotency record**: key → booking id and created-at, kept 24 h (`kakum.idempotency.retention`). A replay is rebuilt from the booking's `CREATED` event, so the stored history is the single source of truth.

Two stays overlap when `newIn < existingOut && existingIn < newOut`. Same-day turnover (one leaves the day the other arrives) is not an overlap.

## 3. Endpoints

### `POST /api/cabins/{cabinId}/bookings`
Header `Idempotency-Key` (required). Body:
```json
{ "checkIn": "2027-01-08", "checkOut": "2027-01-11", "guests": 5,
  "guestName": "Nana Asante", "phone": "0277001122" }
```
| Status | When |
| --- | --- |
| `201` | Booking created; `Location: /api/bookings/{id}`. Also returned on replay, with `Idempotent-Replayed: true` |
| `400` | Invalid fields (`fields` map), missing/blank key, check-out not after check-in, check-in in the past |
| `404` | Cabin does not exist |
| `409` | Cabin already booked for an overlapping stay (message gives the clashing dates, not the other guest) |
| `422` | Key already used with a different request |

Response body: booking fields plus `nights` (`[{night, rate}]`), `totalPrice`, `createdAt`.

### `GET /api/bookings/{id}/history`
`200` with events oldest first; still works after the booking was deleted. `404` if the id never existed.

### `GET /api/cabins/{cabinId}/quote?checkIn=…&checkOut=…`
`200` with `available`, per-night `nights`, `totalPrice`, and the clashing stay's dates (`takenFrom`, `takenUntil`, null when free). A taken stay is `200` with `available: false`, not `409`. `400` for a missing or invalid date, `404` for an unknown cabin. Read-only: holds nothing, guarantees nothing.

Both endpoints refuse a stay longer than `kakum.booking.max-nights` (default 30) with `400`.

All errors use the existing `ApiError` shape: `timestamp, status, error, message, fields`.

## 4. When the same request arrives twice

The service runs these steps in order:

1. Key present and at most 255 characters? Otherwise `400`.
2. Cabin exists? Otherwise `404`, checked before any lock is taken, so unknown ids cannot grow the lock map.
3. Inside the cabin's lock, look up the key. **Found, same cabin and body** → the original booking, rebuilt from its `CREATED` event: `201`, `Idempotent-Replayed: true`, nothing written. **Found, different request** → `422`.
4. Dates valid? Otherwise `400`. Checked after the replay, so a retry of today's booking sent tomorrow still replays.
5. Overlap with any booking for the cabin, from either endpoint? → `409`.
6. Price each night, save the booking, append a `CREATED` event, store the key record → `201`.

**State after a retry:** exactly one booking, one `CREATED` event, one key record. The client receives the same id, body and `Location` both times.

**Concurrent copies of the same request** have the same cabin, so they share the lock: the second waits, then replays.

**Why:** the key lets the API tell "you already did this" (replay) apart from "someone else has those dates" (`409`). A natural key on cabin + dates would answer a successful-but-retried booking with `409`.

## 5. History

The service appends an event on every write: new create (`CREATED`), old `POST` (`CREATED`), old `PUT` (`CHANGED`), old `DELETE` (`DELETED`, with the last snapshot). Events are never edited or removed.

**Why:** the old `DELETE` must keep returning `404` afterwards, so history lives somewhere that is never deleted, instead of changing the front desk's contract.

## 6. Ready for seasonal pricing

`GuestBookingService` asks `NightlyRatePolicy.rateFor(cabin, night)` for each night and sums with `BigDecimal` (scale 2, `HALF_UP`). Today: `FlatNightlyRatePolicy` returns the cabin's `nightlyRate`.

When seasonal pricing arrives: **add** `SeasonalNightlyRatePolicy` and its season data, and switch the bean. **Unchanged:** `GuestBookingService`, controllers, DTOs, response shape, existing tests. The response already lists per-night rates, so the guest app sees no breaking change.

**Why price is stored, not recomputed:** a stay booked at 650 must still read 650 after a rate change, and a replay must never quote a second price.

## 7. What does not change

All ten existing endpoints keep their paths, status codes and bodies; the 14 shipped tests stay green. `BookingResponse` is untouched; the new endpoint has its own response DTO.

**Known limitations**
- The front desk's `POST` and `PUT` deliberately do not check overlaps or take the cabin lock: adding either would change what those existing endpoints return. The guest endpoints do check, against front-desk bookings too.
- Front-desk bookings carry no stored price. A front-desk `PUT` on a guest-app booking replaces it without a price; the priced original stays in history.
- History and keys are in memory: lost on restart (durable storage arrives with SE08). History exposes phone numbers; access control belongs to SE09.
- A retry more than 24 h later is treated as new and is refused with `409` by its own booking: no duplicate, but a misleading message.
- On the front desk's endpoints, malformed JSON and wrongly typed ids keep Spring's default error body; a handler covering every controller would change their existing errors. The guest endpoints return `ApiError` for both.
- Replaying a booking whose cabin has since been deleted returns `404`.
- Two first-time requests reusing one key for *different* cabins at the same instant take different locks; they are different requests, not retries, so each is judged on its own.

**Expired key records** are purged whenever a new booking is stored, so the store holds at most the last 24 h of keys.

**No guest data in errors or logs.** A conflict names only the clashing dates, a reused-key error names only the client's own key, and logs carry ids and dates, never names or phone numbers.

## 8. Design rationale
See `RATIONALE.md`: the retry-safety choice, each status code, how existing endpoints were kept intact, how seasonal pricing fits, and the improvement.
