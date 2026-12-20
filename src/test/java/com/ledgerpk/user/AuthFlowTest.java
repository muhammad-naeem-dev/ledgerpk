package com.ledgerpk.user;

import com.ledgerpk.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Real HTTP calls against the running app, the same way a frontend would call it. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class AuthFlowTest {

    @Value("${local.server.port}")
    int port;

    RestClient http;

    @BeforeEach
    void setUp() {
        http = RestClient.create("http://localhost:" + port);
    }

    @Test
    void signupThenLoginThenReadOwnProfile() {
        String phone = randomPhone();
        SignupResponse signup = post("/api/v1/auth/signup", new SignupRequest(phone, "Sara Ahmed", "secret-password"), SignupResponse.class);
        LoginResponse login = post("/api/v1/auth/login", new LoginRequest(phone, "secret-password"), LoginResponse.class);

        MeResponse me = http.get().uri("/api/v1/me")
                .header("Authorization", "Bearer " + login.accessToken())
                .retrieve().body(MeResponse.class);

        assertThat(me.userId()).isEqualTo(signup.userId());
        assertThat(me.walletId()).isEqualTo(signup.walletId());
        assertThat(me.balance()).isZero();
    }

    @Test
    void wrongPasswordIsRejected() {
        String phone = randomPhone();
        post("/api/v1/auth/signup", new SignupRequest(phone, "Sara Ahmed", "secret-password"), SignupResponse.class);

        assertThatThrownBy(() -> post("/api/v1/auth/login", new LoginRequest(phone, "wrong-password"), LoginResponse.class))
                .isInstanceOf(HttpClientErrorException.Unauthorized.class);
    }

    @Test
    void unknownPhoneIsRejected() {
        assertThatThrownBy(() -> post("/api/v1/auth/login", new LoginRequest(randomPhone(), "secret-password"), LoginResponse.class))
                .isInstanceOf(HttpClientErrorException.Unauthorized.class);
    }

    @Test
    void profileNeedsAToken() {
        assertThatThrownBy(() -> http.get().uri("/api/v1/me").retrieve().toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.Unauthorized.class);
    }

    @Test
    void tamperedTokenIsRejected() {
        String phone = randomPhone();
        post("/api/v1/auth/signup", new SignupRequest(phone, "Sara Ahmed", "secret-password"), SignupResponse.class);
        String token = post("/api/v1/auth/login", new LoginRequest(phone, "secret-password"), LoginResponse.class).accessToken();

        // Change one character in the middle of the signature.
        String[] parts = token.split("\\.");
        char c = parts[2].charAt(10);
        String signature = parts[2].substring(0, 10) + (c == 'A' ? 'B' : 'A') + parts[2].substring(11);
        String tampered = parts[0] + "." + parts[1] + "." + signature;

        assertThatThrownBy(() -> http.get().uri("/api/v1/me")
                .header("Authorization", "Bearer " + tampered)
                .retrieve().toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.Unauthorized.class);
    }

    @Test
    void loggedInUserCanLookUpARecipientByPhone() {
        String saraPhone = randomPhone();
        post("/api/v1/auth/signup", new SignupRequest(saraPhone, "Sara Ahmed", "secret-password"), SignupResponse.class);
        String aliPhone = randomPhone();
        post("/api/v1/auth/signup", new SignupRequest(aliPhone, "Ali Khan", "secret-password"), SignupResponse.class);
        String token = post("/api/v1/auth/login", new LoginRequest(aliPhone, "secret-password"), LoginResponse.class).accessToken();

        // {phone} is a URI variable, so "+" is sent as %2B and not read as a space.
        RecipientResponse sara = http.get().uri("/api/v1/recipients?phone={phone}", saraPhone)
                .header("Authorization", "Bearer " + token)
                .retrieve().body(RecipientResponse.class);
        assertThat(sara.fullName()).isEqualTo("Sara Ahmed");

        assertThatThrownBy(() -> http.get().uri("/api/v1/recipients?phone={phone}", randomPhone())
                .header("Authorization", "Bearer " + token)
                .retrieve().toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.NotFound.class);
    }

    private <T> T post(String path, Object body, Class<T> type) {
        return http.post().uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(type);
    }

    private static String randomPhone() {
        return "+923" + String.format("%09d", ThreadLocalRandom.current().nextLong(1_000_000_000L));
    }
}