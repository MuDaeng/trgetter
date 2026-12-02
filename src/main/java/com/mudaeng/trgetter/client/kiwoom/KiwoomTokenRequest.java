package com.mudaeng.trgetter.client.kiwoom;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * POST /oauth2/token 요청 본문 (JSON)
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class KiwoomTokenRequest {
    @JsonProperty("grant_type")
    private String grantType;
    @JsonProperty("appkey")
    private String appKey;
    @JsonProperty("secretkey")
    private String secretKey;

    public static KiwoomTokenRequest clientCredentials(String appKey, String secretKey) {
        return new KiwoomTokenRequest("client_credentials", appKey, secretKey);
    }
}
