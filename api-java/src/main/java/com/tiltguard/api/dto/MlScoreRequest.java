package com.tiltguard.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request body for the ML service {@code POST /score}. Field names are snake_case to match
 * the Python service's feature contract.
 */
public record MlScoreRequest(
        @JsonProperty("stake_escalation_ratio") double stakeEscalationRatio,
        @JsonProperty("loss_chase_score") double lossChaseScore,
        @JsonProperty("session_duration_min") double sessionDurationMin,
        @JsonProperty("bets_per_min") double betsPerMin,
        @JsonProperty("deposit_velocity") double depositVelocity,
        @JsonProperty("time_of_day_bucket") int timeOfDayBucket,
        @JsonProperty("max_single_loss") double maxSingleLoss,
        @JsonProperty("net_position") double netPosition
) {

    public static MlScoreRequest from(SessionFeaturesDto f) {
        return new MlScoreRequest(
                f.stakeEscalationRatio(),
                f.lossChaseScore(),
                f.sessionDurationMin(),
                f.betsPerMin(),
                f.depositVelocity(),
                f.timeOfDayBucket(),
                f.maxSingleLoss(),
                f.netPosition());
    }
}
