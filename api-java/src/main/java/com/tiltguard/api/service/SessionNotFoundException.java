package com.tiltguard.api.service;

/** Thrown when a session id does not exist. Mapped to HTTP 404. */
public class SessionNotFoundException extends RuntimeException {
    public SessionNotFoundException(Long id) {
        super("Session not found: " + id);
    }
}
