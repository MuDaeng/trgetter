package com.mudaeng.trgetter.client.kis;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * KIS 조회 응답 공통 필드 (HTTP 200이어도 rt_cd가 "0"이 아니면 실패)
 */
@NoArgsConstructor
@Getter
@Setter
public abstract class KisResponse {
    @JsonProperty("rt_cd")
    private String rtCd;
    @JsonProperty("msg_cd")
    private String msgCd;
    @JsonProperty("msg1")
    private String msg1;

    public boolean isSuccess() {
        return "0".equals(rtCd);
    }
}
