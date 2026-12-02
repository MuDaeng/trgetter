package com.mudaeng.trgetter.client.kiwoom;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 키움 응답 공통 필드 (HTTP 200이어도 return_code가 0이 아니면 실패)
 */
@NoArgsConstructor
@Getter
@Setter
public abstract class KiwoomResponse {
    @JsonProperty("return_code")
    private Integer returnCode;
    @JsonProperty("return_msg")
    private String returnMsg;

    public boolean isSuccess() {
        return returnCode != null && returnCode == 0;
    }
}
