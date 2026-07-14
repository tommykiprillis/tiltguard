package com.tiltguard.api.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * A single feature's contribution to the risk score, as returned by the ML service and
 * persisted alongside the session.
 */
@Embeddable
public class ScoreFactor {

    @Column(name = "feature")
    private String feature;

    @Column(name = "contribution")
    private double contribution;

    // "value" is a reserved word in H2; use a safe column name.
    @Column(name = "factor_value")
    private double value;

    protected ScoreFactor() {
        // required by JPA
    }

    public ScoreFactor(String feature, double contribution, double value) {
        this.feature = feature;
        this.contribution = contribution;
        this.value = value;
    }

    public String getFeature() {
        return feature;
    }

    public double getContribution() {
        return contribution;
    }

    public double getValue() {
        return value;
    }
}
