package com.mudaeng.trgetter.client.kiwoom;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * ka00001 계좌번호조회 응답 (이 TR만 필드명이 camelCase)
 */
@NoArgsConstructor
@Getter
@Setter
public class KiwoomAccountResponse extends KiwoomResponse {
    /** 계좌번호 10자리 */
    @JsonProperty("acctNo")
    private String acctNo;
}
