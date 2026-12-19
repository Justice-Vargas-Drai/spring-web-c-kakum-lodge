# Kakum Lodge: Cabins API

Spring Boot 4.1 / Java 21 API for Kakum Lodge's front desk, extended with a **retry-safe cabin booking feature for the guest app**. SE06 Spring Web Fundamentals lab.

| Document | What it holds |
| --- | --- |
| [`DESIGN.md`](DESIGN.md) | The API design, committed before any code: resources, URIs, verbs, status codes, behaviour on a repeated request |
| [`RATIONALE.md`](RATIONALE.md) | Why: the retry-safety mechanism, each status code, how seasonal pricing fits, the improvement |
| [`TESTING.md`](TESTING.md) | What the 67 tests prove, and what they do not cover |
| [`docs/openapi.json`](docs/openapi.json) | The OpenAPI 3.1 description, checked against the code by a test |

## What was added

| Method | Path | What it does |
| --- | --- | --- |
| POST | `/api/cabins/{cabinId}/bookings` | Book a cabin. Requires an `Idempotency-Key` header: a repeat replays the original `201`, never a second booking. Overlapping stays get `409`. |
| GET | `/api/cabins/{cabinId}/quote?checkIn=&checkOut=` | Availability and per-night price before booking (the improvement beyond the brief) |
| GET | `/api/bookings/{id}/history` | Every change ever made to a booking, still readable after it is deleted |

The ten existing endpoints (`/api/cabins`, `/api/bookings`) behave exactly as before; their 14 original tests are unchanged.

## Run it

Needs **JDK 21** (`java -version`). Maven is not required: the wrapper downloads the pinned version.

| | Git Bash, macOS, Linux | Windows PowerShell |
| --- | --- | --- |
| Run the tests | `./mvnw test` | `.\mvnw.cmd test` |
| Start the API on port 8080 | `./mvnw spring-boot:run` | `.\mvnw.cmd spring-boot:run` |

Then open **http://localhost:8080/swagger-ui.html** to read and try every endpoint.

## See a retry handled

Send the same booking twice with the same key. Both answers are `201` with the same id; the second carries `Idempotent-Replayed: true`.

Git Bash:

```bash
curl -i -X POST localhost:8080/api/cabins/3/bookings \
  -H "Content-Type: application/json" -H "Idempotency-Key: demo-1" \
  -d '{"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":5,"guestName":"Nana Asante","phone":"0277001122"}'
```

PowerShell:

```powershell
$body = '{"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":5,"guestName":"Nana Asante","phone":"0277001122"}'
Invoke-WebRequest -Method Post -Uri http://localhost:8080/api/cabins/3/bookings `
  -ContentType 'application/json' -Headers @{ 'Idempotency-Key' = 'demo-1' } -Body $body
```

## Configuration

Set in `src/main/resources/application.properties`, or override at start-up, for example `--kakum.booking.max-nights=20`.

| Property | Default | Meaning |
| --- | --- | --- |
| `kakum.idempotency.retention` | `PT24H` | How long an `Idempotency-Key` is remembered |
| `kakum.booking.max-nights` | `30` | Longest stay that can be quoted or booked |

## Keeping the OpenAPI file in step

`OpenApiContractTest` fails if `docs/openapi.json` differs from what the code generates. After changing an endpoint, start the API and re-export:

| Git Bash | PowerShell |
| --- | --- |
| `curl -s localhost:8080/v3/api-docs -o docs/openapi.json` | `curl.exe -s localhost:8080/v3/api-docs -o docs/openapi.json` |

## Layout

`controller` (HTTP only) → `service` (business rules: overlap, retry safety, pricing in `service.pricing`, history) → `repository` (in-memory storage). Request and response objects are in `dto`; entities never leave the service layer. Errors share one `ApiError` shape from `web.GlobalExceptionHandler`.

Data is held in memory and is reset when the API restarts.
