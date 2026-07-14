package com.tiltguard.api.dto;

import java.time.Instant;
import java.util.List;

/**
 * A derived intervention for a scored session: the tier, the supportive messaging shown to
 * the player, the concrete actions to offer, and the behavioural signals that triggered it.
 */
public record InterventionDto(
        Long sessionId,
        String playerId,
        String riskBand,
        String tier,
        String headline,
        List<String> messages,
        List<String> actions,
        List<String> signals,
        Instant scoredAt
) {
}
