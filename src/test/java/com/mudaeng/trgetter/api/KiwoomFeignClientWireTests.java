package com.mudaeng.trgetter.api;

import com.mudaeng.trgetter.client.kiwoom.KiwoomAccountTransactions;
import com.mudaeng.trgetter.client.kiwoom.KiwoomTransaction;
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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 실제 Feign 클라이언트로 로컬 HTTP 서버를 호출해 키움으로 나가는 요청 형식과 응답 해석을 확인
 * 응답 본문은 키움 공식 문서의 응답 예시를 바탕으로 함
 */
@SpringBootTest
class KiwoomFeignClientWireTests {

    /** 요청 기록: "api-id cont-yn next-key 본문" */
    private static final List<String> requests = Collections.synchronizedList(new ArrayList<>());
    private static final HttpServer server = start();

    @DynamicPropertySource
    static void kiwoomUrl(DynamicPropertyRegistry registry) {
        registry.add("kiwoom.base-url", () -> "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterAll
    static void stop() {
        server.stop(0);
    }

    @Autowired
    KiwoomService kiwoomService;

    @Test
    void 키움_요청_형식과_연속조회_응답_해석() {
        List<KiwoomAccountTransactions> result = kiwoomService.getTransactions("my-key", "my-secret",
                LocalDate.of(2024, 11, 1), LocalDate.of(2024, 11, 30));

        // 토큰 요청 본문
        assertThat(requests.getFirst()).contains("\"grant_type\":\"client_credentials\"", "\"appkey\":\"my-key\"", "\"secretkey\":\"my-secret\"");
        // kt00015: 매매·국내주식·과거거래순, 두 번째 요청은 연속조회 헤더 포함
        assertThat(requests).anyMatch(r -> r.startsWith("kt00015 null null ") && r.contains("\"strt_dt\":\"20241101\"")
                && r.contains("\"end_dt\":\"20241130\"") && r.contains("\"tp\":\"3\"") && r.contains("\"gds_tp\":\"1\"")
                && r.contains("\"qry_sort_tp\":\"2\""));
        assertThat(requests).anyMatch(r -> r.startsWith("kt00015 Y NEXT1 "));
        assertThat(requests).anyMatch(r -> r.startsWith("ust21100 null null ") && r.contains("\"tp\":\"3\""));
        assertThat(requests).anyMatch(r -> r.startsWith("ka00001 null null {}"));

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getAccountNo()).isEqualTo("0123456789");
        List<KiwoomTransaction> list = result.getFirst().getTransactionList();
        assertThat(list).extracting(KiwoomTransaction::getTradeDate)
                .containsExactly("2024-11-11", "2024-11-21", "2024-11-22");

        KiwoomTransaction us = list.get(0);
        assertThat(us.getMarket()).isEqualTo("US");
        assertThat(us.getSide()).isEqualTo("BUY");
        assertThat(us.getSymbol()).isEqualTo("BAC");
        assertThat(us.getCurrency()).isEqualTo("USD");
        assertThat(us.getPrice()).isEqualTo("54.13");
        assertThat(us.getAmount()).isEqualTo("1082.6");
        assertThat(us.getCommission()).isEqualTo("2.7");
        assertThat(us.getNetAmount()).isEqualTo("1085.3");

        KiwoomTransaction sell = list.get(1);
        assertThat(sell.getMarket()).isEqualTo("DOMESTIC");
        assertThat(sell.getSide()).isEqualTo("SELL");
        assertThat(sell.getSymbol()).isEqualTo("005930");
        assertThat(sell.getExecutionDate()).isEqualTo("2024-11-19");
        assertThat(sell.getPrice()).isEqualTo("56900");
        assertThat(sell.getAmount()).isEqualTo("56900");
        assertThat(sell.getCommission()).isEqualTo("0");
        assertThat(sell.getTax()).isEqualTo("102");
        assertThat(sell.getNetAmount()).isEqualTo("56798");

        KiwoomTransaction buy = list.get(2);
        assertThat(buy.getSide()).isEqualTo("BUY");
        assertThat(buy.getNetAmount()).isEqualTo("-56910"); // "--" 음수 표기
    }

    private static HttpServer start() {
        try {
            HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            s.createContext("/oauth2/token", ex -> respond(ex, null,
                    "{\"expires_dt\":\"29991231235959\",\"token_type\":\"bearer\",\"token\":\"test-token\","
                            + "\"return_code\":0,\"return_msg\":\"정상적으로 처리되었습니다\"}"));
            s.createContext("/api/dostk/acnt", ex -> {
                String apiId = ex.getRequestHeaders().getFirst("api-id");
                if ("ka00001".equals(apiId)) {
                    respond(ex, null, "{\"acctNo\":\"0123456789\",\"return_code\":0,\"return_msg\":\"정상적으로 처리되었습니다\"}");
                } else if (ex.getRequestHeaders().getFirst("next-key") == null) {
                    respond(ex, "NEXT1", domesticPage(domesticRow("20241121", "20241119", "000000001", "장내매도", "매도",
                            "000000000056900", "000000000000102", "000000000056798")));
                } else {
                    respond(ex, null, domesticPage(domesticRow("20241122", "20241120", "000000002", "장내매수", "매수",
                            "000000000056900", "000000000000000", "--000000000056910")));
                }
            });
            s.createContext("/api/us/acnt", ex -> respond(ex, null,
                    "{\"acnt_print\":\"0000-0000-10 [***]\",\"sell_sum\":\"0.00\",\"buy_sum\":\"1085.30\",\"result_list\":[{"
                            + "\"deal_dt\":\"20241111\",\"deal_kind_nm\":\"매매\",\"rmrk_nm\":\"매수\",\"deal_amt\":\"000000000000000\","
                            + "\"tax_tot_amt\":\"000000000000000\",\"exct_amt\":\"000000000000000\",\"deal_no\":\"000000001\","
                            + "\"stk_nm\":\"뱅크오브아메리카\",\"deal_qty\":\"20\",\"fc_deal_tax\":\"0.00\",\"stk_cd\":\"BAC\","
                            + "\"uv_exrt\":\"54.1300\",\"fc_cmsn\":\"2.70\",\"fc_exct_amt\":\"1085.30\",\"isin_code\":\"US0605051046\","
                            + "\"stex_nm\":\"미국\",\"fc_deal_amt\":\"1082.60\",\"proc_time\":\"08:25:42\",\"crnc_code\":\"USD\"}],"
                            + "\"return_code\":0,\"return_msg\":\"조회가 완료되었습니다\"}"));
            s.start();
            return s;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String domesticPage(String row) {
        return "{\"acnt_no\":\"6081-2***-11 [김키움]\",\"trst_ovrl_trde_prps_array\":[" + row + "],"
                + "\"return_code\":0,\"return_msg\":\"조회가 완료되었습니다\"}";
    }

    private static String domesticRow(String trdeDt, String cntrDt, String trdeNo, String rmrk, String io,
                                      String amt, String tax, String exct) {
        return "{\"trde_dt\":\"" + trdeDt + "\",\"trde_no\":\"" + trdeNo + "\",\"rmrk_nm\":\"" + rmrk + "\","
                + "\"crd_deal_tp_nm\":\"보통매매\",\"exct_amt\":\"" + exct + "\",\"crnc_cd\":\"KRW\",\"trde_kind_nm\":\"매매\","
                + "\"stk_nm\":\"삼성전자\",\"trde_amt\":\"" + amt + "\",\"trde_agri_tax\":\"" + tax + "\",\"io_tp\":\"1\","
                + "\"io_tp_nm\":\"" + io + "\",\"stk_cd\":\"A005930\",\"trde_qty_jwa_cnt\":\"1\",\"cmsn\":\"000000000000000\","
                + "\"proc_tm\":\"08:12:35\",\"isin_cd\":\"KR7005930003\",\"stex_cd\":\"\",\"stex_nm\":\"\",\"trde_unit\":\"56,900\","
                + "\"incm_resi_tax\":\"000000000000000\",\"cntr_dt\":\"" + cntrDt + "\",\"tax_sum_cmsn\":\"" + tax + "\"}";
    }

    /** 요청을 기록하고, nextKey가 있으면 cont-yn=Y 응답 헤더로 다음 페이지를 알림 */
    private static void respond(HttpExchange ex, String nextKey, String json) throws IOException {
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        requests.add(ex.getRequestHeaders().getFirst("api-id") + " " + ex.getRequestHeaders().getFirst("cont-yn")
                + " " + ex.getRequestHeaders().getFirst("next-key") + " " + body);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json;charset=UTF-8");
        if (nextKey != null) {
            ex.getResponseHeaders().add("cont-yn", "Y");
            ex.getResponseHeaders().add("next-key", nextKey);
        }
        ex.sendResponseHeaders(200, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }
}
