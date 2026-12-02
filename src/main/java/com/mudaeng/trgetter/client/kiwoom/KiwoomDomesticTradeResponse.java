package com.mudaeng.trgetter.client.kiwoom;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * kt00015 위탁종합거래내역요청 응답
 */
@NoArgsConstructor
@Getter
@Setter
public class KiwoomDomesticTradeResponse extends KiwoomResponse {
    @JsonProperty("trst_ovrl_trde_prps_array")
    private List<KiwoomDomesticTrade> trades;
}
