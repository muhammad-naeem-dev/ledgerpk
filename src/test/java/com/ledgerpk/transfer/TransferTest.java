package com.ledgerpk.transfer;

import com.ledgerpk.TestcontainersConfiguration;
import com.ledgerpk.admin.TopUpRequest;
import com.ledgerpk.admin.TopUpResponse;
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

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class TransferTest {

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
    void transferMovesMoneyAndTheBooksStayBalanced() {
        String ali = newUser();
        String sara = newUser();
        topUp(newAdminToken(), ali, 50_000);

        TransferResponse transfer = send(login(ali), UUID.randomUUID(), sara, 20_000);

        assertThat(transfer.status()).isEqualTo(TransferStatus.POSTED);
        assertThat(balanceOf(ali)).isEqualTo(30_000);
        assertThat(balanceOf(sara)).isEqualTo(20_000);
        long debitsMinusCredits = jdbc.sql(
                        "SELECT COALESCE(SUM(CASE WHEN direction = 'DEBIT' THEN amount ELSE -amount END), 0) FROM ledger_entries")
                .query(Long.class).single();
        assertThat(debitsMinusCredits).isZero();
    }

    @Test
    void retryWithSameKeyDoesNotSendTwice() {
        String ali = newUser();
        String sara = newUser();
        topUp(newAdminToken(), ali, 50_000);
        String token = login(ali);
        UUID key = UUID.randomUUID();

        TransferResponse first = send(token, key, sara, 20_000);
        TransferResponse retry = send(token, key, sara, 20_000);

        assertThat(retry.transferId()).isEqualTo(first.transferId());
        assertThat(balanceOf(ali)).isEqualTo(30_000);
        assertThat(balanceOf(sara)).isEqualTo(20_000);
    }

    @Test
    void notEnoughBalanceIsRejectedAndRemembered() {
        String ali = newUser();
        String sara = newUser();
        String token = login(ali);
        UUID key = UUID.randomUUID();

        assertRejectedForInsufficientFunds(() -> send(token, key, sara, 10_000));
        assertRejectedForInsufficientFunds(() -> send(token, key, sara, 10_000));   // the retry gets the same answer

        String failureCode = jdbc.sql("SELECT failure_code FROM transfers WHERE idempotency_key = ?")
                .param(key).query(String.class).single();
        assertThat(failureCode).isEqualTo("INSUFFICIENT_FUNDS");
        assertThat(balanceOf(sara)).isZero();
    }

    @Test
    void cannotSendToSelf() {
        String ali = newUser();
        String token = login(ali);

        assertThatThrownBy(() -> send(token, UUID.randomUUID(), ali, 1_000))
                .isInstanceOf(HttpClientErrorException.BadRequest.class);
    }

    @Test
    void parallelTransfersNeverOverdraw() throws Exception {
        String ali = newUser();
        String sara = newUser();
        topUp(newAdminToken(), ali, 50_000);
        String token = login(ali);

        // 10 transfers of Rs 100 at the same moment, but Ali only has Rs 500.
        int attempts = 10;
        CountDownLatch startTogether = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(attempts)) {
            for (int i = 0; i < attempts; i++) {
                results.add(pool.submit(() -> {
                    startTogether.await();
                    try {
                        send(token, UUID.randomUUID(), sara, 10_000);
                        return true;
                    } catch (HttpClientErrorException e) {
                        if (e.getStatusCode().value() == 422) {
                            return false;
                        }
                        throw e;
                    }
                }));
            }
            startTogether.countDown();
        }   // close() waits until every transfer has finished

        int posted = 0;
        for (Future<Boolean> result : results) {
            if (result.get()) {
                posted++;
            }
        }
        assertThat(posted).isEqualTo(5);
        assertThat(balanceOf(ali)).isZero();
        assertThat(balanceOf(sara)).isEqualTo(50_000);
    }

    private static void assertRejectedForInsufficientFunds(ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOfSatisfying(HttpClientErrorException.class, e -> {
            assertThat(e.getStatusCode().value()).isEqualTo(422);
            assertThat(e.getResponseBodyAsString()).contains("INSUFFICIENT_FUNDS");
        });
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

    private void topUp(String adminToken, String phone, long amount) {
        http.post().uri("/api/v1/admin/topups")
                .header("Authorization", "Bearer " + adminToken)
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new TopUpRequest(phone, amount))
                .retrieve().body(TopUpResponse.class);
    }

    private TransferResponse send(String token, UUID idempotencyKey, String toPhone, long amount) {
        return http.post().uri("/api/v1/transfers")
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", idempotencyKey.toString())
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