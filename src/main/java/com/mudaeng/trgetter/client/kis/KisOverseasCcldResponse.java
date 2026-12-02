package com.mudaeng.trgetter.client.kis;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * GET /uapi/overseas-stock/v1/trading/inquire-ccnl 응답
 */
@NoArgsConstructor
@Getter
@Setter
public class KisOverseasCcldResponse extends KisResponse {
    @JsonProperty("ctx_area_fk200")
    private String ctxAreaFk200;
    @JsonProperty("ctx_area_nk200")
    private String ctxAreaNk200;
    @JsonProperty("output")
    private List<KisOverseasCcld> output;
}
