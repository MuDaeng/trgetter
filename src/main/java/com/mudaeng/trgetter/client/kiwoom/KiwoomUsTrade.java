package com.mudaeng.trgetter.client.kiwoom;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 미국주식 거래내역 1건 (외화 금액은 fc_ 접두어 필드)
 */
@NoArgsConstructor
@Getter
@Setter
public class KiwoomUsTrade {
    /** 거래일자 YYYYMMDD */
    @JsonProperty("deal_dt")
    private String dealDt;
    @JsonProperty("deal_no")
    private String dealNo;
    /** 적요명 (매수, 매도) */
    @JsonProperty("rmrk_nm")
    private String rmrkNm;
    @JsonProperty("stk_cd")
    private String stkCd;
    @JsonProperty("stk_nm")
    private String stkNm;
    @JsonProperty("isin_code")
    private String isinCode;
    @JsonProperty("stex_nm")
    private String stexNm;
    @JsonProperty("crnc_code")
    private String crncCode;
    @JsonProperty("deal_qty")
    private String dealQty;
    /** 거래단가/환율 */
    @JsonProperty("uv_exrt")
    private String uvExrt;
    @JsonProperty("fc_deal_amt")
    private String fcDealAmt;
    @JsonProperty("fc_cmsn")
    private String fcCmsn;
    @JsonProperty("fc_deal_tax")
    private String fcDealTax;
    @JsonProperty("fc_exct_amt")
    private String fcExctAmt;
}
