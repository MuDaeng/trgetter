package com.mudaeng.trgetter.api;

import com.mudaeng.trgetter.client.toss.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TrGetterControllerTests {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    TossFeignClient tossFeignClient;

    @Autowired
    JsonMapper jsonMapper;

    @Test
    void 토스_응답의_isCancellation을_읽음() {
        assertThat(jsonMapper.readValue("{\"settled\":true,\"isCancellation\":true}", Transaction.class).isCancellation()).isTrue();
    }

    @Test
    void 계좌별_거래내역을_계좌목록_순서대로_배열로_반환() throws Exception {
        when(tossFeignClient.getToken(any())).thenReturn(new TokenResponse("token", "Bearer", 3600));
        when(tossFeignClient.getAccounts()).thenReturn(new Accounts(List.of(
                new AccountInfo("111", 1, "BROKERAGE"),
                new AccountInfo("222", 2, "BROKERAGE"))));

        // 토스는 최신순으로 내려줌: 1번 계좌는 2페이지, 중간에 취소 거래 포함
        when(tossFeignClient.getTransactions(eq(1L), anyString(), isNull(), anyInt())).thenReturn(page("c1",
                transaction("SELL", "AAPL", "2026-03-01", false),
                transaction("BUY", "AAPL", "2026-02-01", true)));
        when(tossFeignClient.getTransactions(eq(1L), anyString(), eq("c1"), anyInt())).thenReturn(page(null,
                transaction("BUY", "AAPL", "2026-01-01", false)));
        when(tossFeignClient.getTransactions(eq(2L), anyString(), isNull(), anyInt())).thenReturn(page(null,
                transaction("BUY", "005930", "2026-01-15", false)));

        mockMvc.perform(get("/tr/toss").header("clientId", "id").header("clientSecret", "secret"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].length()").value(2))
                .andExpect(jsonPath("$[0].accountSeq").value(1))
                .andExpect(jsonPath("$[0].transactionList.length()").value(2))
                .andExpect(jsonPath("$[0].transactionList[0].settlementDate").value("2026-01-01"))
                .andExpect(jsonPath("$[0].transactionList[0].isCancellation").value(false))
                .andExpect(jsonPath("$[0].transactionList[0].cancellation").doesNotExist())
                .andExpect(jsonPath("$[0].transactionList[1].settlementDate").value("2026-03-01"))
                .andExpect(jsonPath("$[1].accountSeq").value(2))
                .andExpect(jsonPath("$[1].transactionList.length()").value(1))
                .andExpect(jsonPath("$[1].transactionList[0].symbol").value("005930"));
    }

    private static Transactions page(String nextCursor, Transaction... transactions) {
        return new Transactions(new TransactionPage(List.of(transactions), nextCursor, nextCursor != null));
    }

    private static Transaction transaction(String type, String symbol, String settlementDate, boolean cancellation) {
        Transaction t = new Transaction();
        t.setTransactionType(type);
        t.setSymbol(symbol);
        t.setQuantity(BigDecimal.ONE);
        t.setSettlementDate(LocalDate.parse(settlementDate));
        t.setCancellation(cancellation);
        return t;
    }
}
