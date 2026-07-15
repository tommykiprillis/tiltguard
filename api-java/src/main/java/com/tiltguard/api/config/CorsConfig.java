package com.tiltguard.api.config;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Enables CORS for the frontend origin(s). Origins come from
 * {@code TILTGUARD_CORS_ORIGINS} (comma-separated); defaults cover local Vite/React dev.
 *
 * <p>Set the value to {@code *} to allow any origin — convenient for a zero-config free
 * deploy before you know the frontend URL. (Credentials are disabled, so wildcard origins
 * are permitted.)
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    private final List<String> allowedOrigins;

    public CorsConfig(@Value("${tiltguard.cors.allowed-origins}") List<String> allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        var mapping = registry.addMapping("/api/**")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(false)
                .maxAge(3600);

        boolean wildcard = allowedOrigins.stream().map(String::trim).anyMatch("*"::equals);
        if (wildcard) {
            mapping.allowedOriginPatterns("*");
        } else {
            mapping.allowedOrigins(allowedOrigins.toArray(String[]::new));
        }
    }
}
