package com.mudaeng.trgetter.client.kis;

import lombok.*;

import java.util.List;

/**
 * 계좌 1개의 주문체결내역 (국내 + 해외, 오래된 순)
 */
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class KisAccountOrderExecutions {
    /** 계좌번호 (8자리-2자리) */
    private String accountNo;
    private List<KisOrderExecution> transactionList;
}
