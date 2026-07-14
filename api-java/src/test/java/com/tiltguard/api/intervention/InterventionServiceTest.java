package com.tiltguard.api.intervention;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tiltguard.api.domain.BettingSession;
import com.tiltguard.api.domain.RiskBand;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class InterventionServiceTest {

    private final InterventionService service = new InterventionService();

    /** Words that must never appear in player-facing messaging (tone guardrail). */
    private static final List<String> JUDGMENTAL_WORDS =
            List.of("addict", "problem gambler", "irresponsible", "stupid", "fault", "greedy");

    private BettingSession session(RiskBand band, double escalation, double chase,
                                   double durationMin, double betsPerMin, double depositVelocity,
                                   int bucket, double maxLoss, double net) {
        BettingSession s = new BettingSession();
        s.setPlayerId("p1");
        s.setStakeEscalationRatio(escalation);
        s.setLossChaseScore(chase);
        s.setSessionDurationMin(durationMin);
        s.setBetsPerMin(betsPerMin);
        s.setDepositVelocity(depositVelocity);
        s.setTimeOfDayBucket(bucket);
        s.setMaxSingleLoss(maxLoss);
        s.setNetPosition(net);
        s.setRiskBand(band);
        s.setRiskScore(0.5);
        return s;
    }

    @Test
    void green_isMonitorOnly() {
        Intervention iv = service.evaluate(
                session(RiskBand.GREEN, 1.0, 0.1, 15, 0.8, 0.2, 1, 10, 5));

        assertThat(iv.band()).isEqualTo(RiskBand.GREEN);
        assertThat(iv.tier()).isEqualTo(InterventionTier.MONITOR);
        assertThat(iv.actions()).containsExactly(InterventionAction.MONITOR);
        assertThat(iv.actions())
                .doesNotContain(InterventionAction.DEPOSIT_LIMIT_PROMPT,
                        InterventionAction.COOL_OFF_SUGGESTION);
        assertThat(iv.messages()).isNotEmpty();
        assertThat(iv.headline()).isNotBlank();
    }

    @Test
    void amber_isSoftNudgePlusRealityCheck() {
        Intervention iv = service.evaluate(
                session(RiskBand.AMBER, 1.5, 0.5, 60, 2.0, 1.0, 2, 40, -50));

        assertThat(iv.tier()).isEqualTo(InterventionTier.SOFT_NUDGE);
        assertThat(iv.actions()).containsExactlyInAnyOrder(
                InterventionAction.REALITY_CHECK,
                InterventionAction.SESSION_TIME_REMINDER,
                InterventionAction.NET_POSITION_REMINDER);
        // Soft tier must NOT escalate to protective/hard actions.
        assertThat(iv.actions()).doesNotContain(
                InterventionAction.DEPOSIT_LIMIT_PROMPT,
                InterventionAction.COOL_OFF_SUGGESTION,
                InterventionAction.SUPPORT_RESOURCES);
        assertThat(iv.messages()).isNotEmpty();
    }

    @Test
    void red_isDepositLimitPlusCoolOffPlusSupport() {
        Intervention iv = service.evaluate(
                session(RiskBand.RED, 3.5, 0.9, 210, 6.0, 4.5, 3, 480, -600));

        assertThat(iv.tier()).isEqualTo(InterventionTier.HARD_INTERVENTION);
        assertThat(iv.actions()).contains(
                InterventionAction.DEPOSIT_LIMIT_PROMPT,
                InterventionAction.COOL_OFF_SUGGESTION,
                InterventionAction.SUPPORT_RESOURCES);
        // Support resources should actually be present in the messaging.
        assertThat(String.join(" ", iv.messages())).contains("National Gambling Helpline");
    }

    @Test
    void signals_personaliseTheMessaging() {
        Intervention iv = service.evaluate(
                session(RiskBand.RED, 3.5, 0.9, 210, 6.0, 4.5, 3, 480, -600));

        assertThat(iv.signals())
                .anyMatch(s -> s.contains("late-night"))
                .anyMatch(s -> s.contains("chasing losses"))
                .anyMatch(s -> s.contains("long session"))
                .anyMatch(s -> s.contains("down by"));
        // A red session deep in the red should reference the net loss in its messages.
        assertThat(String.join(" ", iv.messages())).contains("down by 600");
    }

    @Test
    void amber_lateNight_addsRestReminder() {
        Intervention iv = service.evaluate(
                session(RiskBand.AMBER, 1.5, 0.5, 60, 2.0, 1.0, 3, 40, -50));
        assertThat(iv.signals()).contains("late-night play");
        assertThat(String.join(" ", iv.messages()).toLowerCase(Locale.ROOT)).contains("late");
    }

    @Test
    void messaging_isNonJudgmentalAcrossAllBands() {
        List<Intervention> all = List.of(
                service.evaluate(session(RiskBand.GREEN, 1.0, 0.1, 15, 0.8, 0.2, 1, 10, 5)),
                service.evaluate(session(RiskBand.AMBER, 1.5, 0.5, 60, 2.0, 1.0, 2, 40, -50)),
                service.evaluate(session(RiskBand.RED, 3.5, 0.9, 210, 6.0, 4.5, 3, 480, -600)));

        for (Intervention iv : all) {
            String text = String.join(" ", iv.messages()).toLowerCase(Locale.ROOT);
            for (String banned : JUDGMENTAL_WORDS) {
                assertThat(text).doesNotContain(banned);
            }
        }
    }

    @Test
    void unscoredSession_isRejected() {
        BettingSession unscored = new BettingSession();
        assertThatThrownBy(() -> service.evaluate(unscored))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
