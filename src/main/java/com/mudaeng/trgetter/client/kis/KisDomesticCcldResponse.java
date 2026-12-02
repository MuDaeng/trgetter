package com.mudaeng.trgetter.client.kis;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * GET /uapi/domestic-stock/v1/trading/inquire-daily-ccld 응답
 */
@NoArgsConstructor
@Getter
@Setter
public class KisDomesticCcldResponse extends KisResponse {
    @JsonProperty("ctx_area_fk100")
    private String ctxAreaFk100;
    @JsonProperty("ctx_area_nk100")
    private String ctxAreaNk100;
    @JsonProperty("output1")
    private List<KisDomesticCcld> output1;
}
