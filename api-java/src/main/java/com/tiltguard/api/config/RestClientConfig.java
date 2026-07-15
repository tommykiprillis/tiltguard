package com.tiltguard.api.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * {@link RestClient} used to call the Python ML scoring service. Base URL comes from the
 * {@code ML_SERVICE_URL} env var (default {@code http://localhost:7860}).
 *
 * <p>The read timeout is generous (30s) so the first request can ride through a free-tier
 * cold start where the ML host is waking up. The base URL is normalised so a bare hostname
 * (e.g. Render's {@code fromService} host injection, {@code tiltguard-ml.onrender.com}) is
 * upgraded to {@code https://…}.
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient mlRestClient(@Value("${tiltguard.ml-service-url}") String baseUrl) {
        ClientHttpRequestFactorySettings settings = ClientHttpRequestFactorySettings.DEFAULTS
                .withConnectTimeout(Duration.ofSeconds(10))
                // Long enough for a single call to ride through a free-tier ML cold start
                // (Render can take ~30-60s to wake a sleeping service).
                .withReadTimeout(Duration.ofSeconds(60));
        ClientHttpRequestFactory factory = ClientHttpRequestFactories.get(settings);
        return RestClient.builder()
                .baseUrl(normalizeBaseUrl(baseUrl))
                .requestFactory(factory)
                .build();
    }

    /** Add a scheme if missing (defaulting to https) and strip any trailing slashes. */
    static String normalizeBaseUrl(String raw) {
        String url = raw == null ? "" : raw.trim();
        if (url.isEmpty()) {
            return url;
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }
}
