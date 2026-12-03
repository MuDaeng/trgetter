package com.mudaeng.trgetter.client.kis;

import lombok.*;

import java.math.BigDecimal;

/**
 * 주문체결 1건 (한국투자증권 전용 형식)
 * 수량·금액은 토스 응답처럼 십진수 문자열("123.45")로 반환
 */
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class KisOrderExecution {
    /** DOMESTIC, OVERSEAS */
    private String market;
    /** YYYY-MM-DD (해외는 현지 날짜) */
    private String orderDate;
    /** HHMMSS (해외는 현지 시각) */
    private String orderTime;
    private String orderNo;
    /** BUY, SELL */
    private String side;
    private String symbol;
    private String name;
    /** 국내: KRX/NXT 등, 해외: NASD/NYSE 등 */
    private String exchange;
    private String currency;
    private String orderQuantity;
    private String executedQuantity;
    /** 체결 평균가 */
    private String executedPrice;
    private String executedAmount;

    public static KisOrderExecution fromDomestic(KisDomesticCcld c) {
        return KisOrderExecution.builder()
                .market("DOMESTIC")
                .orderDate(date(c.getOrdDt()))
                .orderTime(c.getOrdTmd())
                .orderNo(c.getOdno())
                .side(side(c.getSllBuyDvsnCd()))
                .symbol(c.getPdno())
                .name(c.getPrdtName())
                .exchange(blankToNull(c.getExcgIdDvsnCd()))
                .currency("KRW")
                .orderQuantity(decimal(c.getOrdQty()))
                .executedQuantity(decimal(c.getTotCcldQty()))
                .executedPrice(decimal(c.getAvgPrvs()))
                .executedAmount(decimal(c.getTotCcldAmt()))
                .build();
    }

    public static KisOrderExecution fromOverseas(KisOverseasCcld c) {
        return KisOrderExecution.builder()
                .market("OVERSEAS")
                .orderDate(date(c.getOrdDt()))
                .orderTime(c.getOrdTmd())
                .orderNo(c.getOdno())
                .side(side(c.getSllBuyDvsnCd()))
                .symbol(c.getPdno())
                .name(c.getPrdtName())
                .exchange(blankToNull(c.getOvrsExcgCd()))
                .currency(overseasCurrency(c))
                .orderQuantity(decimal(c.getFtOrdQty()))
                .executedQuantity(decimal(c.getFtCcldQty()))
                .executedPrice(decimal(c.getFtCcldUnpr3()))
                .executedAmount(decimal(c.getFtCcldAmt3()))
                .build();
    }

    /** 미국 거래소 코드 (주문체결 응답 기준 NASD/NYSE/AMEX, 일부 API는 NAS/NYS/AMS) */
    private static final java.util.Set<String> US_EXCHANGES = java.util.Set.of("NASD", "NYSE", "AMEX", "NAS", "NYS", "AMS");

    /** 통화가 비어 있으면 미국 거래소는 USD, 그 외는 null */
    private static String overseasCurrency(KisOverseasCcld c) {
        String currency = blankToNull(c.getTrCrcyCd());
        if (currency != null) return currency;
        String exchange = blankToNull(c.getOvrsExcgCd());
        return exchange != null && US_EXCHANGES.contains(exchange) ? "USD" : null;
    }

    /** 체결수량이 0보다 큰지 (KIS 숫자 문자열 기준) */
    public static boolean isExecuted(String quantity) {
        String q = decimal(quantity);
        return q != null && new BigDecimal(q).signum() > 0;
    }

    private static String side(String code) {
        if ("01".equals(code)) return "SELL";
        if ("02".equals(code)) return "BUY";
        return code;
    }

    /** YYYYMMDD -> YYYY-MM-DD */
    private static String date(String yyyymmdd) {
        if (yyyymmdd == null || yyyymmdd.length() != 8) return yyyymmdd;
        return yyyymmdd.substring(0, 4) + "-" + yyyymmdd.substring(4, 6) + "-" + yyyymmdd.substring(6);
    }

    /** "55000.0000" -> "55000", 빈 값은 null (지수 표기가 나오지 않도록 toPlainString) */
    private static String decimal(String value) {
        if (value == null || value.isBlank()) return null;
        return new BigDecimal(value.trim()).stripTrailingZeros().toPlainString();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
