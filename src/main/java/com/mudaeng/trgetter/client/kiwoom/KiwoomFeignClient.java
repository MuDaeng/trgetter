package com.mudaeng.trgetter.client.kiwoom;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.Map;

/**
 * 키움증권 REST API
 * 모든 조회는 POST + JSON 본문이고 TR 코드는 api-id 헤더로 구분
 * 토큰·api-id·cont-yn·next-key 헤더는 호출마다 직접 넘기고, 다음 페이지 여부가 응답 헤더로 오므로 ResponseEntity로 받음
 */
@FeignClient(name = "kiwoom", url = "${kiwoom.base-url}")
public interface KiwoomFeignClient {

    String JSON = "application/json;charset=UTF-8";

    /**
     * 접근토큰 발급 (au10001)
     */
    @PostMapping(value = "/oauth2/token", consumes = JSON)
    KiwoomTokenResponse getToken(@RequestBody KiwoomTokenRequest request);

    /**
     * 계좌번호조회 (ka00001) - 앱 키에 연결된 계좌번호
     */
    @PostMapping(value = "/api/dostk/acnt", consumes = JSON)
    ResponseEntity<KiwoomAccountResponse> getAccount(@RequestHeader Map<String, String> headers,
                                                     @RequestBody Map<String, String> body);

    /**
     * 위탁종합거래내역요청 (kt00015) - 국내
     */
    @PostMapping(value = "/api/dostk/acnt", consumes = JSON)
    ResponseEntity<KiwoomDomesticTradeResponse> getDomesticTrades(@RequestHeader Map<String, String> headers,
                                                                  @RequestBody Map<String, String> body);

    /**
     * 미국주식 거래내역 (ust21100)
     */
    @PostMapping(value = "/api/us/acnt", consumes = JSON)
    ResponseEntity<KiwoomUsTradeResponse> getUsTrades(@RequestHeader Map<String, String> headers,
                                                      @RequestBody Map<String, String> body);
}
