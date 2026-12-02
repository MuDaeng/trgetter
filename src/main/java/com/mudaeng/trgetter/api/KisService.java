package com.mudaeng.trgetter.api;

import com.mudaeng.trgetter.client.kis.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class KisService {

    /** 만료 직전 요청 실패를 막기 위해 만료 60초 전에 재발급 */
    private static final long EXPIRY_MARGIN_SECONDS = 60;
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter YYYYMMDD = DateTimeFormatter.BASIC_ISO_DATE;
    /** 8자리-2자리 (하이픈 생략 가능) */
    private static final Pattern ACCOUNT_NO = Pattern.compile("(\\d{8})-?(\\d{2})");

    /** 국내 주문체결 tr_id: 최근 3개월 이내 / 3개월 이전 */
    private static final String TR_DOMESTIC_RECENT = "TTTC0081R";
    private static final String TR_DOMESTIC_OLD = "CTSC9215R";
    private static final String TR_OVERSEAS = "TTTS3035R";

    private record CachedToken(String accessToken, Instant expiresAt) {}

    private record Account(String cano, String productCode) {
        String display() {
            return cano + "-" + productCode;
        }
    }

    private final KisFeignClient kisFeignClient;
    /** 모의투자 여부 (tr_id 첫 글자를 V로 바꾸고 모의투자에서 못 쓰는 조회 조건을 뺌) */
    private final boolean mock;
    /** 페이지 사이 대기 시간 (초당 호출 수 제한: 실전 20건, 모의 2건) */
    private final long pageIntervalMillis;
    /** appKey + appSecret 해시별 토큰 (키마다 따로 캐시해서 다른 키로 호출하면 새로 인증함) */
    private final Map<String, CachedToken> tokens = new ConcurrentHashMap<>();

    public KisService(KisFeignClient kisFeignClient, @Value("${kis.mock:false}") boolean mock) {
        this.kisFeignClient = kisFeignClient;
        this.mock = mock;
        this.pageIntervalMillis = mock ? 500 : 100;
    }

    /**
     * 계좌별 주문체결내역(국내 + 해외, 체결된 것만, 오래된 순)을 요청한 계좌 순서대로 반환
     *
     * @param accountNos 쉼표로 구분한 계좌번호 (12345678-01 또는 1234567801)
     * @param endDate    null이면 오늘
     */
    public List<KisAccountOrderExecutions> getOrderExecutions(String appKey, String appSecret, String accountNos,
                                                              LocalDate startDate, LocalDate endDate) {
        LocalDate end = endDate == null ? LocalDate.now(KST) : endDate;
        if (startDate.isAfter(end)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "startDate가 endDate보다 늦습니다.");
        }
        List<Account> accounts = parseAccounts(accountNos);
        String bearer = bearer(appKey, appSecret);

        return accounts.stream()
                .map(account -> {
                    List<KisOrderExecution> list = new ArrayList<>();
                    list.addAll(getDomestic(bearer, appKey, appSecret, account, startDate, end));
                    list.addAll(getOverseas(bearer, appKey, appSecret, account, startDate, end));
                    list.sort(Comparator.comparing(KisOrderExecution::getOrderDate, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(KisOrderExecution::getOrderTime, Comparator.nullsLast(Comparator.naturalOrder())));
                    return KisAccountOrderExecutions.builder()
                            .accountNo(account.display())
                            .transactionList(list)
                            .build();
                })
                .toList();
    }

    /**
     * 국내 주문체결 - 3개월 경계에서 기간을 나눠 tr_id를 바꿔 조회 (오래된 구간 먼저)
     */
    private List<KisOrderExecution> getDomestic(String bearer, String appKey, String appSecret, Account account,
                                                LocalDate start, LocalDate end) {
        LocalDate boundary = LocalDate.now(KST).minusMonths(3);
        List<KisOrderExecution> result = new ArrayList<>();
        if (start.isBefore(boundary)) {
            LocalDate oldEnd = end.isBefore(boundary) ? end : boundary.minusDays(1);
            result.addAll(getDomestic(bearer, appKey, appSecret, account, TR_DOMESTIC_OLD, start, oldEnd));
        }
        if (!end.isBefore(boundary)) {
            LocalDate recentStart = start.isBefore(boundary) ? boundary : start;
            result.addAll(getDomestic(bearer, appKey, appSecret, account, TR_DOMESTIC_RECENT, recentStart, end));
        }
        return result;
    }

    private List<KisOrderExecution> getDomestic(String bearer, String appKey, String appSecret, Account account,
                                                String trId, LocalDate start, LocalDate end) {
        List<KisOrderExecution> result = new ArrayList<>();
        String trCont = "";
        String fk = "";
        String nk = "";
        while (true) {
            Map<String, String> params = new LinkedHashMap<>();
            params.put("CANO", account.cano());
            params.put("ACNT_PRDT_CD", account.productCode());
            params.put("INQR_STRT_DT", start.format(YYYYMMDD));
            params.put("INQR_END_DT", end.format(YYYYMMDD));
            params.put("SLL_BUY_DVSN_CD", "00"); // 전체
            params.put("INQR_DVSN", "01");       // 정순
            params.put("PDNO", "");
            params.put("CCLD_DVSN", "01");       // 체결
            params.put("ORD_GNO_BRNO", "");
            params.put("ODNO", "");
            params.put("INQR_DVSN_3", "00");     // 전체
            params.put("INQR_DVSN_1", "");
            params.put("CTX_AREA_FK100", fk);
            params.put("CTX_AREA_NK100", nk);
            params.put("EXCG_ID_DVSN_CD", "ALL"); // KRX + NXT

            ResponseEntity<KisDomesticCcldResponse> res = kisFeignClient.getDomesticOrderExecutions(
                    headers(bearer, appKey, appSecret, trId(trId), trCont), params);
            KisDomesticCcldResponse body = check(res.getBody());
            if (body.getOutput1() != null) {
                body.getOutput1().stream()
                        .filter(c -> KisOrderExecution.isExecuted(c.getTotCcldQty()))
                        .map(KisOrderExecution::fromDomestic)
                        .forEach(result::add);
            }
            if (!hasNext(res)) return result;
            trCont = "N";
            fk = Objects.toString(body.getCtxAreaFk100(), "");
            nk = Objects.toString(body.getCtxAreaNk100(), "");
            pause();
        }
    }

    /**
     * 해외 주문체결 - 날짜는 현지 기준
     */
    private List<KisOrderExecution> getOverseas(String bearer, String appKey, String appSecret, Account account,
                                                LocalDate start, LocalDate end) {
        List<KisOrderExecution> result = new ArrayList<>();
        String trCont = "";
        String fk = "";
        String nk = "";
        while (true) {
            Map<String, String> params = new LinkedHashMap<>();
            params.put("CANO", account.cano());
            params.put("ACNT_PRDT_CD", account.productCode());
            // 모의투자는 종목·거래소 전체("")와 매수매도·체결구분 전체("00")만 가능하고 정렬 지정 불가
            params.put("PDNO", mock ? "" : "%");
            params.put("ORD_STRT_DT", start.format(YYYYMMDD));
            params.put("ORD_END_DT", end.format(YYYYMMDD));
            params.put("SLL_BUY_DVSN", "00");
            params.put("CCLD_NCCS_DVSN", mock ? "00" : "01");
            params.put("OVRS_EXCG_CD", mock ? "" : "%");
            params.put("SORT_SQN", mock ? "" : "DS"); // DS: 정순
            params.put("ORD_DT", "");
            params.put("ORD_GNO_BRNO", "");
            params.put("ODNO", "");
            params.put("CTX_AREA_NK200", nk);
            params.put("CTX_AREA_FK200", fk);

            ResponseEntity<KisOverseasCcldResponse> res = kisFeignClient.getOverseasOrderExecutions(
                    headers(bearer, appKey, appSecret, trId(TR_OVERSEAS), trCont), params);
            KisOverseasCcldResponse body = check(res.getBody());
            if (body.getOutput() != null) {
                body.getOutput().stream()
                        .filter(c -> KisOrderExecution.isExecuted(c.getFtCcldQty()))
                        .map(KisOrderExecution::fromOverseas)
                        .forEach(result::add);
            }
            if (!hasNext(res)) return result;
            trCont = "N";
            fk = Objects.toString(body.getCtxAreaFk200(), "");
            nk = Objects.toString(body.getCtxAreaNk200(), "");
            pause();
        }
    }

    private Map<String, String> headers(String bearer, String appKey, String appSecret, String trId, String trCont) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("authorization", bearer);
        headers.put("appkey", appKey);
        headers.put("appsecret", appSecret);
        headers.put("tr_id", trId);
        headers.put("custtype", "P"); // 개인
        headers.put("tr_cont", trCont);
        return headers;
    }

    /** 응답 헤더 tr_cont가 M 또는 F면 다음 페이지 있음 */
    private static boolean hasNext(ResponseEntity<?> res) {
        String trCont = res.getHeaders().getFirst("tr_cont");
        return "M".equals(trCont) || "F".equals(trCont);
    }

    private static <T extends KisResponse> T check(T body) {
        if (body == null || !body.isSuccess()) {
            String message = body == null ? "응답 없음" : body.getMsgCd() + " " + body.getMsg1();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "한국투자증권 API 오류: " + message);
        }
        return body;
    }

    /** 모의투자는 tr_id 첫 글자(T/C)가 V */
    private String trId(String trId) {
        return mock ? "V" + trId.substring(1) : trId;
    }

    private void pause() {
        try {
            Thread.sleep(pageIntervalMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("조회 중 중단되었습니다.", e);
        }
    }

    private static List<Account> parseAccounts(String accountNos) {
        List<Account> accounts = new ArrayList<>();
        for (String raw : accountNos.split(",")) {
            String value = raw.trim();
            if (value.isEmpty()) continue;
            Matcher m = ACCOUNT_NO.matcher(value);
            if (!m.matches()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "계좌번호 형식이 잘못됐습니다(12345678-01): " + value);
            }
            accounts.add(new Account(m.group(1), m.group(2)));
        }
        if (accounts.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "계좌번호가 없습니다.");
        }
        return accounts;
    }

    /**
     * 키별로 캐시된 토큰을 쓰고, 없거나 만료됐을 때만 발급
     * (KIS는 발급할 때마다 알림톡을 보내고 발급 횟수 제한이 있어서 요청마다 발급하지 않음)
     */
    private synchronized String bearer(String appKey, String appSecret) {
        String key = appKey + ":" + sha256(appSecret); // 시크릿 원문은 키로 쓰지 않음
        CachedToken cached = tokens.get(key);
        if (cached == null || Instant.now().isAfter(cached.expiresAt())) {
            KisTokenResponse token = kisFeignClient.getToken(KisTokenRequest.clientCredentials(appKey, appSecret));
            cached = new CachedToken(token.getAccessToken(),
                    Instant.now().plusSeconds(token.getExpiresIn() - EXPIRY_MARGIN_SECONDS));
            tokens.put(key, cached);
        }
        return "Bearer " + cached.accessToken();
    }

    private static String sha256(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
