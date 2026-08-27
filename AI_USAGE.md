# AI Usage Disclosure

## Which tools

Claude Code (Anthropic), using the Claude Fable 5 model, running directly in my editor
with full read/write/terminal access to this repository.

## What I used it for

I described the exercise (from the challenge PDF) and asked it to plan, then build, the
whole service: package structure, the `Transaction` entity and enums, request/response
DTOs, the service layer with validation and status-transition rules, the REST controller,
a global exception handler, both test classes, and this documentation. It worked in a
plan-first mode: it proposed a full design (entity/DTO shape, status-transition rules, API
shape, error-handling strategy, test plan) before writing any code, which I reviewed and
approved. It also asked me two direct questions before starting: whether I had my actual
assigned variant (currencies/max amount/types) yet — I didn't, so it proceeded with
clearly-labelled placeholder defaults, centralized in `CurrencyCode`, `TransactionType`,
and `CreateTransactionRequest.MAX_AMOUNT` so the real variant is a small, localized edit —
and whether it should initialize git and commit incrementally per build stage, which I
asked it to do.

## What it generated

Essentially all of the Java in this repository: the entity/enum/DTO/service/controller/
exception classes, both test classes (`TransactionServiceTest`,
`TransactionControllerTest`), and the README/checklist content. The design decisions it
made and the reasoning behind them (client-supplied transaction ID as the dedupe key,
`String`+`@Pattern` instead of enum-typed DTO fields so an unrecognised value and any other
validation failure produce the same error shape, terminal-status rules with no same-status
no-op exception, empty-list instead of 404 for an empty customer lookup) are recorded in
the README rather than repeated here.

## What I changed, corrected, or rejected

- The first `git add -A` staged the entire `target/` build output before a `.gitignore`
  existed; caught this before committing and added `.gitignore` first, then re-staged only
  source files.
- Two unused-import/unused-field warnings surfaced by the IDE's diagnostics (an unused
  `RequestMapping` import in the controller, an unused `ObjectMapper` field in the
  controller test) were removed.
- I read through the generated validation table, the status-transition reasoning, and the
  API design decisions in the README and agree with the calls made — in particular, that
  the client supplies the Transaction ID (otherwise "reject a duplicate" is meaningless),
  and that terminal statuses should be strictly terminal rather than allowing a same-status
  no-op.

## Anything it got wrong that had to be fixed

Nothing functionally wrong made it past the compile/test/manual-verification steps below —
the two corrections above were both hygiene issues (a build-output directory nearly
committed, two unused imports/fields), not logic bugs. No test was written to pass
trivially without checking anything meaningful; each assertion checks a specific status
code, body field, or list size tied to the scenario under test.

## How I checked the final result actually works

- `./mvnw clean test` passes: 16 tests, 0 failures, 0 errors (full output in
  `TEST_RESULTS.txt`).
- Beyond the automated tests, I ran the app locally (`./mvnw spring-boot:run`) and
  exercised all four operations by hand with `curl`: create, duplicate-ID rejection,
  validation rejection (negative amount + invalid currency together, confirming
  `fieldErrors` reports both), get by ID (existing and missing), an allowed status
  transition (`PENDING → COMPLETED`), a rejected one (`COMPLETED → FAILED`), and the
  customer lookup both with and without matching transactions — confirming the JSON shape
  and HTTP status code returned for each case matches what the README documents.
- I can walk through and modify every class in this repository; nothing here is submitted
  without my having read and understood it.
