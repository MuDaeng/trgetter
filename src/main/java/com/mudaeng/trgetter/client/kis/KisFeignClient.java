package com.mudaeng.trgetter.client.kis;

import com.mudaeng.trgetter.configuration.KisFeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.cloud.openfeign.SpringQueryMap;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.Map;

/**
 * 한국투자증권 Open API
 * 토큰·appkey·appsecret·tr_id 헤더는 호출마다 직접 넘김 (토스처럼 전역 인터셉터·static 토큰을 쓰지 않음)
 * 다음 페이지 여부가 응답 헤더 tr_cont로 오므로 조회 API는 ResponseEntity로 받음
 */
@FeignClient(name = "kis", url = "${kis.base-url}", configuration = KisFeignConfig.class)
public interface KisFeignClient {

    /**
     * 접근토큰 발급 (유효 1일, 발급할 때마다 카카오 알림톡 발송)
     */
    @PostMapping(value = "/oauth2/tokenP", consumes = MediaType.APPLICATION_JSON_VALUE)
    KisTokenResponse getToken(@RequestBody KisTokenRequest request);

    /**
     * 주식일별주문체결조회 (tr_id: 3개월 이내 TTTC0081R, 3개월 이전 CTSC9215R)
     */
    @GetMapping("/uapi/domestic-stock/v1/trading/inquire-daily-ccld")
    ResponseEntity<KisDomesticCcldResponse> getDomesticOrderExecutions(@RequestHeader Map<String, String> headers,
                                                                       @SpringQueryMap Map<String, String> params);

    /**
     * 해외주식 주문체결내역 (tr_id: TTTS3035R)
     */
    @GetMapping("/uapi/overseas-stock/v1/trading/inquire-ccnl")
    ResponseEntity<KisOverseasCcldResponse> getOverseasOrderExecutions(@RequestHeader Map<String, String> headers,
                                                                       @SpringQueryMap Map<String, String> params);
}
