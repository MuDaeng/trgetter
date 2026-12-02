package com.mudaeng.trgetter.client.kis;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 국내주식 주문체결 1건 (KIS는 숫자도 문자열로 내려줌)
 */
@NoArgsConstructor
@Getter
@Setter
public class KisDomesticCcld {
    /** 주문일자 YYYYMMDD */
    @JsonProperty("ord_dt")
    private String ordDt;
    /** 주문시각 HHMMSS */
    @JsonProperty("ord_tmd")
    private String ordTmd;
    @JsonProperty("odno")
    private String odno;
    /** 01 매도, 02 매수 */
    @JsonProperty("sll_buy_dvsn_cd")
    private String sllBuyDvsnCd;
    /** 종목코드 */
    @JsonProperty("pdno")
    private String pdno;
    @JsonProperty("prdt_name")
    private String prdtName;
    @JsonProperty("ord_qty")
    private String ordQty;
    @JsonProperty("tot_ccld_qty")
    private String totCcldQty;
    /** 체결 평균가 */
    @JsonProperty("avg_prvs")
    private String avgPrvs;
    @JsonProperty("tot_ccld_amt")
    private String totCcldAmt;
    /** KRX, NXT 등 (KIS 응답 필드명이 excg_id_dvsn_Cd로 대소문자가 섞여 있음) */
    @JsonProperty("excg_id_dvsn_Cd")
    @JsonAlias("excg_id_dvsn_cd")
    private String excgIdDvsnCd;
}
