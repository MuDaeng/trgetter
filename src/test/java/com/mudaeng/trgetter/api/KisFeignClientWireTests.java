package com.mudaeng.trgetter.api;

import com.mudaeng.trgetter.client.kis.KisAccountOrderExecutions;
import com.mudaeng.trgetter.client.kis.KisOrderExecution;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 실제 Feign 클라이언트로 로컬 HTTP 서버를 호출해 KIS로 나가는 요청 형식과 응답 해석을 확인
 */
@SpringBootTest
class KisFeignClientWireTests {

    private static final HttpServer server = start();
    /** 경로별 마지막 요청: query, 헤더, 본문 */
    private static final Map<String, String> queries = new ConcurrentHashMap<>();
    private static final Map<String, Map<String, List<String>>> headers = new ConcurrentHashMap<>();
    private static final Map<String, String> bodies = new ConcurrentHashMap<>();

    @DynamicPropertySource
    static void kisUrl(DynamicPropertyRegistry registry) {
        registry.add("kis.base-url", () -> "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterAll
    static void stop() {
        server.stop(0);
    }

    @Autowired
    KisService kisService;

    @Test
    void KIS_요청_형식과_응답_해석() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        List<KisAccountOrderExecutions> result = kisService.getOrderExecutions("my-key", "my-secret", "12345678-01", today, today);

        // 토큰 요청: JSON 본문
        assertThat(bodies.get("/oauth2/tokenP"))
                .contains("\"grant_type\":\"client_credentials\"", "\"appkey\":\"my-key\"", "\"appsecret\":\"my-secret\"");

        // 국내 조회: 공통 헤더와 빈 값 파라미터까지 전달되는지
        String domestic = "/uapi/domestic-stock/v1/trading/inquire-daily-ccld";
        Map<String, List<String>> h = headers.get(domestic);
        assertThat(h.get("Authorization")).containsExactly("Bearer test-token");
        assertThat(h.get("Appkey")).containsExactly("my-key");
        assertThat(h.get("Appsecret")).containsExactly("my-secret");
        assertThat(h.get("Tr_id")).containsExactly("TTTC0081R");
        assertThat(h.get("Custtype")).containsExactly("P");
        assertThat(queries.get(domestic)).contains("CANO=12345678", "ACNT_PRDT_CD=01", "CCLD_DVSN=01",
                "INQR_STRT_DT=" + today.toString().replace("-", ""), "PDNO=", "CTX_AREA_FK100=", "EXCG_ID_DVSN_CD=ALL");

        // 해외 조회: "%"(전종목)는 %25로 인코딩
        String overseas = "/uapi/overseas-stock/v1/trading/inquire-ccnl";
        assertThat(headers.get(overseas).get("Tr_id")).containsExactly("TTTS3035R");
        assertThat(queries.get(overseas)).contains("PDNO=%25", "OVRS_EXCG_CD=%25", "SORT_SQN=DS", "CCLD_NCCS_DVSN=01");

        // 응답 해석: 문자열 숫자, excg_id_dvsn_Cd, 응답 헤더 tr_cont=D면 종료
        List<KisOrderExecution> list = result.getFirst().getTransactionList();
        assertThat(list).hasSize(2);
        KisOrderExecution d = list.stream().filter(e -> e.getMarket().equals("DOMESTIC")).findFirst().orElseThrow();
        assertThat(d.getExchange()).isEqualTo("KRX");
        assertThat(d.getExecutedPrice()).isEqualTo("55000");
        assertThat(d.getExecutedQuantity()).isEqualTo("10");
        KisOrderExecution o = list.stream().filter(e -> e.getMarket().equals("OVERSEAS")).findFirst().orElseThrow();
        assertThat(o.getExecutedPrice()).isEqualTo("190.5");
        assertThat(o.getCurrency()).isEqualTo("USD");
    }

    private static HttpServer start() {
        try {
            HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            s.createContext("/oauth2/tokenP", ex -> respond(ex,
                    "{\"access_token\":\"test-token\",\"token_type\":\"Bearer\",\"expires_in\":86400,"
                            + "\"access_token_token_expired\":\"2026-12-04 00:00:00\"}"));
            s.createContext("/uapi/domestic-stock/v1/trading/inquire-daily-ccld", ex -> respond(ex,
                    "{\"ctx_area_fk100\":\"\",\"ctx_area_nk100\":\"\",\"output1\":[{\"ord_dt\":\"20261203\","
                            + "\"ord_tmd\":\"091500\",\"odno\":\"0000012345\",\"sll_buy_dvsn_cd\":\"02\",\"pdno\":\"005930\","
                            + "\"prdt_name\":\"삼성전자\",\"ord_qty\":\"10\",\"tot_ccld_qty\":\"10\",\"avg_prvs\":\"55000.0000\","
                            + "\"tot_ccld_amt\":\"550000\",\"cncl_yn\":\"\",\"excg_id_dvsn_Cd\":\"KRX\"}],"
                            + "\"output2\":{\"tot_ord_qty\":\"10\"},\"rt_cd\":\"0\",\"msg_cd\":\"KIOK0000\",\"msg1\":\"조회가 완료되었습니다\"}"));
            s.createContext("/uapi/overseas-stock/v1/trading/inquire-ccnl", ex -> respond(ex,
                    "{\"ctx_area_fk200\":\"\",\"ctx_area_nk200\":\"\",\"output\":[{\"ord_dt\":\"20261202\","
                            + "\"ord_tmd\":\"223000\",\"odno\":\"0000054321\",\"sll_buy_dvsn_cd\":\"02\",\"pdno\":\"AAPL\","
                            + "\"prdt_name\":\"애플\",\"ft_ord_qty\":\"1\",\"ft_ccld_qty\":\"1\",\"ft_ccld_unpr3\":\"190.50000000\","
                            + "\"ft_ccld_amt3\":\"190.50000\",\"ovrs_excg_cd\":\"NASD\",\"tr_crcy_cd\":\"USD\"}],"
                            + "\"rt_cd\":\"0\",\"msg_cd\":\"KIOK0000\",\"msg1\":\"조회가 완료되었습니다\"}"));
            s.start();
            return s;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void respond(HttpExchange ex, String json) throws IOException {
        String path = ex.getRequestURI().getPath();
        queries.put(path, String.valueOf(ex.getRequestURI().getRawQuery()));
        headers.put(path, Map.copyOf(ex.getRequestHeaders()));
        bodies.put(path, new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
        ex.getResponseHeaders().add("tr_cont", "D");
        ex.sendResponseHeaders(200, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }
}
