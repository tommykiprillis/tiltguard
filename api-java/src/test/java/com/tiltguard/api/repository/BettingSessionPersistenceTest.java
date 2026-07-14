package com.tiltguard.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.tiltguard.api.domain.BettingSession;
import com.tiltguard.api.domain.RiskBand;
import com.tiltguard.api.domain.ScoreFactor;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

/**
 * Real H2 persistence round-trip. Guards two schema/mapping traps that a mock-based slice
 * test cannot see: the {@code VALUE} reserved-word column and assigning an immutable list
 * to the {@code @ElementCollection}.
 */
@DataJpaTest
class BettingSessionPersistenceTest {

    @Autowired
    private BettingSessionRepository repository;

    @Test
    void persistsSessionWithScoreAndTopFactors() {
        BettingSession s = new BettingSession();
        s.setPlayerId("p1");
        s.setStakeEscalationRatio(3.4);
        s.setLossChaseScore(0.86);
        s.setSessionDurationMin(190);
        s.setBetsPerMin(5.2);
        s.setDepositVelocity(4.1);
        s.setTimeOfDayBucket(3);
        s.setMaxSingleLoss(420);
        s.setNetPosition(-560);
        s.setCreatedAt(Instant.now());
        s.setRiskScore(0.92);
        s.setRiskBand(RiskBand.RED);
        // Same code path as scoring: mutate the managed collection in place.
        s.getTopFactors().clear();
        s.getTopFactors().addAll(List.of(
                new ScoreFactor("stake_escalation_ratio", 0.34, 3.4),
                new ScoreFactor("net_position", 0.22, -560)));

        BettingSession saved = repository.saveAndFlush(s);
        repository.findById(saved.getId()).ifPresent(found -> {
            assertThat(found.getRiskBand()).isEqualTo(RiskBand.RED);
            assertThat(found.getTopFactors()).hasSize(2);
            assertThat(found.getTopFactors().get(0).getFeature()).isEqualTo("stake_escalation_ratio");
            assertThat(found.getTopFactors().get(0).getValue()).isEqualTo(3.4);
        });

        assertThat(repository.findAllByOrderByCreatedAtDesc()).hasSize(1);
    }
}
