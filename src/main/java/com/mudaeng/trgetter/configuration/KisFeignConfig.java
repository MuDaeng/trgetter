package com.mudaeng.trgetter.configuration;

import feign.Client;
import feign.Request;
import org.springframework.context.annotation.Bean;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * KisFeignClient 전용 설정 (@Configuration을 붙이지 않아 다른 Feign 클라이언트에는 적용되지 않음)
 */
public class KisFeignConfig {

    /**
     * Feign은 값이 빈 쿼리 파라미터를 "PDNO"처럼 이름만 보내는데,
     * KIS는 빈 값도 "PDNO="처럼 파라미터가 있어야 하므로 "="를 붙여서 보냄
     */
    @Bean
    public Client kisClient() {
        Client delegate = new Client.Default(null, null);
        return (request, options) -> delegate.execute(withEmptyQueryValues(request), options);
    }

    static Request withEmptyQueryValues(Request request) {
        String url = request.url();
        int q = url.indexOf('?');
        if (q < 0) return request;
        String query = Arrays.stream(url.substring(q + 1).split("&"))
                .map(part -> part.isEmpty() || part.contains("=") ? part : part + "=")
                .collect(Collectors.joining("&"));
        return Request.create(request.httpMethod(), url.substring(0, q + 1) + query,
                request.headers(), request.body(), request.charset(), request.requestTemplate());
    }
}
