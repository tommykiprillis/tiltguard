package com.tiltguard.api.service;

import com.tiltguard.api.domain.BettingSession;
import com.tiltguard.api.domain.RiskBand;
import com.tiltguard.api.domain.ScoreFactor;
import com.tiltguard.api.dto.InterventionDto;
import com.tiltguard.api.dto.MlScoreResponse;
import com.tiltguard.api.dto.SessionFeaturesDto;
import com.tiltguard.api.dto.SessionRequest;
import com.tiltguard.api.dto.SessionResponse;
import com.tiltguard.api.dto.TopFactorDto;
import com.tiltguard.api.intervention.Intervention;
import com.tiltguard.api.intervention.InterventionAction;
import com.tiltguard.api.intervention.InterventionService;
import com.tiltguard.api.repository.BettingSessionRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Owns session lifecycle: ingest, list, score (via the ML service) and derive the
 * intervention list. Also maps between the persistence model and the API DTOs.
 */
@Service
@Transactional
public class SessionService {

    private final BettingSessionRepository repository;
    private final ScoringClient scoringClient;
    private final InterventionService interventionService;

    public SessionService(BettingSessionRepository repository,
                          ScoringClient scoringClient,
                          InterventionService interventionService) {
        this.repository = repository;
        this.scoringClient = scoringClient;
        this.interventionService = interventionService;
    }

    /** Ingest a new (unscored) session. */
    public SessionResponse createSession(SessionRequest request) {
        SessionFeaturesDto f = request.features();
        BettingSession session = new BettingSession();
        session.setPlayerId(request.playerId() == null || request.playerId().isBlank()
                ? "anonymous" : request.playerId().trim());
        session.setStakeEscalationRatio(f.stakeEscalationRatio());
        session.setLossChaseScore(f.lossChaseScore());
        session.setSessionDurationMin(f.sessionDurationMin());
        session.setBetsPerMin(f.betsPerMin());
        session.setDepositVelocity(f.depositVelocity());
        session.setTimeOfDayBucket(f.timeOfDayBucket());
        session.setMaxSingleLoss(f.maxSingleLoss());
        session.setNetPosition(f.netPosition());
        session.setCreatedAt(Instant.now());
        return toResponse(repository.save(session));
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> listSessions() {
        return repository.findAllByOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SessionResponse getSession(Long id) {
        return toResponse(findOrThrow(id));
    }

    /** Score a session by calling the ML service and persisting the result. */
    public SessionResponse scoreSession(Long id) {
        BettingSession session = findOrThrow(id);
        MlScoreResponse ml = scoringClient.score(toFeaturesDto(session));

        session.setRiskScore(ml.riskScore());
        session.setRiskBand(RiskBand.fromMlString(ml.riskBand()));
        List<ScoreFactor> factors = (ml.topFactors() == null ? List.<MlScoreResponse.MlTopFactor>of() : ml.topFactors())
                .stream()
                .map(t -> new ScoreFactor(t.feature(), t.contribution(), t.value()))
                .toList();
        // Mutate the managed collection in place (replacing it with an immutable list
        // trips Hibernate's UnsupportedOperationException).
        session.getTopFactors().clear();
        session.getTopFactors().addAll(factors);
        session.setScoredAt(Instant.now());
        return toResponse(repository.save(session));
    }

    @Transactional(readOnly = true)
    public List<InterventionDto> listInterventions() {
        return repository.findAllByOrderByCreatedAtDesc().stream()
                .filter(BettingSession::isScored)
                .map(s -> toInterventionDto(s, interventionService.evaluate(s)))
                .toList();
    }

    // --- mapping ------------------------------------------------------------
    private BettingSession findOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new SessionNotFoundException(id));
    }

    private SessionFeaturesDto toFeaturesDto(BettingSession s) {
        return new SessionFeaturesDto(
                s.getStakeEscalationRatio(),
                s.getLossChaseScore(),
                s.getSessionDurationMin(),
                s.getBetsPerMin(),
                s.getDepositVelocity(),
                s.getTimeOfDayBucket(),
                s.getMaxSingleLoss(),
                s.getNetPosition());
    }

    private SessionResponse toResponse(BettingSession s) {
        List<TopFactorDto> factors = s.getTopFactors().stream()
                .map(f -> new TopFactorDto(f.getFeature(), f.getContribution(), f.getValue()))
                .toList();
        InterventionDto intervention = s.isScored()
                ? toInterventionDto(s, interventionService.evaluate(s))
                : null;
        return new SessionResponse(
                s.getId(),
                s.getPlayerId(),
                toFeaturesDto(s),
                s.isScored(),
                s.getRiskScore(),
                s.getRiskBand() == null ? null : s.getRiskBand().wireName(),
                factors,
                intervention,
                s.getCreatedAt(),
                s.getScoredAt());
    }

    private InterventionDto toInterventionDto(BettingSession s, Intervention iv) {
        return new InterventionDto(
                s.getId(),
                s.getPlayerId(),
                iv.band().wireName(),
                iv.tier().name(),
                iv.headline(),
                iv.messages(),
                iv.actions().stream().map(InterventionAction::name).toList(),
                iv.signals(),
                s.getScoredAt());
    }
}
