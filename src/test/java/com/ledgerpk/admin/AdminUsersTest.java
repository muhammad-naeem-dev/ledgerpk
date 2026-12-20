package com.ledgerpk.admin;

import com.ledgerpk.TestcontainersConfiguration;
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
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class AdminUsersTest {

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
    void adminSeesEachUserWithBalanceAndStatus() {
        String admin = newAdminToken();
        String name = "Zainab " + UUID.randomUUID().toString().substring(0, 8);   // unique, so the search finds one row
        String phone = newUser(name);
        topUp(admin, phone, 12_300);
        freeze(admin, phone);

        AdminUsersPage page = list(admin, name.toLowerCase());

        assertThat(page.total()).isEqualTo(1);
        assertThat(page.items()).singleElement().satisfies(row -> {
            assertThat(row.phone()).isEqualTo(phone);
            assertThat(row.role()).isEqualTo("USER");
            assertThat(row.balance()).isEqualTo(12_300);
            assertThat(row.frozen()).isTrue();
        });
    }

    @Test
    void phoneTypedTheLocalWayIsFound() {
        String admin = newAdminToken();
        String phone = newUser("Local Format");
        String local = "0" + phone.substring(3);   // +923001234567 -> 03001234567

        AdminUsersPage page = list(admin, local);

        assertThat(page.items()).extracting(AdminUserRow::phone).containsExactly(phone);
    }

    @Test
    void normalUserCannotListUsers() {
        String userToken = login(newUser("Normal User"));

        assertThatThrownBy(() -> list(userToken, ""))
                .isInstanceOf(HttpClientErrorException.Forbidden.class);
    }

    private AdminUsersPage list(String token, String query) {
        return http.get().uri("/api/v1/admin/users?query={query}", query)
                .header("Authorization", "Bearer " + token)
                .retrieve().body(AdminUsersPage.class);
    }

    private void freeze(String adminToken, String phone) {
        http.post().uri("/api/v1/admin/wallets/freeze")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new WalletStatusRequest(phone, "Test reason"))
                .retrieve().body(WalletStatusResponse.class);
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

    private static String randomPhone() {
        return "+923" + String.format("%09d", ThreadLocalRandom.current().nextLong(1_000_000_000L));
    }
}
