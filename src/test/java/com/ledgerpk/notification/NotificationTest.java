package com.ledgerpk.notification;

import com.ledgerpk.TestcontainersConfiguration;
import com.ledgerpk.admin.TopUpRequest;
import com.ledgerpk.admin.TopUpResponse;
import com.ledgerpk.notification.internal.NotificationStore;
import com.ledgerpk.transfer.TransferRequest;
import com.ledgerpk.transfer.TransferResponse;
import com.ledgerpk.user.LoginRequest;
import com.ledgerpk.user.LoginResponse;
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
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class NotificationTest {

    static final String PASSWORD = "secret-password";

    @Value("${local.server.port}")
    int port;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    NotificationStore store;

    RestClient http;

    @BeforeEach
    void setUp() {
        http = RestClient.create("http://localhost:" + port);
    }

    @Test
    void receiverAndTopUpAreNotified() {
        String ali = newUser("Ali Khan");
        String sara = newUser("Sara Ahmed");
        topUp(newAdminToken(), ali, 50_000);
        send(login(ali), sara, 20_000);
        String aliToken = login(ali);
        String saraToken = login(sara);

        // Listeners run in the background after the commit, so give them a moment.
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            assertThat(notifications(saraToken)).extracting(NotificationItem::message)
                    .containsExactly("You received Rs 200 from Ali Khan");
            assertThat(notifications(aliToken)).extracting(NotificationItem::message)
                    .containsExactly("Rs 500 was added to your wallet");
        });
    }

    @Test
    void eventGoesThroughTheOutboxAndIsMarkedCompleted() {
        String ali = newUser("Ali Khan");
        String sara = newUser("Sara Ahmed");
        topUp(newAdminToken(), ali, 50_000);

        TransferResponse transfer = send(login(ali), sara, 20_000);

        // One outbox row per listener: the notification listener and the Kafka externalizer.
        String like = "%" + transfer.transferId() + "%";
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
            int total = jdbc.sql("SELECT count(*) FROM event_publication WHERE serialized_event LIKE ?")
                    .param(like).query(Integer.class).single();
            int unfinished = jdbc.sql("""
                            SELECT count(*) FROM event_publication
                            WHERE serialized_event LIKE ? AND completion_date IS NULL
                            """)
                    .param(like).query(Integer.class).single();
            assertThat(total).isEqualTo(2);
            assertThat(unfinished).isZero();
        });
    }

    @Test
    void theSameEventTwiceNotifiesOnlyOnce() {
        String phone = newUser("Ali Khan");
        UUID userId = jdbc.sql("SELECT id FROM users WHERE phone = ?").param(phone).query(UUID.class).single();
        UUID sourceId = UUID.randomUUID();

        store.add(userId, sourceId, "Rs 500 was added to your wallet");
        store.add(userId, sourceId, "Rs 500 was added to your wallet");   // e.g. an event delivered again after a retry

        assertThat(store.latestFor(userId, 20)).hasSize(1);
    }

    private List<NotificationItem> notifications(String token) {
        NotificationItem[] items = http.get().uri("/api/v1/me/notifications")
                .header("Authorization", "Bearer " + token)
                .retrieve().body(NotificationItem[].class);
        return List.of(items);
    }

    /** Signs up a new user and returns their phone number. */
    private String newUser(String fullName) {
        String phone = randomPhone();
        http.post().uri("/api/v1/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new SignupRequest(phone, fullName, PASSWORD))
                .retrieve().body(SignupResponse.class);
        return phone;
    }

    /** Signs up a new user, makes them an admin, and returns their access token. */
    private String newAdminToken() {
        String phone = newUser("Admin");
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

    private TransferResponse send(String token, String toPhone, long amount) {
        return http.post().uri("/api/v1/transfers")
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new TransferRequest(toPhone, amount))
                .retrieve().body(TransferResponse.class);
    }

    private static String randomPhone() {
        return "+923" + String.format("%09d", ThreadLocalRandom.current().nextLong(1_000_000_000L));
    }
}