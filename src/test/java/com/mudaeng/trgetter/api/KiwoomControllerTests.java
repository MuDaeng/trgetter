package com.mudaeng.trgetter.api;

import com.mudaeng.trgetter.client.kiwoom.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class KiwoomControllerTests {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    KiwoomFeignClient kiwoomFeignClient;

    @Test
    void 계좌_하나를_배열로_반환하고_토큰은_한번만_발급() throws Exception {
        givenToken();
        KiwoomAccountResponse account = new KiwoomAccountResponse();
        account.setReturnCode(0);
        account.setAcctNo("0123456789");
        when(kiwoomFeignClient.getAccount(any(), any())).thenReturn(ResponseEntity.ok(account));
        KiwoomDomesticTradeResponse domestic = new KiwoomDomesticTradeResponse();
        domestic.setReturnCode(0);
        when(kiwoomFeignClient.getDomesticTrades(any(), any())).thenReturn(ResponseEntity.ok(domestic));
        KiwoomUsTradeResponse us = new KiwoomUsTradeResponse();
        us.setReturnCode(0);
        us.setTrades(List.of());
        when(kiwoomFeignClient.getUsTrades(any(), any())).thenReturn(ResponseEntity.ok(us));

        for (int i = 0; i < 2; i++) {
            mockMvc.perform(get("/tr/kiwoom").header("appKey", "key").header("secretKey", "secret")
                            .param("startDate", "2026-01-01"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].accountNo").value("0123456789"))
                    .andExpect(jsonPath("$[0].transactionList.length()").value(0));
        }
        verify(kiwoomFeignClient, times(1)).getToken(any());
    }

    @Test
    void 키움이_실패코드를_주면_502() throws Exception {
        givenToken();
        KiwoomAccountResponse error = new KiwoomAccountResponse();
        error.setReturnCode(8005);
        error.setReturnMsg("토큰이 유효하지 않습니다");
        when(kiwoomFeignClient.getAccount(any(), any())).thenReturn(ResponseEntity.ok(error));

        mockMvc.perform(get("/tr/kiwoom").header("appKey", "key2").header("secretKey", "secret")
                        .param("startDate", "2026-01-01"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void 잘못된_요청은_400() throws Exception {
        mockMvc.perform(get("/tr/kiwoom").header("appKey", "key").header("secretKey", "secret")
                        .param("startDate", "2026-02-01").param("endDate", "2026-01-01"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/tr/kiwoom").header("appKey", "key").header("secretKey", "secret")
                        .param("startDate", "20260101"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/tr/kiwoom").header("appKey", "key").header("secretKey", "secret"))
                .andExpect(status().isBadRequest());

        verify(kiwoomFeignClient, never()).getToken(any());
    }

    private void givenToken() {
        KiwoomTokenResponse token = new KiwoomTokenResponse();
        token.setReturnCode(0);
        token.setToken("token");
        token.setExpiresDt("29991231235959");
        when(kiwoomFeignClient.getToken(any())).thenReturn(token);
    }
}
