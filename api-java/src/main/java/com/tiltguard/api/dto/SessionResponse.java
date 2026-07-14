package com.tiltguard.api.dto;

import java.time.Instant;
import java.util.List;

/**
 * A session with its scoring result and derived intervention.
 *
 * <p>{@code riskScore}, {@code riskBand}, {@code topFactors} and {@code intervention} are
 * null/empty until the session has been scored.
 */
public record SessionResponse(
        Long id,
        String playerId,
        SessionFeaturesDto features,
        boolean scored,
        Double riskScore,
        String riskBand,
        List<TopFactorDto> topFactors,
        InterventionDto intervention,
        Instant createdAt,
        Instant scoredAt
) {
}
