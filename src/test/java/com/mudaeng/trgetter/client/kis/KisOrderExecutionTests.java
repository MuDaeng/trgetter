package com.mudaeng.trgetter.client.kis;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KisOrderExecutionTests {

    @Test
    void 해외_통화가_비면_미국_거래소는_USD() {
        assertThat(currency("", "NASD")).isEqualTo("USD");
        assertThat(currency(null, "NYSE")).isEqualTo("USD");
        assertThat(currency(" ", "AMEX")).isEqualTo("USD");
        assertThat(currency("", "SEHK")).isNull();
        assertThat(currency("HKD", "SEHK")).isEqualTo("HKD");
    }

    @Test
    void 국내는_항상_KRW() {
        assertThat(KisOrderExecution.fromDomestic(new KisDomesticCcld()).getCurrency()).isEqualTo("KRW");
    }

    private static String currency(String trCrcyCd, String exchange) {
        KisOverseasCcld c = new KisOverseasCcld();
        c.setTrCrcyCd(trCrcyCd);
        c.setOvrsExcgCd(exchange);
        return KisOrderExecution.fromOverseas(c).getCurrency();
    }
}
