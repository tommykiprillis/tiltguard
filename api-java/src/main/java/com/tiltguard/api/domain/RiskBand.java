package com.tiltguard.api.domain;

/**
 * Risk band as decided by the ML scoring service. Thresholds are single-sourced in the
 * model's {@code feature_schema.json}; this API never recomputes the band from a score,
 * it stores and maps whatever the ML service returns.
 */
public enum RiskBand {
    GREEN,
    AMBER,
    RED;

    /** Parse the lowercase band string returned by the ML service (green/amber/red). */
    public static RiskBand fromMlString(String value) {
        if (value == null) {
            throw new IllegalArgumentException("risk_band is missing from the ML response");
        }
        return switch (value.trim().toLowerCase()) {
            case "green" -> GREEN;
            case "amber" -> AMBER;
            case "red" -> RED;
            default -> throw new IllegalArgumentException("Unknown risk_band: " + value);
        };
    }

    /** Lowercase wire form used in API responses. */
    public String wireName() {
        return name().toLowerCase();
    }
}
