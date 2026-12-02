package com.mudaeng.trgetter.client.kiwoom;

import lombok.*;

import java.util.List;

/**
 * 계좌 1개의 매매 거래내역 (국내 + 미국, 오래된 순)
 */
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class KiwoomAccountTransactions {
    /** ka00001로 조회한 계좌번호 10자리 */
    private String accountNo;
    private List<KiwoomTransaction> transactionList;
}
