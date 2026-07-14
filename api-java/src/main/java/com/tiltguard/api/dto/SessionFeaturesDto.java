package com.tiltguard.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * The eight engineered features for a betting session. Used both on ingest (validated)
 * and echoed back in responses.
 */
public record SessionFeaturesDto(

        @NotNull @PositiveOrZero
        @Schema(description = "Late-session stake size / early-session stake size.", example = "3.4")
        Double stakeEscalationRatio,

        @NotNull @DecimalMin("0.0") @DecimalMax("1.0")
        @Schema(description = "0-1 tendency to raise stakes right after a loss.", example = "0.86")
        Double lossChaseScore,

        @NotNull @PositiveOrZero
        @Schema(description = "Session length in minutes.", example = "190")
        Double sessionDurationMin,

        @NotNull @PositiveOrZero
        @Schema(description = "Betting velocity (bets per minute).", example = "5.2")
        Double betsPerMin,

        @NotNull @PositiveOrZero
        @Schema(description = "Deposits per hour during the session.", example = "4.1")
        Double depositVelocity,

        @NotNull @Min(0) @Max(3)
        @Schema(description = "0 morning, 1 afternoon, 2 evening, 3 late-night/overnight.", example = "3")
        Integer timeOfDayBucket,

        @NotNull @PositiveOrZero
        @Schema(description = "Largest single losing bet (currency).", example = "420")
        Double maxSingleLoss,

        @NotNull
        @Schema(description = "Net win/loss at session end (negative = down).", example = "-560")
        Double netPosition
) {
}
