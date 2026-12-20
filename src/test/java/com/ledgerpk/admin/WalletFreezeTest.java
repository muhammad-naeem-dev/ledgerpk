package com.ledgerpk.admin;

import com.ledgerpk.TestcontainersConfiguration;
import com.ledgerpk.transfer.TransferRequest;
import com.ledgerpk.transfer.TransferResponse;
import com.ledgerpk.user.LoginRequest;
import com.ledgerpk.user.LoginResponse;
import com.ledgerpk.user.MeResponse;
import com.ledgerpk.user.SignupRequest;
import com.ledgerpk.user.SignupResponse;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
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

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class WalletFreezeTest {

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
    void frozenWalletCannotMoveMoneyUntilUnfrozen() {
        String admin = newAdminToken();
        String ali = newUser();
        String sara = newUser();
        topUp(admin, ali, 50_000);
        String aliToken = login(ali);

        WalletStatusResponse frozen = changeStatus(admin, "freeze", ali);
        assertThat(frozen.status()).isEqualTo("FROZEN");
        assertThat(frozen.changed()).isTrue();

        assertRejected(422, "ACCOUNT_FROZEN", () -> send(aliToken, sara, 10_000));   // cannot send
        assertRejected(409, "ACCOUNT_FROZEN", () -> topUp(admin, ali, 1_000));       // cannot receive

        WalletStatusResponse active = changeStatus(admin, "unfreeze", ali);
        assertThat(active.status()).isEqualTo("ACTIVE");
        send(aliToken, sara, 10_000);   // works again
        assertThat(balanceOf(sara)).isEqualTo(10_000);

        int auditRows = jdbc.sql("SELECT count(*) FROM wallet_status_changes WHERE wallet_id = ?")
                .param(frozen.walletId()).query(Integer.class).single();
        assertThat(auditRows).isEqualTo(2);
    }

    @Test
    void normalUserCannotFreeze() {
        String userToken = login(newUser());
        String ali = newUser();

        assertThatThrownBy(() -> changeStatus(userToken, "freeze", ali))
                .isInstanceOf(HttpClientErrorException.Forbidden.class);
    }

    private static void assertRejected(int status, String code, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOfSatisfying(HttpClientErrorException.class, e -> {
            assertThat(e.getStatusCode().value()).isEqualTo(status);
            assertThat(e.getResponseBodyAsString()).contains(code);
        });
    }

    private WalletStatusResponse changeStatus(String token, String action, String phone) {
        return http.post().uri("/api/v1/admin/wallets/" + action)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new WalletStatusRequest(phone, "Test reason"))
                .retrieve().body(WalletStatusResponse.class);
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

    private TopUpResponse topUp(String adminToken, String phone, long amount) {
        return http.post().uri("/api/v1/admin/topups")
                .header("Authorization", "Bearer " + adminToken)
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new TopUpRequest(phone, amount))
                .retrieve().body(TopUpResponse.class);
    }

    private TransferResponse send(String token, String toPhone, long amount) {
        return http.post().uri("/api/v1/transfers")
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new TransferRequest(toPhone, amount))
                .retrieve().body(TransferResponse.class);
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