package com.mudaeng.trgetter.client.kiwoom;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KiwoomTransactionTests {

    @Test
    void 통화가_비면_국내는_KRW_미국은_USD() {
        KiwoomDomesticTrade domestic = new KiwoomDomesticTrade();
        domestic.setCrncCd(" ");
        assertThat(KiwoomTransaction.fromDomestic(domestic).getCurrency()).isEqualTo("KRW");
        assertThat(KiwoomTransaction.fromDomestic(new KiwoomDomesticTrade()).getCurrency()).isEqualTo("KRW");

        KiwoomUsTrade us = new KiwoomUsTrade();
        us.setCrncCode("");
        assertThat(KiwoomTransaction.fromUs(us).getCurrency()).isEqualTo("USD");
        assertThat(KiwoomTransaction.fromUs(new KiwoomUsTrade()).getCurrency()).isEqualTo("USD");
    }

    @Test
    void 통화가_있으면_그대로() {
        KiwoomUsTrade us = new KiwoomUsTrade();
        us.setCrncCode("USD ");
        assertThat(KiwoomTransaction.fromUs(us).getCurrency()).isEqualTo("USD");
    }
}
