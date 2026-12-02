package com.mudaeng.trgetter.api;

import com.mudaeng.trgetter.client.kiwoom.KiwoomAccountTransactions;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/tr")
@RequiredArgsConstructor
public class KiwoomController {
    private final KiwoomService kiwoomService;

    /**
     * 키움증권 매매 거래내역 (국내 + 미국)
     *
     * @param startDate 조회 시작일 (YYYY-MM-DD)
     * @param endDate   조회 종료일 (YYYY-MM-DD, 없으면 오늘)
     */
    @GetMapping("/kiwoom")
    public ResponseEntity<List<KiwoomAccountTransactions>> transactions(
            @RequestHeader String appKey, @RequestHeader String secretKey,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(kiwoomService.getTransactions(appKey, secretKey, startDate, endDate));
    }
}
