# Toss Securities (`GET /tr/toss`)

Implementation notes. User-facing usage (headers, query params, response examples) is in `README.md`.

- Code: `api/TrGetterController`, `api/TrGetterService`, `client/toss` (Feign client and broker DTOs), `client/mudaeng` (output DTOs in the Mudaeng `/balance/toss` registration format), `configuration/TossConfig`.
- The response is the Mudaeng `/balance/toss` registration format, so the income backend can register it as is.

## Token

- A single token is stored globally in the static `TossConfig.key`. The `TossConfig` interceptor adds it to every request.
- Known limitation (documented in README): after one successful call, calls with any credentials reuse that token until it expires.
- Toss invalidates the previous token when a new one is issued, so token issuance stays `synchronized` and is never done per request.
