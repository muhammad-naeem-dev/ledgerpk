package com.ledgerpk.admin;

import com.ledgerpk.TestcontainersConfiguration;
import com.ledgerpk.user.LoginRequest;
import com.ledgerpk.user.LoginResponse;
import com.ledgerpk.user.MeResponse;
import com.ledgerpk.user.SignupRequest;
import com.ledgerpk.user.SignupResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class AdminTopUpTest {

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
    void adminCanTopUpAWallet() {
        String admin = newAdminToken();
        String ali = newUser();

        TopUpResponse response = topUp(admin, "key-1", ali, 50_000);

        assertThat(response.amount()).isEqualTo(50_000);
        assertThat(balanceOf(ali)).isEqualTo(50_000);
    }

    @Test
    void retryWithSameKeyDoesNotAddMoneyTwice() {
        String admin = newAdminToken();
        String ali = newUser();

        TopUpResponse first = topUp(admin, "key-1", ali, 50_000);
        TopUpResponse retry = topUp(admin, "key-1", ali, 50_000);

        assertThat(retry.topUpId()).isEqualTo(first.topUpId());
        assertThat(retry.transactionId()).isEqualTo(first.transactionId());
        assertThat(balanceOf(ali)).isEqualTo(50_000);
    }

    @Test
    void sameKeyForADifferentAmountIsRejected() {
        String admin = newAdminToken();
        String ali = newUser();
        topUp(admin, "key-1", ali, 50_000);

        assertThatThrownBy(() -> topUp(admin, "key-1", ali, 99_000))
                .isInstanceOf(HttpClientErrorException.Conflict.class);
        assertThat(balanceOf(ali)).isEqualTo(50_000);
    }

    @Test
    void normalUserCannotTopUp() {
        String userToken = login(newUser());
        String ali = newUser();

        assertThatThrownBy(() -> topUp(userToken, "key-1", ali, 50_000))
                .isInstanceOf(HttpClientErrorException.Forbidden.class);
        assertThat(balanceOf(ali)).isZero();
    }

    @Test
    void unknownPhoneIsRejected() {
        String admin = newAdminToken();

        assertThatThrownBy(() -> topUp(admin, "key-1", randomPhone(), 50_000))
                .isInstanceOf(HttpClientErrorException.NotFound.class);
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

    /** Signs up a new user, makes them an admin, and returns their access token. */
    private String newAdminToken() {
        String phone = newUser();
        jdbc.sql("UPDATE users SET role = 'ADMIN' WHERE phone = ?").param(phone).update();
        return login(phone);
    }

    private String login(String phone) {
        return http.post().uri("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new LoginRequest(phone, PASSWORD))
                .retrieve().body(LoginResponse.class).accessToken();
    }

    private TopUpResponse topUp(String token, String idempotencyKey, String phone, long amount) {
        return http.post().uri("/api/v1/admin/topups")
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new TopUpRequest(phone, amount))
                .retrieve().body(TopUpResponse.class);
    }

    private long balanceOf(String phone) {
        return http.get().uri("/api/v1/me")
                .header("Authorization", "Bearer " + login(phone))
                .retrieve().body(MeResponse.class).balance();
    }

    private static String randomPhone() {
        return "+923" + String.format("%09d", ThreadLocalRandom.current().nextLong(1_000_000_000L));
    }
}