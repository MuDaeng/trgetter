# trgetter

증권사 Open API에서 거래내역을 조회해 돌려주는 **로컬 전용** 서버입니다.

- 토스증권: 거래내역 → Mudaeng `/balance/toss` 등록 형식 (`GET /tr/toss`)
- 한국투자증권: 국내·해외 주문체결내역 (`GET /tr/kis`)
- 키움증권: 국내·미국 매매 거래내역 (`GET /tr/kiwoom`)

## 요구 사항

- Java 21
- 토스증권 Open API의 client ID / client secret
- 한국투자증권 KIS Developers의 App Key / App Secret
- 키움증권 REST API의 App Key / Secret Key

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
- `currency`가 비어 오면 `marketCountry`가 `KR`이면 `KRW`, `US`이면 `USD`로 채웁니다.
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

### `GET /tr/kis`

| 헤더 | 설명 |
|---|---|
| `appKey` | 한국투자증권 App Key |
| `appSecret` | 한국투자증권 App Secret |
| `accountNo` | 계좌번호 `12345678-01` (하이픈 생략 가능, 쉼표로 여러 개) |

| 쿼리 | 설명 |
|---|---|
| `startDate` | 조회 시작일 `YYYY-MM-DD` (필수) |
| `endDate` | 조회 종료일 `YYYY-MM-DD` (없으면 오늘) |

```bash
curl "http://127.0.0.1:8081/tr/kis?startDate=2026-01-01" \
  -H "appKey: <APP_KEY>" \
  -H "appSecret: <APP_SECRET>" \
  -H "accountNo: 12345678-01,87654321-01"
```

**동작**

- 한국투자증권에는 계좌 목록 API가 없어서 `accountNo` 헤더로 받은 계좌를 순서대로 조회해 배열로 돌려줍니다.
- 계좌마다 국내 주식(KRX·NXT)과 해외 주식 주문체결내역을 합쳐 `orderDate`, `orderTime` 기준 오래된 순으로 정렬합니다. 체결된 주문만 포함합니다.
- 국내는 오늘 기준 3개월 이내와 그 이전을 다른 TR(`TTTC0081R` / `CTSC9215R`)로 조회해야 해서, 기간을 3개월 경계에서 나눠 자동으로 두 번 조회합니다.
- 해외 주문의 날짜·시각은 **현지 기준**입니다.
- 수량·금액은 십진수 문자열(`"123.45"`)입니다. `executedPrice`는 체결 평균가입니다.
- **수수료·세금·결제일은 주문체결 API에 없어서 응답에 없습니다.**

**응답 예시**

```json
[
  {
    "accountNo": "12345678-01",
    "transactionList": [
      {
        "market": "DOMESTIC",
        "orderDate": "2026-01-02",
        "orderTime": "091530",
        "orderNo": "0000123456",
        "side": "BUY",
        "symbol": "005930",
        "name": "삼성전자",
        "exchange": "KRX",
        "currency": "KRW",
        "orderQuantity": "10",
        "executedQuantity": "10",
        "executedPrice": "55000",
        "executedAmount": "550000"
      },
      {
        "market": "OVERSEAS",
        "orderDate": "2026-01-05",
        "orderTime": "223000",
        "orderNo": "0000054321",
        "side": "SELL",
        "symbol": "AAPL",
        "name": "애플",
        "exchange": "NASD",
        "currency": "USD",
        "orderQuantity": "2",
        "executedQuantity": "2",
        "executedPrice": "190.5",
        "executedAmount": "381"
      }
    ]
  }
]
```

`currency`는 국내는 항상 `KRW`입니다. 해외는 KIS가 통화를 비워 보내면 미국 거래소(NASD/NYSE/AMEX)는 `USD`로 채우고, 그 외 거래소는 `null`로 둡니다.

**모의투자**

`application.yml`의 `kis` 설정을 바꾸면 모의투자 서버로 조회합니다. 모의투자에서는 TR ID 첫 글자가 `V`로 바뀌고, 해외 조회 조건 일부(종목·거래소·정렬 지정)를 쓸 수 없습니다.

```yaml
kis:
  base-url: https://openapivts.koreainvestment.com:29443
  mock: true
```

### `GET /tr/kiwoom`

| 헤더 | 설명 |
|---|---|
| `appKey` | 키움증권 App Key |
| `secretKey` | 키움증권 Secret Key |

| 쿼리 | 설명 |
|---|---|
| `startDate` | 조회 시작일 `YYYY-MM-DD` (필수) |
| `endDate` | 조회 종료일 `YYYY-MM-DD` (없으면 오늘) |

```bash
curl "http://127.0.0.1:8081/tr/kiwoom?startDate=2026-01-01" \
  -H "appKey: <APP_KEY>" \
  -H "secretKey: <SECRET_KEY>"
```

**동작**

- 키움은 앱 키 하나가 계좌 하나에 묶여 있어서 계좌번호를 받지 않습니다. 계좌번호는 `ka00001`로 조회해 채우고, 배열 원소는 항상 1개입니다.
- 국내는 위탁종합거래내역(`kt00015`, 국내주식·매매만), 미국은 미국주식 거래내역(`ust21100`, 매매만)으로 기간을 한 번에 조회하고, 합쳐서 `tradeDate` 기준 오래된 순으로 정렬합니다.
- `tradeDate`는 키움 원장의 거래일자로, 국내 매매는 **결제일**입니다. 국내는 체결일을 `executionDate`로 따로 줍니다(미국은 `null`).
- 수량·금액은 십진수 문자열이고, 국내는 원화, 미국은 외화(USD) 기준입니다. `tax`는 국내는 거래세·농특세와 소득세·주민세의 합, 미국은 거래세(외)입니다. `netAmount`는 정산금액입니다.

**응답 예시**

```json
[
  {
    "accountNo": "0123456789",
    "transactionList": [
      {
        "market": "DOMESTIC",
        "tradeDate": "2026-01-06",
        "executionDate": "2026-01-02",
        "tradeNo": "000000001",
        "side": "SELL",
        "symbol": "005930",
        "isinCode": "KR7005930003",
        "name": "삼성전자",
        "exchange": null,
        "currency": "KRW",
        "quantity": "1",
        "price": "56900",
        "amount": "56900",
        "commission": "0",
        "tax": "102",
        "netAmount": "56798"
      },
      {
        "market": "US",
        "tradeDate": "2026-01-07",
        "executionDate": null,
        "tradeNo": "000000001",
        "side": "BUY",
        "symbol": "BAC",
        "isinCode": "US0605051046",
        "name": "뱅크오브아메리카",
        "exchange": "미국",
        "currency": "USD",
        "quantity": "20",
        "price": "54.13",
        "amount": "1082.6",
        "commission": "2.7",
        "tax": "0",
        "netAmount": "1085.3"
      }
    ]
  }
]
```

`currency`는 키움이 통화를 비워 보내면 국내는 `KRW`, 미국은 `USD`로 채웁니다.

모의투자는 `application.yml`의 `kiwoom.base-url`을 `https://mockapi.kiwoom.com`으로 바꾸면 됩니다.

## 주의사항

- **외부에 공개하지 마세요.** 서버는 `127.0.0.1`에만 바인딩되어 다른 PC에서는 접속할 수 없습니다. 헤더로 시크릿을 받으므로 인증·HTTPS 없이 외부에 노출하면 안 됩니다.
- **토스: 같은 키를 다른 프로그램과 함께 쓰지 마세요.** 토스는 토큰을 새로 발급하면 이전 토큰을 무효화합니다. 같은 client ID를 다른 프로그램(자동매매 등)에서도 쓰면 서로의 토큰을 무효화해 401이 날 수 있습니다.
- **토스: 서버 하나에는 한 사람의 키만 쓰세요.** 현재 토스 토큰은 서버 전체에서 하나만 캐시됩니다. 토큰이 만료되기 전에는 다른 `clientId`·`clientSecret` 헤더로 호출해도 처음 발급한 키의 토큰으로 조회됩니다. (한국투자증권·키움증권 토큰은 키별로 따로 캐시합니다.)
- **한국투자증권: 토큰을 발급할 때마다 카카오 알림톡이 옵니다.** 토큰은 1일 동안 유효하고 서버가 키별로 캐시하므로, 서버를 다시 시작하지 않으면 하루에 한 번 정도만 발급합니다.
- **한국투자증권: 3개월 이전 내역은 장 종료(15:30) 이후에 조회하세요.** 장중에는 서버 부하로 응답이 늦을 수 있고, 조회 기간은 짧을수록 좋다고 안내되어 있습니다.
- **키움증권: 점검 시간에는 조회가 실패합니다.** 점검 중에는 토큰 API가 JSON 대신 HTML 안내 페이지를 돌려줍니다.
- client ID·secret, App Key·Secret, 계좌번호를 코드나 설정 파일에 넣어 커밋하지 마세요.
