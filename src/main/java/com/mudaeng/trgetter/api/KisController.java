package com.mudaeng.trgetter.api;

import com.mudaeng.trgetter.client.kis.KisAccountOrderExecutions;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/tr")
@RequiredArgsConstructor
public class KisController {
    private final KisService kisService;

    /**
     * 한국투자증권 주문체결내역 (국내 + 해외)
     *
     * @param accountNo 쉼표로 구분한 계좌번호 (12345678-01)
     * @param startDate 조회 시작일 (YYYY-MM-DD)
     * @param endDate   조회 종료일 (YYYY-MM-DD, 없으면 오늘)
     */
    @GetMapping("/kis")
    public ResponseEntity<List<KisAccountOrderExecutions>> orderExecutions(
            @RequestHeader String appKey, @RequestHeader String appSecret, @RequestHeader String accountNo,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(kisService.getOrderExecutions(appKey, appSecret, accountNo, startDate, endDate));
    }
}
