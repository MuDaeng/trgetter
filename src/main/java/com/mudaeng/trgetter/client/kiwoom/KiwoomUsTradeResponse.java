package com.mudaeng.trgetter.client.kiwoom;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * ust21100 미국주식 거래내역 응답
 */
@NoArgsConstructor
@Getter
@Setter
public class KiwoomUsTradeResponse extends KiwoomResponse {
    @JsonProperty("result_list")
    private List<KiwoomUsTrade> trades;
}
