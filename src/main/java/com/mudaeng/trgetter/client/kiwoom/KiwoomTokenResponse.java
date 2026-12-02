package com.mudaeng.trgetter.client.kiwoom;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@Getter
@Setter
public class KiwoomTokenResponse extends KiwoomResponse {
    @JsonProperty("token")
    private String token;
    @JsonProperty("token_type")
    private String tokenType;
    /** 만료일시 yyyyMMddHHmmss (KST) */
    @JsonProperty("expires_dt")
    private String expiresDt;
}
