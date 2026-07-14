package com.tiltguard.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** Response body from the ML service {@code POST /score}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MlScoreResponse(
        @JsonProperty("risk_score") double riskScore,
        @JsonProperty("risk_band") String riskBand,
        @JsonProperty("top_factors") List<MlTopFactor> topFactors
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MlTopFactor(
            @JsonProperty("feature") String feature,
            @JsonProperty("contribution") double contribution,
            @JsonProperty("value") double value
    ) {
    }
}
