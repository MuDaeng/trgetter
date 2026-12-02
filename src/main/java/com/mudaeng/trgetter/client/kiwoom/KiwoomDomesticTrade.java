package com.mudaeng.trgetter.client.kiwoom;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 국내 위탁종합거래내역 1건 (금액은 좌측 0-padding된 부호 포함 숫자 문자열)
 */
@NoArgsConstructor
@Getter
@Setter
public class KiwoomDomesticTrade {
    /** 거래일자 YYYYMMDD (매매는 결제일) */
    @JsonProperty("trde_dt")
    private String trdeDt;
    /** 체결일 YYYYMMDD */
    @JsonProperty("cntr_dt")
    private String cntrDt;
    @JsonProperty("trde_no")
    private String trdeNo;
    /** 적요명 (장내매수, 장내매도 등) */
    @JsonProperty("rmrk_nm")
    private String rmrkNm;
    /** 입출구분명 (매수, 매도) */
    @JsonProperty("io_tp_nm")
    private String ioTpNm;
    /** 접두어 1자리 + 종목코드 6자리 (A: 주식 / J: ELW / Q: ETN) */
    @JsonProperty("stk_cd")
    private String stkCd;
    @JsonProperty("stk_nm")
    private String stkNm;
    @JsonProperty("isin_cd")
    private String isinCd;
    @JsonProperty("stex_nm")
    private String stexNm;
    @JsonProperty("crnc_cd")
    private String crncCd;
    @JsonProperty("trde_qty_jwa_cnt")
    private String trdeQtyJwaCnt;
    /** 거래단가 (예: "56,900") */
    @JsonProperty("trde_unit")
    private String trdeUnit;
    @JsonProperty("trde_amt")
    private String trdeAmt;
    @JsonProperty("cmsn")
    private String cmsn;
    /** 거래세 및 농특세 */
    @JsonProperty("trde_agri_tax")
    private String trdeAgriTax;
    /** 소득세/주민세 */
    @JsonProperty("incm_resi_tax")
    private String incmResiTax;
    /** 정산금액 */
    @JsonProperty("exct_amt")
    private String exctAmt;
}
