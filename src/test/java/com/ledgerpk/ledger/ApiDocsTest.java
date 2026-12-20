package com.ledgerpk;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class ApiDocsTest {

    @Value("${local.server.port}")
    int port;

    @Test
    void openApiDocumentListsOurEndpoints() {
        String docs = RestClient.create("http://localhost:" + port)
                .get().uri("/v3/api-docs")
                .retrieve().body(String.class);

        assertThat(docs).contains("/api/v1/transfers", "/api/v1/auth/login", "bearer");
    }
}