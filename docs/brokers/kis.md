# Korea Investment & Securities, KIS (`GET /tr/kis`)

Implementation notes. User-facing usage is in `README.md`.

- Code: `api/KisController`, `api/KisService`, `client/kis` (Feign client, broker DTOs, and the output DTOs `KisOrderExecution` / `KisAccountOrderExecutions`), `configuration/KisFeignConfig`.

## Token and headers

- All headers are passed per call (`authorization`, `appkey`, `appsecret`, `tr_id`, `custtype`, `tr_cont`) as `@RequestHeader Map`.
- Tokens are cached in a `ConcurrentHashMap` keyed by `appKey + sha256(appSecret)`.
- Every KIS token issuance sends the user a KakaoTalk notification and is rate-limited, so never issue a token per request.

## Accounts and TRs

- KIS has no account-list API, so accounts come from the `accountNo` header.
- Domestic executions use one endpoint with different `tr_id` values: `TTTC0081R` for the last 3 months and `CTSC9215R` for older dates. `KisService` splits the date range at `today(KST) - 3 months`.
- Overseas executions use `TTTS3035R`, with dates in local market time.
- Mock trading (`kis.mock: true`) replaces the first letter of `tr_id` with `V` and disallows some overseas filters.

## Pagination and errors

- The response header `tr_cont` is `M` or `F` while more pages remain. The next request sends `tr_cont: N` plus the `ctx_area_*` keys from the body. That is why the KIS Feign methods return `ResponseEntity`.
- KIS can return errors with HTTP 200. Check `rt_cd != "0"` in `KisResponse`; it maps to a 502.

## Wire format

- Feign renders empty query values as `NAME` instead of `NAME=`. `KisFeignConfig` wraps the Feign `Client` to add the `=`, because KIS expects every parameter to be present. `KisFeignClientWireTests` verifies the real wire format.
- KIS sends numbers as strings. DTOs keep them as `String`, and `KisOrderExecution` converts them.
