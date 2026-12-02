package com.mudaeng.trgetter.client.mudaeng;

import lombok.*;

import java.util.List;

/**
 * 계좌 1개의 거래내역 (transactionList는 Mudaeng /balance/toss 요청 형식)
 */
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class MudaengRegistToss {
    /** 토스 계좌 목록 조회로 받은 accountSeq */
    private int accountSeq;
    private List<MudaengTossTransaction> transactionList;
}
