package com.tiltguard.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI/Swagger metadata. UI served at {@code /swagger-ui.html}. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI tiltGuardOpenApi() {
        return new OpenAPI().info(new Info()
                .title("TiltGuard API")
                .version("0.1.0")
                .description("Responsible-gambling BFF: session ingest, ML risk scoring "
                        + "orchestration, and the tiered intervention engine.")
                .contact(new Contact().name("TiltGuard"))
                .license(new License().name("MIT")));
    }
}
