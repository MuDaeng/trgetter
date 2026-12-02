package com.mudaeng.trgetter.client.kis;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 해외주식 주문체결 1건 (일자·시각은 현지 기준)
 */
@NoArgsConstructor
@Getter
@Setter
public class KisOverseasCcld {
    /** 주문일자 YYYYMMDD (현지) */
    @JsonProperty("ord_dt")
    private String ordDt;
    /** 주문시각 HHMMSS (현지) */
    @JsonProperty("ord_tmd")
    private String ordTmd;
    @JsonProperty("odno")
    private String odno;
    /** 01 매도, 02 매수 */
    @JsonProperty("sll_buy_dvsn_cd")
    private String sllBuyDvsnCd;
    /** 종목코드 (예: AAPL) */
    @JsonProperty("pdno")
    private String pdno;
    @JsonProperty("prdt_name")
    private String prdtName;
    @JsonProperty("ft_ord_qty")
    private String ftOrdQty;
    @JsonProperty("ft_ccld_qty")
    private String ftCcldQty;
    @JsonProperty("ft_ccld_unpr3")
    private String ftCcldUnpr3;
    @JsonProperty("ft_ccld_amt3")
    private String ftCcldAmt3;
    /** NASD, NYSE, AMEX, SEHK, TKSE 등 */
    @JsonProperty("ovrs_excg_cd")
    private String ovrsExcgCd;
    @JsonProperty("tr_crcy_cd")
    private String trCrcyCd;
}
