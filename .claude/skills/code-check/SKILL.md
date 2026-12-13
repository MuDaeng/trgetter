---
name: code-check
description: Duplicate code check and placement check for trgetter. Run once after finishing a change and before reporting it, or when the user asks for a whole-repo check.
---

# Code check (trgetter)

Run both checks once, after finishing the work and before reporting it, on the touched files and their neighbours. Run them on the whole repo when the user asks. Report in Korean. Ask before refactoring or moving existing code, because shared helpers and moves change several call sites at once.

## Duplicate code check

Look for duplicated source: the same or nearly the same method or expression in two or more places. Typical cases here, because each broker follows the same flow:

- Token caching and expiry checks copied between `KisService` and `KiwoomService` (they share the same per-key cache idea).
- Pagination loops (KIS `tr_cont`, Kiwoom `cont-yn`) and HTTP-200 error checks (`rt_cd`, `return_code` → 502) written twice in one broker.
- Decimal parsing and `BigDecimal.toPlainString()` output formatting repeated instead of the broker's helper (`KiwoomTransaction.decimal()`, `KisOrderExecution` conversions).
- Date-range splitting or KST date handling repeated inline.

Report in two groups:

- **확장 가능성 있음 (공통화 대상):** generic logic used, or likely to be used, by several brokers or endpoints. Name each copy (`file:line`), the shared helper it should become and where it goes, and whether tests cover it.
- **확장 가능성 없음 (유지):** code that only looks alike: a broker-specific rule (KIS `tr_id` split, Kiwoom TR codes, Toss global token), a one-off, or similar shapes with different meaning. Say briefly why each stays.

If nothing is duplicated, say so in one line.

## Placement check

Check that each class, method or constant you added or moved fits where it goes:

- `api/`: controllers (headers and params in, JSON out) and services (token, accounts, paging, mapping). One controller/service pair per broker.
- `client/<broker>/`: the Feign interface and DTOs that mirror that broker's API. Output DTOs live with their broker (`client/kis/KisOrderExecution`) or in `client/mudaeng` for the Toss → Mudaeng format.
- `configuration/`: per-Feign-client config classes, never annotated with `@Configuration` (see `CLAUDE.md`).
- Broker-specific parsing belongs in that broker's DTO or service, not in another broker's package.
- Unit tests sit in the same package as the class under `src/test/java` (`client/kis/KisOrderExecutionTests`); controller and Feign wire tests sit in `api/`.

Put new code in the natural place from the start and mention it in one line of the report. For existing code in the wrong place, report in two groups: **옮기는 게 자연스러움** (`file:line`, where it should go and why) and **지금 위치가 자연스러움 (유지)** (briefly why). If everything fits, say so in one line.
