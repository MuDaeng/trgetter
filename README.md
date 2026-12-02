# trgetter

토스증권 Open API에서 거래내역을 조회해 Mudaeng `/balance/toss` 등록 형식으로 돌려주는 **로컬 전용** 서버입니다.

## 요구 사항

- Java 21
- 토스증권 Open API의 client ID / client secret

## 실행

```bash
./gradlew bootRun          # Windows: gradlew.bat bootRun
```

서버는 `http://127.0.0.1:8081`에서 열립니다.

- Swagger UI: http://127.0.0.1:8081/swagger-ui/index.html
- OpenAPI 문서: http://127.0.0.1:8081/api-docs

## API

### `GET /tr/toss`

| 헤더 | 설명 |
|---|---|
| `clientId` | 토스증권 Open API client ID |
| `clientSecret` | 토스증권 Open API client secret |

```bash
curl http://127.0.0.1:8081/tr/toss \
  -H "clientId: <CLIENT_ID>" \
  -H "clientSecret: <CLIENT_SECRET>"
```

> Windows PowerShell에서는 `curl` 대신 `curl.exe`를 쓰고, 줄바꿈 `\`를 빼고 한 줄로 입력하세요.

**동작**

- 토스 계좌 목록에 나온 순서대로 계좌마다 거래내역 전체(모든 페이지)를 조회해 배열로 돌려줍니다.
- 포함하는 거래 유형: `BUY`, `SELL`, `SECURITIES_TRANSFER_IN`, `SECURITIES_TRANSFER_OUT` (이벤트·소수점 주식 입고 등)
- 취소 거래는 빼고, 오래된 거래부터 정렬합니다.
- 금액·수량은 십진수 문자열(`"123.45"`)이고, `commission`·`tax`는 값이 없으면 `"0"`입니다.
- 계좌가 없으면 `[]`를 돌려줍니다.
- 각 원소의 `transactionList`는 Mudaeng `/balance/toss` 요청 본문의 `transactionList`와 같은 형식입니다.

**응답 예시**

```json
[
  {
    "accountSeq": 1,
    "transactionList": [
      {
        "transactionType": "BUY",
        "marketCountry": "KR",
        "currency": "KRW",
        "symbol": "005930",
        "assetClass": "STOCK",
        "isinCode": "KR7005930003",
        "quantity": "10",
        "filledPrice": "55000",
        "amount": "550000",
        "commission": "82",
        "tax": "0",
        "netAmount": "550082",
        "exchangeRate": null,
        "settlementDate": "2026-01-06",
        "settled": true,
        "transactionTime": "2026-01-02T09:15:30+09:00",
        "isCancellation": false
      }
    ]
  },
  {
    "accountSeq": 2,
    "transactionList": []
  }
]
```

## 주의사항

- **외부에 공개하지 마세요.** 서버는 `127.0.0.1`에만 바인딩되어 다른 PC에서는 접속할 수 없습니다. 헤더로 시크릿을 받으므로 인증·HTTPS 없이 외부에 노출하면 안 됩니다.
- **같은 키를 다른 프로그램과 함께 쓰지 마세요.** 토스는 토큰을 새로 발급하면 이전 토큰을 무효화합니다. 같은 client ID를 다른 프로그램(자동매매 등)에서도 쓰면 서로의 토큰을 무효화해 401이 날 수 있습니다.
- **서버 하나에는 한 사람의 키만 쓰세요.** 현재 토큰은 서버 전체에서 하나만 캐시됩니다. 토큰이 만료되기 전에는 다른 `clientId`·`clientSecret` 헤더로 호출해도 처음 발급한 키의 토큰으로 조회됩니다.
- client ID·secret을 코드나 설정 파일에 넣어 커밋하지 마세요.
