package com.tiltguard.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * TiltGuard BFF (backend-for-frontend).
 *
 * <p>Owns session state and the tiered intervention rulebook, and orchestrates risk
 * scoring by calling the Python ML scoring service. The dashboard talks only to this API.
 */
@SpringBootApplication
public class TiltGuardApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(TiltGuardApiApplication.class, args);
    }
}
