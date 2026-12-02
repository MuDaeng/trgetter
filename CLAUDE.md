# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Overview

trgetter is a local-only Spring Boot server. It fetches transaction data from brokerage Open APIs and returns it as JSON. User-facing usage (headers, query params, response examples, caveats) is documented in `README.md`. Keep README in sync when changing an endpoint.

- `GET /tr/toss`: Toss Securities transaction history in the Mudaeng `/balance/toss` registration format
- `GET /tr/kis`: Korea Investment & Securities (KIS) domestic and overseas order executions in a KIS-specific format
- `GET /tr/kiwoom`: Kiwoom Securities domestic and US trade history (buys/sells, with fees and taxes) in a Kiwoom-specific format

Stack: Spring Boot 4.1, Java 21, Spring Cloud OpenFeign, Lombok, springdoc. The server binds to `127.0.0.1:8081` only (`application.yml`).

## Commands

`java` is not on PATH on this machine. Set `JAVA_HOME` first (Git Bash):

```bash
export JAVA_HOME=/c/Users/RYZEN/.jdks/corretto-21.0.3
./gradlew test                                                    # all tests
./gradlew test --tests 'com.mudaeng.trgetter.api.KisControllerTests'  # single class
./gradlew bootRun                                                 # run (http://127.0.0.1:8081, Swagger: /swagger-ui/index.html)
```

There is no linter configured.

## Architecture

The request flow is the same for each broker:

1. The controller receives API credentials as request headers.
2. The service gets a cached access token, or issues one if needed.
3. For each account, the service calls the broker's Feign client and loops over pages.
4. It maps the broker DTOs to an output DTO and returns an array of `{account id, transactionList}`, oldest first.

- `api/`: controllers and services (`TrGetterService` = Toss, `KisService` = KIS, `KiwoomService` = Kiwoom)
- `client/toss`, `client/kis`, `client/kiwoom`: Feign interfaces and broker DTOs that mirror the API responses
- `client/mudaeng`: Toss output DTOs (Mudaeng format)
- `client/kis/KisOrderExecution` and `KisAccountOrderExecutions`: KIS output DTOs
- `configuration/`: per-Feign-client config classes

### Token handling differs between brokers

- **Toss** stores a single token globally in the static `TossConfig.key`. The `TossConfig` interceptor adds it to every request. This is a known limitation, documented in README: after one successful call, calls with any credentials reuse that token until it expires. Toss also invalidates the previous token when a new one is issued, so token issuance stays `synchronized`.
- **Kiwoom** uses the same per-key cache as KIS. Token expiry comes from `expires_dt` (`yyyyMMddHHmmss`, KST).
- **KIS** passes all headers per call (`authorization`, `appkey`, `appsecret`, `tr_id`, `custtype`, `tr_cont`) as `@RequestHeader Map`. Tokens are cached in a `ConcurrentHashMap` keyed by `appKey + sha256(appSecret)`. Every KIS token issuance sends the user a KakaoTalk notification and is rate-limited, so never issue a token per request.

### KIS specifics

- KIS has no account-list API, so accounts come from the `accountNo` header.
- Domestic executions use one endpoint with different `tr_id` values: `TTTC0081R` for the last 3 months and `CTSC9215R` for older dates. `KisService` splits the date range at `today(KST) - 3 months`.
- Overseas executions use `TTTS3035R`, with dates in local market time.
- Mock trading (`kis.mock: true`) replaces the first letter of `tr_id` with `V` and disallows some overseas filters.
- Pagination: the response header `tr_cont` is `M` or `F` while more pages remain. The next request sends `tr_cont: N` plus the `ctx_area_*` keys from the body. That is why the KIS Feign methods return `ResponseEntity`.
- KIS can return errors with HTTP 200. Check `rt_cd != "0"` in `KisResponse`; it maps to a 502.
- Feign renders empty query values as `NAME` instead of `NAME=`. `KisFeignConfig` wraps the Feign `Client` to add the `=`, because KIS expects every parameter to be present. `KisFeignClientWireTests` verifies the real wire format.
- KIS sends numbers as strings. DTOs keep them as `String`, and `KisOrderExecution` converts them.

### Kiwoom specifics

- A local copy of Kiwoom's official spec is not in this repo. The public copy used here is `spec/kiwoom-rest-api-spec.json` in GitHub `SungmanHan/kiwoom-rest-api-java`, a JSON map keyed by TR code.
- Every call is a `POST` with a JSON body. The TR code goes in the `api-id` header, and several TRs share one path (`/api/dostk/acnt`, `/api/us/acnt`).
- One app key is bound to one account, so there is no account parameter. `ka00001` returns the account number.
- The order-execution TRs (`kt00007`, `ust21150`) accept only a single date. The endpoint uses the trade-history TRs instead, which accept a date range: `kt00015` (domestic, `tp=3` trades only, `gds_tp=1` domestic stocks) and `ust21100` (US, `tp=3`).
- Pagination: the response header `cont-yn: Y` means more pages remain. The next request sends `cont-yn: Y` plus the `next-key` value from the response header.
- Errors arrive with HTTP 200 and `return_code != 0` in `KiwoomResponse`; they map to a 502.
- Numbers are zero-padded signed strings and may contain commas (`"56,900"`) or use `--` for negatives. `KiwoomTransaction.decimal()` handles these. Domestic stock codes carry a 1-letter prefix (`A005930`).
- In `kt00015`, `trde_dt` is the settlement date for trades and `cntr_dt` is the execution date.

### Conventions and pitfalls

- Feign config classes (`TossConfig`, `KisFeignConfig`) must **not** be annotated with `@Configuration`. Otherwise their beans apply to every Feign client.
- Output amounts and quantities are decimal strings built with `BigDecimal.toPlainString()`, to avoid exponent notation like `1E+1`.
- Jackson 3 is used (`tools.jackson.*`), but annotations still come from `com.fasterxml.jackson.annotation`.
- For a boolean JSON field named `isX`, name the Java field `x` and add `@JsonProperty("isX")`. A field named `isX` with a Lombok getter serializes both `isX` and `x`.
- Jackson 3 fails on missing or null values for primitive fields (`FAIL_ON_NULL_FOR_PRIMITIVES`), so test JSON must include primitive fields such as `settled`.
- Code comments, README, and commit messages are written in Korean.

## Git workflow

Do every feature or fix on a new branch. Do not commit directly to `master`.

1. Create a branch from an up-to-date `master` (`git switch -c <branch>`).
2. Commit the work on that branch.
3. Push the branch (`git push -u origin <branch>`).
4. Merge it into `master` and push `master`.
5. Delete the branch locally and on the remote (`git branch -d <branch>`, `git push origin --delete <branch>`).

## Testing

- Controller tests use `@SpringBootTest` with `@AutoConfigureMockMvc` and replace the Feign client with `@MockitoBean`. In Boot 4, `@AutoConfigureMockMvc` is in `org.springframework.boot.webmvc.test.autoconfigure`.
- `KisFeignClientWireTests` and `KiwoomFeignClientWireTests` start a JDK `HttpServer` and point `kis.base-url` / `kiwoom.base-url` at it via `@DynamicPropertySource`. They check the actual requests the real Feign client sends.
