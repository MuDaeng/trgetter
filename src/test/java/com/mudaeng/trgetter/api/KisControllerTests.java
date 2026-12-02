package com.mudaeng.trgetter.api;

import com.mudaeng.trgetter.client.kis.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class KisControllerTests {

    private static final DateTimeFormatter YYYYMMDD = DateTimeFormatter.BASIC_ISO_DATE;

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    KisFeignClient kisFeignClient;

    /** 국내 조회 호출 기록: tr_id, 시작일, 종료일, 계좌 */
    private final List<String> domesticCalls = Collections.synchronizedList(new ArrayList<>());

    @Test
    void 계좌별_국내_해외_체결을_오래된_순으로_반환() throws Exception {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        LocalDate boundary = today.minusMonths(3);
        LocalDate start = boundary.minusDays(10);
        String startStr = start.format(YYYYMMDD);
        String boundaryStr = boundary.format(YYYYMMDD);
        String todayStr = today.format(YYYYMMDD);

        when(kisFeignClient.getToken(any())).thenReturn(new KisTokenResponse("token", "Bearer", 86400));
        when(kisFeignClient.getDomesticOrderExecutions(any(), any())).thenAnswer(inv -> {
            Map<String, String> h = inv.getArgument(0);
            Map<String, String> p = inv.getArgument(1);
            domesticCalls.add(h.get("tr_id") + " " + p.get("INQR_STRT_DT") + "~" + p.get("INQR_END_DT") + " " + p.get("CANO") + " " + h.get("tr_cont"));
            assertThat(h.get("authorization")).isEqualTo("Bearer token");
            if (!p.get("CANO").equals("11111111")) return page("D", domestic(List.of()));
            if (h.get("tr_id").equals("CTSC9215R")) {
                return page("D", domestic(List.of(
                        domesticRow(startStr, "100000", "02", "005930", "10", "55000.0000", "550000"),
                        domesticRow(startStr, "110000", "02", "005930", "0", "0", "0")))); // 미체결은 제외
            }
            if (h.get("tr_cont").isEmpty()) {
                KisDomesticCcldResponse body = domestic(List.of(domesticRow(todayStr, "100000", "01", "000660", "1", "200000", "200000")));
                body.setCtxAreaFk100("FK1");
                body.setCtxAreaNk100("NK1");
                return page("M", body);
            }
            assertThat(p.get("CTX_AREA_FK100")).isEqualTo("FK1");
            assertThat(p.get("CTX_AREA_NK100")).isEqualTo("NK1");
            return page("D", domestic(List.of(domesticRow(todayStr, "090000", "02", "000660", "2", "199000", "398000"))));
        });
        when(kisFeignClient.getOverseasOrderExecutions(any(), any())).thenAnswer(inv -> {
            Map<String, String> h = inv.getArgument(0);
            Map<String, String> p = inv.getArgument(1);
            assertThat(h.get("tr_id")).isEqualTo("TTTS3035R");
            assertThat(p.get("ORD_STRT_DT")).isEqualTo(startStr);
            assertThat(p.get("ORD_END_DT")).isEqualTo(todayStr);
            KisOverseasCcldResponse body = new KisOverseasCcldResponse();
            body.setRtCd("0");
            body.setOutput(p.get("CANO").equals("11111111") ? List.of(overseasRow(boundaryStr)) : List.of());
            return page("D", body);
        });

        mockMvc.perform(get("/tr/kis")
                        .header("appKey", "key").header("appSecret", "secret")
                        .header("accountNo", "11111111-01, 2222222202")
                        .param("startDate", start.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].accountNo").value("11111111-01"))
                .andExpect(jsonPath("$[0].transactionList.length()").value(4))
                .andExpect(jsonPath("$[0].transactionList[0].market").value("DOMESTIC"))
                .andExpect(jsonPath("$[0].transactionList[0].orderDate").value(start.toString()))
                .andExpect(jsonPath("$[0].transactionList[0].side").value("BUY"))
                .andExpect(jsonPath("$[0].transactionList[0].executedPrice").value("55000"))
                .andExpect(jsonPath("$[0].transactionList[0].currency").value("KRW"))
                .andExpect(jsonPath("$[0].transactionList[1].market").value("OVERSEAS"))
                .andExpect(jsonPath("$[0].transactionList[1].symbol").value("AAPL"))
                .andExpect(jsonPath("$[0].transactionList[1].currency").value("USD"))
                .andExpect(jsonPath("$[0].transactionList[1].exchange").value("NASD"))
                .andExpect(jsonPath("$[0].transactionList[1].executedQuantity").value("0.5"))
                .andExpect(jsonPath("$[0].transactionList[2].orderTime").value("090000"))
                .andExpect(jsonPath("$[0].transactionList[3].orderTime").value("100000"))
                .andExpect(jsonPath("$[0].transactionList[3].side").value("SELL"))
                .andExpect(jsonPath("$[1].accountNo").value("22222222-02"))
                .andExpect(jsonPath("$[1].transactionList.length()").value(0));

        // 3개월 경계에서 나눠서, 이전 구간은 CTSC9215R, 이내 구간은 TTTC0081R(2페이지)로 조회
        assertThat(domesticCalls).contains(
                "CTSC9215R " + startStr + "~" + boundary.minusDays(1).format(YYYYMMDD) + " 11111111 ",
                "TTTC0081R " + boundaryStr + "~" + todayStr + " 11111111 ",
                "TTTC0081R " + boundaryStr + "~" + todayStr + " 11111111 N");
        // 토큰은 한 번만 발급
        verify(kisFeignClient, times(1)).getToken(any());
    }

    @Test
    void 최근_3개월_안쪽_기간이면_이전_tr_id를_호출하지_않음() throws Exception {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        when(kisFeignClient.getToken(any())).thenReturn(new KisTokenResponse("token", "Bearer", 86400));
        when(kisFeignClient.getDomesticOrderExecutions(any(), any())).thenAnswer(inv -> {
            Map<String, String> h = inv.getArgument(0);
            domesticCalls.add(h.get("tr_id"));
            return page("D", domestic(List.of()));
        });
        when(kisFeignClient.getOverseasOrderExecutions(any(), any())).thenAnswer(inv -> {
            KisOverseasCcldResponse body = new KisOverseasCcldResponse();
            body.setRtCd("0");
            return page("D", body);
        });

        mockMvc.perform(get("/tr/kis")
                        .header("appKey", "key").header("appSecret", "secret").header("accountNo", "11111111-01")
                        .param("startDate", today.minusDays(7).toString()))
                .andExpect(status().isOk());

        assertThat(domesticCalls).containsExactly("TTTC0081R");
    }

    @Test
    void KIS가_실패코드를_주면_502() throws Exception {
        when(kisFeignClient.getToken(any())).thenReturn(new KisTokenResponse("token", "Bearer", 86400));
        KisDomesticCcldResponse error = new KisDomesticCcldResponse();
        error.setRtCd("1");
        error.setMsg1("조회할 자료가 없습니다");
        when(kisFeignClient.getDomesticOrderExecutions(any(), any())).thenReturn(page("D", error));

        mockMvc.perform(get("/tr/kis")
                        .header("appKey", "key").header("appSecret", "secret").header("accountNo", "11111111-01")
                        .param("startDate", LocalDate.now().toString()))
                .andExpect(status().isBadGateway());
    }

    @Test
    void 잘못된_요청은_400() throws Exception {
        // 계좌번호 형식 오류
        mockMvc.perform(get("/tr/kis")
                        .header("appKey", "key").header("appSecret", "secret").header("accountNo", "1234")
                        .param("startDate", "2026-01-01"))
                .andExpect(status().isBadRequest());
        // 시작일이 종료일보다 늦음
        mockMvc.perform(get("/tr/kis")
                        .header("appKey", "key").header("appSecret", "secret").header("accountNo", "11111111-01")
                        .param("startDate", "2026-02-01").param("endDate", "2026-01-01"))
                .andExpect(status().isBadRequest());
        // 날짜 형식 오류
        mockMvc.perform(get("/tr/kis")
                        .header("appKey", "key").header("appSecret", "secret").header("accountNo", "11111111-01")
                        .param("startDate", "20260101"))
                .andExpect(status().isBadRequest());
        // 시작일 없음
        mockMvc.perform(get("/tr/kis")
                        .header("appKey", "key").header("appSecret", "secret").header("accountNo", "11111111-01"))
                .andExpect(status().isBadRequest());

        verify(kisFeignClient, never()).getToken(any());
    }

    private static <T> ResponseEntity<T> page(String trCont, T body) {
        HttpHeaders headers = new HttpHeaders();
        headers.add("tr_cont", trCont);
        return ResponseEntity.ok().headers(headers).body(body);
    }

    private static KisDomesticCcldResponse domestic(List<KisDomesticCcld> rows) {
        KisDomesticCcldResponse body = new KisDomesticCcldResponse();
        body.setRtCd("0");
        body.setOutput1(rows);
        return body;
    }

    private static KisDomesticCcld domesticRow(String date, String time, String side, String symbol,
                                               String qty, String price, String amount) {
        KisDomesticCcld c = new KisDomesticCcld();
        c.setOrdDt(date);
        c.setOrdTmd(time);
        c.setOdno("0000000001");
        c.setSllBuyDvsnCd(side);
        c.setPdno(symbol);
        c.setPrdtName("종목");
        c.setOrdQty(qty);
        c.setTotCcldQty(qty);
        c.setAvgPrvs(price);
        c.setTotCcldAmt(amount);
        c.setExcgIdDvsnCd("KRX");
        return c;
    }

    private static KisOverseasCcld overseasRow(String date) {
        KisOverseasCcld c = new KisOverseasCcld();
        c.setOrdDt(date);
        c.setOrdTmd("223000");
        c.setOdno("0000000002");
        c.setSllBuyDvsnCd("02");
        c.setPdno("AAPL");
        c.setPrdtName("애플");
        c.setFtOrdQty("0.50000000");
        c.setFtCcldQty("0.50000000");
        c.setFtCcldUnpr3("190.50000000");
        c.setFtCcldAmt3("95.25000");
        c.setOvrsExcgCd("NASD");
        c.setTrCrcyCd("USD");
        return c;
    }
}
