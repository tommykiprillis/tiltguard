package com.tiltguard.api.dto;

/** A contributing feature in an API response. */
public record TopFactorDto(String feature, double contribution, double value) {
}
