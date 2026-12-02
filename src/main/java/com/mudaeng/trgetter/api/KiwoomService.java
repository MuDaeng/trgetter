package com.mudaeng.trgetter.api;

import com.mudaeng.trgetter.client.kiwoom.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Function;

@Service
public class KiwoomService {

    /** 만료 직전 요청 실패를 막기 위해 만료 60초 전에 재발급 */
    private static final long EXPIRY_MARGIN_SECONDS = 60;
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter YYYYMMDD = DateTimeFormatter.BASIC_ISO_DATE;
    private static final DateTimeFormatter EXPIRES_DT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    /** 페이지 사이 대기 시간 (키움 초당 호출 수 제한 대비) */
    private static final long PAGE_INTERVAL_MILLIS = 200;

    private static final String TR_ACCOUNT = "ka00001";
    private static final String TR_DOMESTIC = "kt00015";
    private static final String TR_US = "ust21100";

    private record CachedToken(String token, Instant expiresAt) {}

    private final KiwoomFeignClient kiwoomFeignClient;
    /** appKey + secretKey 해시별 토큰 (키마다 따로 캐시해서 다른 키로 호출하면 새로 인증함) */
    private final Map<String, CachedToken> tokens = new ConcurrentHashMap<>();

    public KiwoomService(KiwoomFeignClient kiwoomFeignClient) {
        this.kiwoomFeignClient = kiwoomFeignClient;
    }

    /**
     * 앱 키에 연결된 계좌의 매매 거래내역(국내 + 미국, 오래된 순)을 반환
     * 키움은 앱 키 하나가 계좌 하나에 묶여 있어서 배열 원소는 항상 1개
     *
     * @param endDate null이면 오늘
     */
    public List<KiwoomAccountTransactions> getTransactions(String appKey, String secretKey,
                                                           LocalDate startDate, LocalDate endDate) {
        LocalDate end = endDate == null ? LocalDate.now(KST) : endDate;
        if (startDate.isAfter(end)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "startDate가 endDate보다 늦습니다.");
        }
        String bearer = bearer(appKey, secretKey);

        KiwoomAccountResponse account = check(kiwoomFeignClient.getAccount(headers(bearer, TR_ACCOUNT, null), Map.of()).getBody());

        // kt00015: 매매(tp=3), 국내주식(gds_tp=1), 과거거래순
        Map<String, String> domesticBody = new LinkedHashMap<>();
        domesticBody.put("strt_dt", startDate.format(YYYYMMDD));
        domesticBody.put("end_dt", end.format(YYYYMMDD));
        domesticBody.put("tp", "3");
        domesticBody.put("stk_cd", "");
        domesticBody.put("crnc_cd", "");
        domesticBody.put("gds_tp", "1");
        domesticBody.put("frgn_stex_code", "");
        domesticBody.put("dmst_stex_tp", "%");
        domesticBody.put("qry_sort_tp", "2");

        // ust21100: 매매(tp=3), 전체 거래소
        Map<String, String> usBody = new LinkedHashMap<>();
        usBody.put("strt_dt", startDate.format(YYYYMMDD));
        usBody.put("end_dt", end.format(YYYYMMDD));
        usBody.put("tp", "3");
        usBody.put("stex_tp", "");
        usBody.put("stk_cd", "");
        usBody.put("krw_repl_skip_yn", "");

        List<KiwoomTransaction> list = new ArrayList<>();
        list.addAll(fetchAll(bearer, TR_DOMESTIC, domesticBody, kiwoomFeignClient::getDomesticTrades,
                KiwoomDomesticTradeResponse::getTrades, KiwoomTransaction::fromDomestic));
        list.addAll(fetchAll(bearer, TR_US, usBody, kiwoomFeignClient::getUsTrades,
                KiwoomUsTradeResponse::getTrades, KiwoomTransaction::fromUs));
        list.sort(Comparator.comparing(KiwoomTransaction::getTradeDate, Comparator.nullsLast(Comparator.naturalOrder())));

        return List.of(KiwoomAccountTransactions.builder()
                .accountNo(account.getAcctNo())
                .transactionList(list)
                .build());
    }

    /**
     * 연속조회: 응답 헤더 cont-yn이 Y면 cont-yn=Y와 next-key를 요청 헤더에 넣어 다음 페이지 조회
     */
    private <R extends KiwoomResponse, T> List<KiwoomTransaction> fetchAll(
            String bearer, String apiId, Map<String, String> body,
            BiFunction<Map<String, String>, Map<String, String>, ResponseEntity<R>> call,
            Function<R, List<T>> rows, Function<T, KiwoomTransaction> mapper) {
        List<KiwoomTransaction> result = new ArrayList<>();
        String nextKey = null;
        while (true) {
            ResponseEntity<R> res = call.apply(headers(bearer, apiId, nextKey), body);
            R page = check(res.getBody());
            List<T> items = rows.apply(page);
            if (items != null) items.stream().map(mapper).forEach(result::add);

            String contYn = res.getHeaders().getFirst("cont-yn");
            nextKey = res.getHeaders().getFirst("next-key");
            if (!"Y".equals(contYn) || nextKey == null || nextKey.isBlank()) return result;
            pause();
        }
    }

    private static Map<String, String> headers(String bearer, String apiId, String nextKey) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("authorization", bearer);
        headers.put("api-id", apiId);
        if (nextKey != null) {
            headers.put("cont-yn", "Y");
            headers.put("next-key", nextKey);
        }
        return headers;
    }

    private static <T extends KiwoomResponse> T check(T body) {
        if (body == null || !body.isSuccess()) {
            String message = body == null ? "응답 없음" : body.getReturnCode() + " " + body.getReturnMsg();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "키움증권 API 오류: " + message);
        }
        return body;
    }

    private static void pause() {
        try {
            Thread.sleep(PAGE_INTERVAL_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("조회 중 중단되었습니다.", e);
        }
    }

    /**
     * 키별로 캐시된 토큰을 쓰고, 없거나 만료됐을 때만 발급
     */
    private synchronized String bearer(String appKey, String secretKey) {
        String key = appKey + ":" + sha256(secretKey); // 시크릿 원문은 키로 쓰지 않음
        CachedToken cached = tokens.get(key);
        if (cached == null || Instant.now().isAfter(cached.expiresAt())) {
            KiwoomTokenResponse token = check(kiwoomFeignClient.getToken(KiwoomTokenRequest.clientCredentials(appKey, secretKey)));
            cached = new CachedToken(token.getToken(), expiresAt(token.getExpiresDt()));
            tokens.put(key, cached);
        }
        return "Bearer " + cached.token();
    }

    /** expires_dt(yyyyMMddHHmmss, KST) - 60초, 형식이 다르면 캐시하지 않도록 지금 시각 */
    private static Instant expiresAt(String expiresDt) {
        try {
            return LocalDateTime.parse(expiresDt, EXPIRES_DT).atZone(KST).toInstant().minusSeconds(EXPIRY_MARGIN_SECONDS);
        } catch (DateTimeParseException | NullPointerException e) {
            return Instant.now();
        }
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
