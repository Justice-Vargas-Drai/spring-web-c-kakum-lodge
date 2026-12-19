# Kakum Lodge: Test Note

**67 tests, all passing** (`./mvnw test`; PowerShell: `.\mvnw.cmd test`). The 14 shipped tests are unchanged and still green.
## What the tests prove

| Claim | Evidence |
| --- | --- |
| The front desk's API behaves exactly as before | `CabinApiTest`, `BookingApiTest`: the 14 shipped tests, untouched |
| A retried request never creates a duplicate | `GuestBookingApiTest.aRetryReplaysTheOriginalBookingAndCreatesNoDuplicate`: second call returns the identical body, same `Location`, `Idempotent-Replayed: true`; one booking, one history event |
| A replay writes nothing | `GuestBookingServiceTest.aReplayWritesNothing`: Mockito verifies no save, no history record, no key record |
| Simultaneous requests cannot double-book | `GuestBookingConcurrencyTest`: 10 copies of one request → 1 booking; 10 guests racing for the same nights → 1 booking, 9 × `409` |
| Every status code of the new endpoint | `GuestBookingApiTest`: `201`; `400` for invalid fields (field-level), missing, blank and over-long key, check-out not after check-in, past check-in, stay longer than the maximum, a body that is not valid JSON, a date in the wrong format; `404` unknown cabin; `409` overlap (guest and front-desk bookings); `422` key reused with a different body or another cabin. Each error test asserts the message. || Overlap rule, including same-day turnover | `BookingTest`: 7 date-range cases; `GuestBookingApiTest.allowsSameDayTurnover` |
| Price locked in, two decimals, half-up | `BookingPriceTest`; `GuestBookingApiTest.booksACabinAndLocksInThePrice`; `BookingTest.withIdKeepsThePrice` |
| Keys expire, and expired keys are forgotten | `IdempotencyRecordTest` (boundary to the second); `IdempotencyKeyRepositoryTest` (only expired records are purged); `GuestBookingServiceTest.anExpiredKeyIsTreatedAsANewRequest` (an expired key books afresh and the purge runs) || History is never lost | `BookingHistoryApiTest`: seeded bookings start `IMPORTED`; front-desk `PUT` then `DELETE` leaves `IMPORTED → CHANGED → DELETED` readable while `GET /api/bookings/{id}` still returns `404`; guest `CREATED` carries key and price; `404` for an id that never existed |
| The committed OpenAPI file matches the code | `OpenApiContractTest`: regenerates the spec and compares it field by field with `docs/openapi.json` |
| The quote uses the booking's rules and writes nothing | `StayQuoteApiTest`: free and taken answers (taken is `200`, not `409`), quoted price equals booked price, no booking or history after a quote, every `400`/`404` including a date in the wrong format and a non-numeric cabin id |
Date rules run against a fixed clock (18 Dec 2026, `FixedClockConfig`), so results do not change with the calendar.

## Not covered, and why

- **Key expiry over HTTP.** Proven at unit and service level only; the API tests pin the clock, so 24 hours never pass inside them.
- **Front-desk writes racing a guest booking.** The old endpoints do not take the cabin lock (a known limitation in `DESIGN.md` §7), so there is no test claiming they are safe.
- **One key reused for two different cabins at the same instant.** Documented in `DESIGN.md`, not tested.
- **The concurrency tests show the lock working in these runs; they cannot prove that no interleaving anywhere is unsafe.** Removing the lock makes them fail.
- **A front-desk `PUT` on a guest booking dropping its stored price**, and **a replay after its cabin was deleted returning `404`**: documented behaviour, not tested.
- **The old `POST /api/bookings` writing a `CREATED` history event** is not asserted directly; history for front-desk `PUT` and `DELETE` is.
- **Malformed JSON and wrongly typed ids on the front desk's endpoints** keep Spring's default error body by design (`DESIGN.md` §7), so no test asserts an `ApiError` shape there.
- **Test speed.** Each Spring test class restarts the application per test (`@DirtiesContext`), the pattern the shipped tests use, which are left untouched. It is slower, but every test starts from the same seeded data without adding test-only reset methods to production repositories.
- **Out of scope:** data surviving a restart (in-memory by design until SE08), authentication (SE09), load and performance, and how Swagger UI renders the spec (checked by hand).
