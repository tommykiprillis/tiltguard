package com.tiltguard.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * Ingest payload for {@code POST /api/sessions}.
 *
 * <p>{@code playerId} is optional (defaults to "anonymous"); {@code features} is required
 * and validated.
 */
public record SessionRequest(
        String playerId,

        @NotNull(message = "features are required")
        @Valid
        SessionFeaturesDto features
) {
}
