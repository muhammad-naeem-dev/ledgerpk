package com.ledgerpk.user;

import com.ledgerpk.TestcontainersConfiguration;
import com.ledgerpk.admin.TopUpRequest;
import com.ledgerpk.admin.TopUpResponse;
import com.ledgerpk.transfer.TransferRequest;
import com.ledgerpk.transfer.TransferResponse;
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
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class HistoryTest {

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
    void historyShowsMoneyInAndOutNewestFirst() {
        String ali = newUser("Ali Khan");
        String sara = newUser("Sara Ahmed");
        topUp(newAdminToken(), ali, 50_000);
        String aliToken = login(ali);
        String saraToken = login(sara);

        send(aliToken, sara, 20_000);
        send(saraToken, ali, 5_000);
        assertThatThrownBy(() -> send(aliToken, sara, 999_999))   // rejected, so it never reaches the ledger
                .isInstanceOf(HttpClientErrorException.class);

        HistoryPage page = history(aliToken, null, 20);

        assertThat(page.items())
                .extracting(HistoryItem::type, HistoryItem::amount, HistoryItem::counterpartyName)
                .containsExactly(
                        tuple("IN", 5_000L, "Sara Ahmed"),
                        tuple("OUT", 20_000L, "Sara Ahmed"),
                        tuple("IN", 50_000L, "LedgerPK"));
        assertThat(page.nextCursor()).isNull();
        assertThat(history(saraToken, null, 20).items()).hasSize(2);   // Sara sees only her own entries
    }

    @Test
    void pagesFollowTheCursorWithoutGapsOrRepeats() {
        String ali = newUser("Ali Khan");
        String admin = newAdminToken();
        for (int i = 1; i <= 5; i++) {
            topUp(admin, ali, i * 1_000L);
        }
        String token = login(ali);

        List<Long> seen = new ArrayList<>();
        Long cursor = null;
        int pages = 0;
        do {
            HistoryPage page = history(token, cursor, 2);
            page.items().forEach(item -> seen.add(item.entryId()));
            cursor = page.nextCursor();
            pages++;
        } while (cursor != null);

        assertThat(pages).isEqualTo(3);   // 2 + 2 + 1
        assertThat(seen).hasSize(5).doesNotHaveDuplicates().isSortedAccordingTo(Comparator.reverseOrder());
    }

    private HistoryPage history(String token, Long cursor, int limit) {
        String url = "/api/v1/me/transactions?limit=" + limit + (cursor != null ? "&cursor=" + cursor : "");
        return http.get().uri(url)
                .header("Authorization", "Bearer " + token)
                .retrieve().body(HistoryPage.class);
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

    private void send(String token, String toPhone, long amount) {
        http.post().uri("/api/v1/transfers")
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