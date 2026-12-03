package com.mudaeng.trgetter.client.mudaeng;

import com.mudaeng.trgetter.client.toss.Transaction;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MudaengTossTransactionTests {

    @Test
    void 통화가_비면_KR은_KRW_US는_USD() {
        assertThat(currency(null, "KR")).isEqualTo("KRW");
        assertThat(currency(" ", "US")).isEqualTo("USD");
        assertThat(currency(null, null)).isNull();
    }

    @Test
    void 통화가_있으면_그대로() {
        assertThat(currency("USD", "KR")).isEqualTo("USD");
    }

    private static String currency(String currency, String marketCountry) {
        Transaction t = new Transaction();
        t.setCurrency(currency);
        t.setMarketCountry(marketCountry);
        return MudaengTossTransaction.from(t).getCurrency();
    }
}
