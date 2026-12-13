# Kiwoom Securities (`GET /tr/kiwoom`)

Implementation notes. User-facing usage is in `README.md`.

- Code: `api/KiwoomController`, `api/KiwoomService`, `client/kiwoom` (Feign client, broker DTOs, output DTOs).
- A local copy of Kiwoom's official spec is not in this repo. The public copy used here is `spec/kiwoom-rest-api-spec.json` in GitHub `SungmanHan/kiwoom-rest-api-java`, a JSON map keyed by TR code.

## Token and accounts

- Tokens use the same per-key cache as KIS. Token expiry comes from `expires_dt` (`yyyyMMddHHmmss`, KST).
- One app key is bound to one account, so there is no account parameter. `ka00001` returns the account number.

## Requests and TRs

- Every call is a `POST` with a JSON body. The TR code goes in the `api-id` header, and several TRs share one path (`/api/dostk/acnt`, `/api/us/acnt`).
- The order-execution TRs (`kt00007`, `ust21150`) accept only a single date. The endpoint uses the trade-history TRs instead, which accept a date range: `kt00015` (domestic, `tp=3` trades only, `gds_tp=1` domestic stocks) and `ust21100` (US, `tp=3`).
- In `kt00015`, `trde_dt` is the settlement date for trades and `cntr_dt` is the execution date.

## Pagination and errors

- The response header `cont-yn: Y` means more pages remain. The next request sends `cont-yn: Y` plus the `next-key` value from the response header.
- Errors arrive with HTTP 200 and `return_code != 0` in `KiwoomResponse`; they map to a 502.

## Number format

- Numbers are zero-padded signed strings and may contain commas (`"56,900"`) or use `--` for negatives. `KiwoomTransaction.decimal()` handles these.
- Domestic stock codes carry a 1-letter prefix (`A005930`).
