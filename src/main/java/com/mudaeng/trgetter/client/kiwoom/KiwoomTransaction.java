package com.mudaeng.trgetter.client.kiwoom;

import lombok.*;

import java.math.BigDecimal;

/**
 * 매매 거래내역 1건 (키움증권 전용 형식)
 * 수량·금액은 십진수 문자열("123.45"), 국내는 원화, 미국은 외화(USD) 기준
 */
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class KiwoomTransaction {
    /** DOMESTIC, US */
    private String market;
    /** 거래일자 YYYY-MM-DD (키움 원장 기준, 국내 매매는 결제일) */
    private String tradeDate;
    /** 체결일 YYYY-MM-DD (국내만, 미국은 null) */
    private String executionDate;
    private String tradeNo;
    /** BUY, SELL (그 외는 키움 적요명 그대로) */
    private String side;
    /** 국내는 접두어(A/J/Q)를 뗀 6자리 코드 */
    private String symbol;
    private String isinCode;
    private String name;
    private String exchange;
    private String currency;
    private String quantity;
    private String price;
    private String amount;
    private String commission;
    private String tax;
    /** 정산금액 */
    private String netAmount;

    public static KiwoomTransaction fromDomestic(KiwoomDomesticTrade t) {
        return KiwoomTransaction.builder()
                .market("DOMESTIC")
                .tradeDate(date(t.getTrdeDt()))
                .executionDate(date(t.getCntrDt()))
                .tradeNo(blankToNull(t.getTrdeNo()))
                .side(side(t.getIoTpNm(), t.getRmrkNm()))
                .symbol(domesticSymbol(t.getStkCd()))
                .isinCode(blankToNull(t.getIsinCd()))
                .name(blankToNull(t.getStkNm()))
                .exchange(blankToNull(t.getStexNm()))
                .currency(t.getCrncCd() == null || t.getCrncCd().isBlank() ? "KRW" : t.getCrncCd().trim())
                .quantity(text(decimal(t.getTrdeQtyJwaCnt())))
                .price(text(decimal(t.getTrdeUnit())))
                .amount(text(decimal(t.getTrdeAmt())))
                .commission(text(decimal(t.getCmsn())))
                .tax(text(sum(decimal(t.getTrdeAgriTax()), decimal(t.getIncmResiTax()))))
                .netAmount(text(decimal(t.getExctAmt())))
                .build();
    }

    public static KiwoomTransaction fromUs(KiwoomUsTrade t) {
        return KiwoomTransaction.builder()
                .market("US")
                .tradeDate(date(t.getDealDt()))
                .tradeNo(blankToNull(t.getDealNo()))
                .side(side(t.getRmrkNm(), null))
                .symbol(blankToNull(t.getStkCd()))
                .isinCode(blankToNull(t.getIsinCode()))
                .name(blankToNull(t.getStkNm()))
                .exchange(blankToNull(t.getStexNm()))
                // ust21100은 미국주식 전용이라 통화가 비면 USD
                .currency(t.getCrncCode() == null || t.getCrncCode().isBlank() ? "USD" : t.getCrncCode().trim())
                .quantity(text(decimal(t.getDealQty())))
                .price(text(decimal(t.getUvExrt())))
                .amount(text(decimal(t.getFcDealAmt())))
                .commission(text(decimal(t.getFcCmsn())))
                .tax(text(decimal(t.getFcDealTax())))
                .netAmount(text(decimal(t.getFcExctAmt())))
                .build();
    }

    /** "매수"/"매도"가 들어 있으면 BUY/SELL, 아니면 원문 */
    private static String side(String primary, String fallback) {
        for (String s : new String[]{primary, fallback}) {
            if (s == null) continue;
            if (s.contains("매수")) return "BUY";
            if (s.contains("매도")) return "SELL";
        }
        return blankToNull(primary != null && !primary.isBlank() ? primary : fallback);
    }

    /** A005930 -> 005930 */
    private static String domesticSymbol(String stkCd) {
        String s = blankToNull(stkCd);
        if (s != null && s.length() == 7 && Character.isLetter(s.charAt(0))) return s.substring(1);
        return s;
    }

    /** YYYYMMDD -> YYYY-MM-DD */
    private static String date(String yyyymmdd) {
        String s = blankToNull(yyyymmdd);
        if (s == null || s.length() != 8) return s;
        return s.substring(0, 4) + "-" + s.substring(4, 6) + "-" + s.substring(6);
    }

    /**
     * 키움 숫자 문자열 -> BigDecimal
     * "000000000056900", "56,900", "+0000123", "-0000123", "--369770"(음수를 대시 두 개로 주는 경우) 처리, 빈 값은 null
     */
    static BigDecimal decimal(String value) {
        String s = blankToNull(value);
        if (s == null) return null;
        s = s.replace(",", "");
        boolean negative = s.startsWith("-");
        s = s.replaceFirst("^[+-]+", "");
        if (s.isEmpty()) return null;
        BigDecimal d = new BigDecimal(s);
        return negative ? d.negate() : d;
    }

    private static BigDecimal sum(BigDecimal a, BigDecimal b) {
        if (a == null) return b;
        if (b == null) return a;
        return a.add(b);
    }

    /** 지수 표기(1E+1)가 나오지 않도록 toPlainString */
    private static String text(BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros().toPlainString();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
