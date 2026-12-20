package com.ledgerpk.transfer;

import com.ledgerpk.TestcontainersConfiguration;
import com.ledgerpk.admin.TopUpRequest;
import com.ledgerpk.admin.TopUpResponse;
import com.ledgerpk.user.LoginRequest;
import com.ledgerpk.user.LoginResponse;
import com.ledgerpk.user.SignupRequest;
import com.ledgerpk.user.SignupResponse;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class KafkaExternalizationTest {

    static final String PASSWORD = "secret-password";

    @Value("${local.server.port}")
    int port;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    ConsumerFactory<?, ?> consumerFactory;

    RestClient http;

    @BeforeEach
    void setUp() {
        http = RestClient.create("http://localhost:" + port);
    }

    @Test
    void completedTransferIsPublishedToKafka() {
        String ali = newUser("Ali Khan");
        String sara = newUser("Sara Ahmed");
        topUp(newAdminToken(), ali, 50_000);
        UUID aliId = jdbc.sql("SELECT id FROM users WHERE phone = ?").param(ali).query(UUID.class).single();

        TransferResponse transfer = send(login(ali), sara, 20_000);

        Properties settings = new Properties();
        settings.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        try (Consumer<?, ?> consumer = consumerFactory.createConsumer("test-" + UUID.randomUUID(), null, null, settings)) {
            consumer.subscribe(List.of(TransferTopics.TRANSFERS));
            List<ConsumerRecord<?, ?>> received = new ArrayList<>();

            // Read the topic the way another service would, until our transfer shows up.
            await().atMost(Duration.ofSeconds(30)).pollInSameThread().until(() -> {
                consumer.poll(Duration.ofMillis(500)).forEach(received::add);
                return received.stream().anyMatch(record -> json(record).contains(transfer.transferId().toString()));
            });

            ConsumerRecord<?, ?> ours = received.stream()
                    .filter(record -> json(record).contains(transfer.transferId().toString()))
                    .findFirst().orElseThrow();
            assertThat(ours.key()).isEqualTo(aliId.toString());   // keyed by sender
            assertThat(json(ours)).contains("\"amount\":20000");
        }
    }

    private static String json(ConsumerRecord<?, ?> record) {
        return new String((byte[]) record.value(), StandardCharsets.UTF_8);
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