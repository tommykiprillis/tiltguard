package com.tiltguard.api.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RestClientConfigTest {

    @Test
    void keepsExplicitSchemesAndStripsTrailingSlash() {
        assertThat(RestClientConfig.normalizeBaseUrl("http://localhost:7860")).isEqualTo("http://localhost:7860");
        assertThat(RestClientConfig.normalizeBaseUrl("http://ml-service:7860/")).isEqualTo("http://ml-service:7860");
        assertThat(RestClientConfig.normalizeBaseUrl("https://x.example//")).isEqualTo("https://x.example");
    }

    @Test
    void addsHttpsToBareHost() {
        // e.g. Render's fromService `host` injection.
        assertThat(RestClientConfig.normalizeBaseUrl("tiltguard-ml.onrender.com"))
                .isEqualTo("https://tiltguard-ml.onrender.com");
        assertThat(RestClientConfig.normalizeBaseUrl("  tiltguard-ml.onrender.com/  "))
                .isEqualTo("https://tiltguard-ml.onrender.com");
    }
}
