package com.mudaeng.trgetter.client.kis;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * POST /oauth2/tokenP 요청 본문 (JSON)
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class KisTokenRequest {
    @JsonProperty("grant_type")
    private String grantType;
    @JsonProperty("appkey")
    private String appKey;
    @JsonProperty("appsecret")
    private String appSecret;

    public static KisTokenRequest clientCredentials(String appKey, String appSecret) {
        return new KisTokenRequest("client_credentials", appKey, appSecret);
    }
}
