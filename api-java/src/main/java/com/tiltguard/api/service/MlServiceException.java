package com.tiltguard.api.service;

/** Thrown when the ML scoring service errors or is unreachable. Mapped to HTTP 502. */
public class MlServiceException extends RuntimeException {
    public MlServiceException(String message) {
        super(message);
    }

    public MlServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
