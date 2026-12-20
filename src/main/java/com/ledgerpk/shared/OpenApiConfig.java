package com.ledgerpk.shared;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** API docs at /swagger-ui.html. The "Authorize" button there takes a JWT from /api/v1/auth/login. */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI ledgerpkOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("LedgerPK API")
                        .version("v1")
                        .description("Digital wallet on a double-entry ledger. Mock money only. All amounts are in paisa."))
                .addSecurityItem(new SecurityRequirement().addList("bearer"))
                .components(new Components().addSecuritySchemes("bearer",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }
}