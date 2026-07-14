package com.tiltguard.api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Smoke test: the full application context wires up (JPA/H2, RestClient, controllers,
 * services, CORS, OpenAPI) without a running ML service.
 */
@SpringBootTest
class TiltGuardApiApplicationTests {

    @Test
    void contextLoads() {
    }
}
