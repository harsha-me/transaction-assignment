# Transaction Starter Project

This is the starter project for the Customer Transactions exercise, completed for the
Toucan Payments 2026 Fresher Engineering Trainee Programme challenge.

## Before you start

The first thing you should do after cloning the repository is:

### Linux / macOS

```bash
./mvnw clean test
```

### Windows

```bat
mvnw.cmd clean test
```

The sample test should pass before you begin implementing the exercise.

## What is already provided

- Java 17
- Spring Boot
- Maven wrapper
- Spring Web
- Spring Data JPA
- H2 embedded database
- JUnit / Spring Boot Test

## Understanding of the problem

Build a small transaction-processing service with four operations: create a transaction
(validated, rejecting invalid input and duplicate Transaction IDs), retrieve one by
Transaction ID, update a transaction's status under a defined set of rules, and list all
transactions for a given Customer ID. The brief deliberately leaves package structure,
entity/DTO design, validation rules, status-transition rules, error handling, and API
shape up to the candidate — those decisions, and the reasoning behind them, are recorded
below.

## Assumptions

- **Transaction ID is client-supplied, not server-generated.** This is the only reading
  under which "reject a duplicate Transaction ID" is a meaningful requirement — if the
  server generated IDs, they could never collide. It's treated the way a real payment
  gateway treats a caller-supplied reference: an idempotency key.
- The **variant-specific values** below (permitted currencies, transaction types, maximum
  amount) are placeholder defaults, not yet the candidate's assigned variant. They are
  each centralized in exactly one place, so swapping in the real variant is a one-line
  change (see "Known limitations").
- No `Customer` entity/table exists — `customerId` is a plain string foreign key with no
  referential integrity enforced. Out of scope: the brief only asks for transaction CRUD.
- Money is modelled as `BigDecimal`, never `double`/`float`.
- The initial status of a newly created transaction is always `PENDING`, assigned by the
  server — a client cannot set the initial status.

## Transaction fields

Every transaction contains:

- Transaction ID (`transactionId`) — client-supplied, unique, immutable
- Customer ID (`customerId`)
- Amount (`amount`)
- Currency (`currency`)
- Transaction Type (`transactionType`)
- Transaction Status (`status`) — server-assigned and server-controlled

Plus `createdAt` / `updatedAt` timestamps, set by the service.

### Validation rules

| Field | Rule |
|---|---|
| `transactionId` | Required, 1–64 characters, letters/digits/hyphen/underscore only. Must not already exist (checked in the service, not an annotation — it's a cross-record check). |
| `customerId` | Required, 1–64 characters, letters/digits/hyphen/underscore only. |
| `amount` | Required, greater than 0, at most 2 decimal places, must not exceed the configured maximum (placeholder default: `1,000,000.00`, see `CreateTransactionRequest.MAX_AMOUNT`). |
| `currency` | Required, must be one of the permitted set (placeholder default: `USD, EUR, GBP, INR`, see `CurrencyCode`). |
| `transactionType` | Required, must be one of the permitted set (placeholder default: `PAYMENT, REFUND, TRANSFER, WITHDRAWAL, DEPOSIT`, see `TransactionType`). |
| Initial status | Not accepted from the client at all — always set to `PENDING` by the server. |

**Why `currency`/`transactionType` are `String` + `@Pattern` in the request DTO rather than
typed as the enum directly:** if the field were the enum type, Jackson would reject an
unrecognised value while deserialising the request body (`HttpMessageNotReadableException`),
*before* Bean Validation runs — a different, less consistent error shape than a validation
failure, for what is really the same class of problem. Keeping the field a `String` until
after validation means every input problem — blank, wrong format, or not in the allowed
set — produces the same field-level `400`. The service converts to the enum via
`valueOf(...)` only once validation has already guaranteed a legal value.

### Status transition rules

Three statuses: `PENDING`, `COMPLETED`, `FAILED`.

- `PENDING` is the only non-terminal status, assigned automatically at creation.
- Allowed transitions: `PENDING → COMPLETED`, `PENDING → FAILED`.
- Everything else is rejected with `409 Conflict` — including transitioning out of a
  terminal state, **and** re-setting a terminal status to itself (`COMPLETED → COMPLETED`
  is rejected too, not treated as a no-op).

**Reasoning:** once a transaction is `COMPLETED`, money has conceptually moved. A
correction is modelled as a *new* transaction (e.g. a `REFUND`-typed one), not a mutation
of the original record — this keeps the transaction history an immutable audit trail,
which matters specifically in a payments domain. Similarly, a `FAILED` transaction that
needs retrying is resubmitted under a new Transaction ID rather than resurrected in place.
Treating both terminal states as *strictly* terminal (no same-status exception) is one
uniform, easy-to-test rule rather than a special-cased idempotent no-op; the no-op case was
considered and deliberately rejected for simplicity (see "Known limitations").

The rule lives on the enum itself (`TransactionStatus.canTransitionTo`), since it's
inherent domain knowledge rather than incidental service logic.

## API endpoints

| Operation | Method & Path | Request body | Success | Failure |
|---|---|---|---|---|
| A. Create transaction | `POST /api/transactions` | `CreateTransactionRequest` | `201 Created` + `Location: /api/transactions/{transactionId}` + body | `400` invalid input, `409` duplicate Transaction ID |
| B. Get transaction | `GET /api/transactions/{transactionId}` | — | `200 OK` + body | `404` not found |
| C. Update transaction status | `PATCH /api/transactions/{transactionId}/status` | `UpdateTransactionStatusRequest` | `200 OK` + updated body | `400` invalid status literal, `404` not found, `409` illegal transition |
| D. Get customer transactions | `GET /api/customers/{customerId}/transactions` | — | `200 OK` + array (possibly empty) | — |

Notes on the API design:
- `PATCH`, not `PUT`, for the status update — it mutates one field, not the whole resource.
- The status-update path is a sub-resource (`.../status`) rather than overloading the main
  update body, to make the single-field-mutation intent explicit in the URL.
- The customer lookup lives on `TransactionController`, nested under
  `/api/customers/{customerId}/transactions` — there is no separate `Customer`
  entity/controller in this exercise, so this is a URL-shape choice, not an oversight.
- A customer with no transactions returns `200` with an empty array, not `404` — `404` is
  reserved for single-resource lookups (operation B); an empty collection for "nothing
  found" is standard REST practice for a collection endpoint.

Every error response uses one consistent shape:
```json
{
  "timestamp": "2026-08-27T10:15:30Z",
  "status": 404,
  "error": "Not Found",
  "message": "Transaction not found: TX-123",
  "path": "/api/transactions/TX-123",
  "fieldErrors": null
}
```
`fieldErrors` (a list of `{field, message}`) is populated only for Bean Validation
failures on create/update-status requests.

## How I approached testing

Two layers, 16 tests total:

- **`TransactionServiceTest`** — Mockito, mocked repository, no Spring context. Fast,
  isolates the business rules: duplicate rejection, not-found handling, allowed/rejected
  status transitions, and empty-list behaviour for a customer with no transactions.
- **`TransactionControllerTest`** — `@SpringBootTest` + `MockMvc` against the real H2
  database (consistent with the provided sample test's `@SpringBootTest` style), with
  `@Transactional` rolling back each test's writes. Covers the four minimum-required cases
  (successful creation, validation rejection, duplicate-ID rejection, get of a
  non-existent transaction) plus get-by-ID success, status-transition success/failure, and
  customer lookup with and without matches.

All 16 tests were also verified manually end-to-end against a locally running instance
(`./mvnw spring-boot:run` + `curl`) for every operation and its main failure modes, so the
passing test suite isn't the only evidence the service behaves correctly.

## Known limitations

- No authentication/authorization on any endpoint.
- No pagination on the customer-transactions endpoint (fine at exercise scale; would
  matter for a customer with many transactions in production).
- No optimistic locking (`@Version`) on status updates — a `DataIntegrityViolationException`
  handler covers the concurrent-duplicate-*create* race via the DB's unique constraint, but
  a concurrent double status-update isn't specially guarded beyond normal transactional
  behaviour.
- In-memory H2 — all data is lost on restart, matching the provided configuration.
- Amount, currency, and transaction type are immutable after creation; only status changes.
- The terminal-status rule has no same-status no-op exception: re-issuing the same status
  on an already-terminal transaction is rejected as a `409`, the same as any other illegal
  transition, rather than silently succeeding.
- The variant-specific values (permitted currencies/types, maximum amount) are placeholder
  defaults, not yet the candidate's actual assigned variant. Swapping them in requires only
  editing `CurrencyCode.java`, `TransactionType.java`, and
  `CreateTransactionRequest.MAX_AMOUNT`.

## What I'd improve with more time

- Pagination on the customer-transactions endpoint.
- Authentication/authorization.
- Optimistic locking (`@Version`) on the transaction entity.
- A status-change audit/history table, so the full lifecycle of a transaction is
  queryable, not just its current status.
- A distinct idempotency-key header, separate from `transactionId`, for safe request
  retries at the HTTP layer.
- OpenAPI/Swagger documentation generated from the controller.

## Test run output

See `TEST_RESULTS.txt` in the repository root for the full `./mvnw clean test` output
captured from a clean build.
