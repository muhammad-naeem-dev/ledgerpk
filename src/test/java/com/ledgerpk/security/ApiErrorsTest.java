package com.ledgerpk.security;

import com.ledgerpk.TestcontainersConfiguration;
import com.ledgerpk.admin.TopUpRequest;
import com.ledgerpk.admin.TopUpResponse;
import com.ledgerpk.transfer.TransferRequest;
import com.ledgerpk.user.LoginRequest;
import com.ledgerpk.user.LoginResponse;
import com.ledgerpk.user.SignupRequest;
import com.ledgerpk.user.SignupResponse;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Every error has the same shape (problem details with a "code"), and the rate limits hold. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class ApiErrorsTest {

    static final String PASSWORD = "secret-password";

    @Value("${local.server.port}")
    int port;

    @Autowired
    JdbcClient jdbc;

    RestClient http;

    @BeforeEach
    void setUp() {
        http = RestClient.create("http://localhost:" + port);
    }

    @Test
    void missingTokenIsAProblemDetail() {
        assertProblem(401, "UNAUTHENTICATED", () -> http.get().uri("/api/v1/me").retrieve().toBodilessEntity());
    }

    @Test
    void userOnAnAdminEndpointIsAProblemDetail() {
        String token = login(newUser());
        assertProblem(403, "FORBIDDEN", () -> http.get().uri("/api/v1/admin/users")
                .header("Authorization", "Bearer " + token)
                .retrieve().toBodilessEntity());
    }

    @Test
    void brokenJsonIsAProblemDetail() {
        assertProblem(400, "MALFORMED_REQUEST", () -> http.post().uri("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{this is not json")
                .retrieve().toBodilessEntity());
    }

    @Test
    void missingIdempotencyKeyIsAProblemDetail() {
        String token = login(newUser());
        assertProblem(400, "MISSING_HEADER", () -> http.post().uri("/api/v1/transfers")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new TransferRequest(randomPhone(), 100))
                .retrieve().toBodilessEntity());
    }

    @Test
    void unknownPathIsAProblemDetail() {
        String token = login(newUser());
        assertProblem(404, "NOT_FOUND", () -> http.get().uri("/api/v1/nothing-here")
                .header("Authorization", "Bearer " + token)
                .retrieve().toBodilessEntity());
    }

    @Test
    void fiveWrongPasswordsLockLoginForAWhile() {
        String phone = newUser();
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> login(phone, "wrong-password"))
                    .isInstanceOf(HttpClientErrorException.Unauthorized.class);
        }

        // Even the right password now waits, so guessing cannot continue.
        assertThatThrownBy(() -> login(phone, PASSWORD)).isInstanceOfSatisfying(HttpClientErrorException.class, e -> {
            assertThat(e.getStatusCode().value()).isEqualTo(429);
            assertThat(e.getResponseBodyAsString()).contains("LOGIN_LOCKED");
            assertThat(e.getResponseHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isNotBlank();
        });
        assertThat(login(newUser())).isNotBlank();   // other accounts are not affected
    }

    @Test
    void moreThan30TransfersAMinuteAreRefused() {
        String ali = newUser();
        String sara = newUser();
        topUp(newAdminToken(), ali, 50_000);
        String token = login(ali);
        for (int i = 0; i < 30; i++) {
            send(token, sara, 100);
        }

        assertProblem(429, "RATE_LIMITED", () -> send(token, sara, 100));
    }

    private void assertProblem(int status, String code, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOfSatisfying(HttpClientErrorException.class, e -> {
            assertThat(e.getStatusCode().value()).isEqualTo(status);
            assertThat(e.getResponseHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).isTrue();
            assertThat(e.getResponseBodyAsString()).contains("\"code\":\"" + code + "\"");
        });
    }

    private void send(String token, String toPhone, long amount) {
        http.post().uri("/api/v1/transfers")
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new TransferRequest(toPhone, amount))
                .retrieve().toBodilessEntity();
    }

    private void topUp(String adminToken, String phone, long amount) {
        http.post().uri("/api/v1/admin/topups")
                .header("Authorization", "Bearer " + adminToken)
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new TopUpRequest(phone, amount))
                .retrieve().body(TopUpResponse.class);
    }

    /** Signs up a new user and returns their phone number. */
    private String newUser() {
        String phone = randomPhone();
        http.post().uri("/api/v1/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new SignupRequest(phone, "Test User", PASSWORD))
                .retrieve().body(SignupResponse.class);
        return phone;
    }

    private String newAdminToken() {
        String phone = newUser();
        jdbc.sql("UPDATE users SET role = 'ADMIN' WHERE phone = ?").param(phone).update();
        return login(phone);
    }

    private String login(String phone) {
        return login(phone, PASSWORD);
    }

    private String login(String phone, String password) {
        return http.post().uri("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new LoginRequest(phone, password))
                .retrieve().body(LoginResponse.class).accessToken();
    }

    private static String randomPhone() {
        return "+923" + String.format("%09d", ThreadLocalRandom.current().nextLong(1_000_000_000L));
    }
}
