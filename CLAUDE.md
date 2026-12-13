# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository. It keeps only rules, pitfalls and decisions that the code does not show.

## Overview

trgetter is a local-only Spring Boot server. It fetches transaction data from brokerage Open APIs and returns it as JSON.

- `GET /tr/toss`: Toss Securities transaction history in the Mudaeng `/balance/toss` registration format
- `GET /tr/kis`: Korea Investment & Securities (KIS) domestic and overseas order executions in a KIS-specific format
- `GET /tr/kiwoom`: Kiwoom Securities domestic and US trade history (buys/sells, with fees and taxes) in a Kiwoom-specific format

Stack: Spring Boot 4.1, Java 21, Spring Cloud OpenFeign, Lombok, springdoc. The server binds to `127.0.0.1:8081` only (`application.yml`).

## Docs

Read only the files your task needs, and update the matching file when you change an endpoint.

- `README.md`: user-facing usage (headers, query params, response examples, caveats). Keep it in sync when an endpoint changes.
- `docs/brokers/toss.md`: Toss global token
- `docs/brokers/kis.md`: KIS headers and token cache, domestic/overseas TRs, mock trading, pagination, HTTP-200 errors, Feign wire format
- `docs/brokers/kiwoom.md`: Kiwoom spec source, token, TRs, pagination, HTTP-200 errors, number format

## Working rules

- Reply in Korean: progress updates, questions and final reports. Code comments, README and commit messages are Korean too. Code identifiers and technical terms stay as-is.
- Git branch strategy. The default branch is `master`.
  - "커밋해줘" → create a short-lived branch off an up-to-date `master` (`feat/<topic>` or `fix/<topic>`) and commit there. Don't commit directly on `master`, so `master` only moves through the merge step.
  - Commit messages follow recent `git log`: one Korean line without a prefix (e.g. `토스증권 거래내역 통화가 비면 시장 국가로 KRW/USD 채움`).
  - "머지하고 push해줘" (or a request to push to `master`) → `git push -u origin <branch>`, `git switch master`, `git pull --ff-only`, `git merge --ff-only <branch>`, `git push origin master`, then delete the branch on the remote and locally. If fast-forward fails, stop and ask instead of creating a merge commit.
  - After committing, offer the merge/push/delete step and wait for the request.
  - When running as the `trgetter` agent of the manager session (WebstormProjects), the agent definition decides commit timing, the log and the merge step.
  - `.idea/`, `build/`, `.gradle/` and `claude-output.md` stay out of commits.
- Conversation log: `claude-output.md` at the repo root (gitignored, not committed). It exists so the user can recall the conversation later.
  - After every turn, append the user's message verbatim as a `>` quote under `## 사용자`, then the reply exactly as shown to the user under `## Claude`. Newest at the bottom.
  - Clarifying questions and answers go under `## Claude (질문)` / `## 사용자 (답변)`.
  - Leave git turns out entirely: commit, push, merge and branch-delete requests and their replies are not logged.
  - Group each session's turns under `# 대화 기록: <topics> (<YYYY-MM-DD>)`, separated from the previous session by `---`.

## Commands

`java` is not on PATH on this machine. Set `JAVA_HOME` inside the command only (Git Bash); don't change the system environment variables.

```bash
export JAVA_HOME=/c/Users/RYZEN/.jdks/corretto-21.0.3
./gradlew test                                                    # all tests
./gradlew test --tests 'com.mudaeng.trgetter.api.KisControllerTests'  # single class
./gradlew build                                                   # tests + jar
./gradlew bootRun                                                 # run (http://127.0.0.1:8081, Swagger: /swagger-ui/index.html)
```

There is no linter configured. A server already on 8081 may be the user's own, so leave it running.

## Architecture

The request flow is the same for each broker:

1. The controller receives API credentials as request headers.
2. The service gets a cached access token, or issues one if needed.
3. For each account, the service calls the broker's Feign client and loops over pages.
4. It maps the broker DTOs to an output DTO and returns an array of `{account id, transactionList}`, oldest first.

- `api/`: controllers and services (`TrGetterService` = Toss, `KisService` = KIS, `KiwoomService` = Kiwoom)
- `client/toss`, `client/kis`, `client/kiwoom`: Feign interfaces and broker DTOs that mirror the API responses; KIS and Kiwoom output DTOs live in their broker folder
- `client/mudaeng`: Toss output DTOs (Mudaeng format)
- `configuration/`: per-Feign-client config classes

## Broker pitfalls

Details in `docs/brokers/`.

- Never issue a token per request, and never call the real broker APIs from tests or while checking a change. Every KIS token issuance sends the user a KakaoTalk notification and is rate-limited; Toss invalidates the previous token when a new one is issued.
- Toss keeps one global token (`TossConfig.key`), so calls with other credentials reuse it until it expires (documented in README). KIS and Kiwoom cache tokens per key.
- KIS and Kiwoom return errors with HTTP 200 (`rt_cd != "0"`, `return_code != 0`); map them to a 502.

## Conventions and pitfalls

- Feign config classes (`TossConfig`, `KisFeignConfig`) must **not** be annotated with `@Configuration`. Otherwise their beans apply to every Feign client.
- Output amounts and quantities are decimal strings built with `BigDecimal.toPlainString()`, to avoid exponent notation like `1E+1`.
- Jackson 3 is used (`tools.jackson.*`), but annotations still come from `com.fasterxml.jackson.annotation`.
- For a boolean JSON field named `isX`, name the Java field `x` and add `@JsonProperty("isX")`. A field named `isX` with a Lombok getter serializes both `isX` and `x`.
- Jackson 3 fails on missing or null values for primitive fields (`FAIL_ON_NULL_FOR_PRIMITIVES`), so test JSON must include primitive fields such as `settled`.

## Testing

- Controller tests use `@SpringBootTest` with `@AutoConfigureMockMvc` and replace the Feign client with `@MockitoBean`. In Boot 4, `@AutoConfigureMockMvc` is in `org.springframework.boot.webmvc.test.autoconfigure`.
- `KisFeignClientWireTests` and `KiwoomFeignClientWireTests` start a JDK `HttpServer` and point `kis.base-url` / `kiwoom.base-url` at it via `@DynamicPropertySource`. They check the actual requests the real Feign client sends.

## Code checks

Once, after finishing the work and before reporting it (or on the whole repo when the user asks), run the duplicate code check and the placement check in the `code-check` skill (`.claude/skills/code-check/SKILL.md`). Ask before refactoring or moving existing code.
