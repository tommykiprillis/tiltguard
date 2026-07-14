package com.tiltguard.api.web;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tiltguard.api.domain.BettingSession;
import com.tiltguard.api.domain.RiskBand;
import com.tiltguard.api.domain.ScoreFactor;
import com.tiltguard.api.dto.MlScoreResponse;
import com.tiltguard.api.intervention.InterventionService;
import com.tiltguard.api.repository.BettingSessionRepository;
import com.tiltguard.api.service.ScoringClient;
import com.tiltguard.api.service.SessionService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * WebMvc slice test: real controllers + real {@link SessionService}/{@link InterventionService},
 * with the repository and the ML {@link ScoringClient} mocked. Exercises the endpoint ->
 * service -> (mocked) ML path end to end at the web layer.
 */
@WebMvcTest(controllers = {SessionController.class, InterventionController.class})
@Import({SessionService.class, InterventionService.class})
class SessionControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private BettingSessionRepository repository;

    @MockBean
    private ScoringClient scoringClient;

    private static final String CREATE_BODY = """
            {
              "playerId": "p1",
              "features": {
                "stakeEscalationRatio": 3.4,
                "lossChaseScore": 0.86,
                "sessionDurationMin": 190,
                "betsPerMin": 5.2,
                "depositVelocity": 4.1,
                "timeOfDayBucket": 3,
                "maxSingleLoss": 420,
                "netPosition": -560
              }
            }
            """;

    private BettingSession unscored(long id) {
        BettingSession s = new BettingSession();
        s.setId(id);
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
        return s;
    }

    private BettingSession scored(long id) {
        BettingSession s = unscored(id);
        s.setRiskScore(0.92);
        s.setRiskBand(RiskBand.RED);
        s.setTopFactors(List.of(new ScoreFactor("stake_escalation_ratio", 0.34, 3.4)));
        s.setScoredAt(Instant.now());
        return s;
    }

    @Test
    void createSession_returns201_unscored() throws Exception {
        when(repository.save(any(BettingSession.class))).thenAnswer(inv -> {
            BettingSession s = inv.getArgument(0);
            if (s.getId() == null) {
                s.setId(1L);
            }
            return s;
        });

        mvc.perform(post("/api/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.playerId").value("p1"))
                .andExpect(jsonPath("$.scored").value(false))
                .andExpect(jsonPath("$.riskBand").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.intervention").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.features.stakeEscalationRatio").value(3.4));

        verify(repository).save(any(BettingSession.class));
    }

    @Test
    void scoreSession_callsMlAndStoresResult() throws Exception {
        when(repository.findById(eq(5L))).thenReturn(Optional.of(unscored(5L)));
        when(scoringClient.score(any())).thenReturn(new MlScoreResponse(
                0.92, "red",
                List.of(new MlScoreResponse.MlTopFactor("stake_escalation_ratio", 0.34, 3.4))));
        when(repository.save(any(BettingSession.class))).thenAnswer(inv -> inv.getArgument(0));

        mvc.perform(post("/api/sessions/5/score"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.scored").value(true))
                .andExpect(jsonPath("$.riskScore").value(0.92))
                .andExpect(jsonPath("$.riskBand").value("red"))
                .andExpect(jsonPath("$.topFactors[0].feature").value("stake_escalation_ratio"))
                .andExpect(jsonPath("$.intervention.tier").value("HARD_INTERVENTION"))
                .andExpect(jsonPath("$.intervention.actions").isArray());

        verify(scoringClient).score(any());
        verify(repository).save(any(BettingSession.class));
    }

    @Test
    void scoreSession_missing_returns404() throws Exception {
        when(repository.findById(eq(999L))).thenReturn(Optional.empty());

        mvc.perform(post("/api/sessions/999/score"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void listSessions_returnsScoredSessions() throws Exception {
        when(repository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(scored(5L)));

        mvc.perform(get("/api/sessions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].riskBand").value("red"))
                .andExpect(jsonPath("$[0].scored").value(true));
    }

    @Test
    void invalidBucket_returns400() throws Exception {
        String bad = CREATE_BODY.replace("\"timeOfDayBucket\": 3", "\"timeOfDayBucket\": 9");

        mvc.perform(post("/api/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bad))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details").isArray());
    }

    @Test
    void listInterventions_onlyForScoredSessions() throws Exception {
        when(repository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(scored(5L), unscored(6L)));

        mvc.perform(get("/api/interventions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].sessionId").value(5))
                .andExpect(jsonPath("$[0].tier").value("HARD_INTERVENTION"))
                .andExpect(jsonPath("$[0].riskBand").value("red"));
    }
}
