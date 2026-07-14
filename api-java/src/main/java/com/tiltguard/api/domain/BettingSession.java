package com.tiltguard.api.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * A live betting session, persisted to embedded H2.
 *
 * <p>Holds the eight engineered features on ingest, and the ML scoring result
 * (score, band, contributing factors) once {@code POST /api/sessions/{id}/score} runs.
 */
@Entity
@Table(name = "betting_sessions")
public class BettingSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "player_id")
    private String playerId;

    // --- engineered features ------------------------------------------------
    private double stakeEscalationRatio;
    private double lossChaseScore;
    private double sessionDurationMin;
    private double betsPerMin;
    private double depositVelocity;
    private int timeOfDayBucket;
    private double maxSingleLoss;
    private double netPosition;

    // --- scoring result (null until scored) ---------------------------------
    private Double riskScore;

    @Enumerated(EnumType.STRING)
    private RiskBand riskBand;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "session_top_factors",
            joinColumns = @JoinColumn(name = "session_id"))
    private List<ScoreFactor> topFactors = new ArrayList<>();

    private Instant createdAt;
    private Instant scoredAt;

    public boolean isScored() {
        return riskBand != null && riskScore != null;
    }

    // --- getters / setters --------------------------------------------------
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPlayerId() {
        return playerId;
    }

    public void setPlayerId(String playerId) {
        this.playerId = playerId;
    }

    public double getStakeEscalationRatio() {
        return stakeEscalationRatio;
    }

    public void setStakeEscalationRatio(double stakeEscalationRatio) {
        this.stakeEscalationRatio = stakeEscalationRatio;
    }

    public double getLossChaseScore() {
        return lossChaseScore;
    }

    public void setLossChaseScore(double lossChaseScore) {
        this.lossChaseScore = lossChaseScore;
    }

    public double getSessionDurationMin() {
        return sessionDurationMin;
    }

    public void setSessionDurationMin(double sessionDurationMin) {
        this.sessionDurationMin = sessionDurationMin;
    }

    public double getBetsPerMin() {
        return betsPerMin;
    }

    public void setBetsPerMin(double betsPerMin) {
        this.betsPerMin = betsPerMin;
    }

    public double getDepositVelocity() {
        return depositVelocity;
    }

    public void setDepositVelocity(double depositVelocity) {
        this.depositVelocity = depositVelocity;
    }

    public int getTimeOfDayBucket() {
        return timeOfDayBucket;
    }

    public void setTimeOfDayBucket(int timeOfDayBucket) {
        this.timeOfDayBucket = timeOfDayBucket;
    }

    public double getMaxSingleLoss() {
        return maxSingleLoss;
    }

    public void setMaxSingleLoss(double maxSingleLoss) {
        this.maxSingleLoss = maxSingleLoss;
    }

    public double getNetPosition() {
        return netPosition;
    }

    public void setNetPosition(double netPosition) {
        this.netPosition = netPosition;
    }

    public Double getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(Double riskScore) {
        this.riskScore = riskScore;
    }

    public RiskBand getRiskBand() {
        return riskBand;
    }

    public void setRiskBand(RiskBand riskBand) {
        this.riskBand = riskBand;
    }

    public List<ScoreFactor> getTopFactors() {
        return topFactors;
    }

    public void setTopFactors(List<ScoreFactor> topFactors) {
        this.topFactors = topFactors;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getScoredAt() {
        return scoredAt;
    }

    public void setScoredAt(Instant scoredAt) {
        this.scoredAt = scoredAt;
    }
}
