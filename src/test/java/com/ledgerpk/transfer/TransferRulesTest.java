package com.ledgerpk.transfer;

import com.ledgerpk.TestApi.TestUser;
import com.ledgerpk.TestcontainersConfiguration;
import com.ledgerpk.user.internal.FakeSmsGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.RestClient;

import java.util.UUID;

import static com.ledgerpk.TestApi.assertProblem;
import static com.ledgerpk.TestApi.balance;
import static com.ledgerpk.TestApi.newAdmin;
import static com.ledgerpk.TestApi.newUser;
import static com.ledgerpk.TestApi.send;
import static com.ledgerpk.TestApi.topUp;
import static org.assertj.core.api.Assertions.assertThat;

/** Who may read a transfer, and the daily limit. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class TransferRulesTest {

    @Value("${local.server.port}")
    int port;

    @Autowired
    FakeSmsGateway sms;

    @Autowired
    JdbcClient jdbc;

    RestClient http;
    TestUser admin;
    TestUser ali;
    TestUser sara;

    @BeforeEach
    void setUp() {
        http = RestClient.create("http://localhost:" + port);
        admin = newAdmin(http, sms, jdbc);
        ali = newUser(http, sms, "Ali Khan");
        sara = newUser(http, sms, "Sara Ahmed");
    }

    @Test
    void senderAndReceiverCanReadATransfer() {
        topUp(http, admin.token(), ali.phone(), 1_000);
        UUID transferId = send(http, ali.token(), sara.phone(), 400).transferId();

        TransferDetails seenByAli = details(ali.token(), transferId);
        TransferDetails seenBySara = details(sara.token(), transferId);

        assertThat(seenByAli.direction()).isEqualTo(TransferDirection.SENT);
        assertThat(seenByAli.counterpartyName()).isEqualTo("Sara Ahmed");
        assertThat(seenBySara.direction()).isEqualTo(TransferDirection.RECEIVED);
        assertThat(seenBySara.counterpartyName()).isEqualTo("Ali Khan");
        assertThat(seenBySara.amount()).isEqualTo(400);
    }

    @Test
    void someoneElsesTransferLooksLikeNoTransfer() {
        topUp(http, admin.token(), ali.phone(), 1_000);
        UUID transferId = send(http, ali.token(), sara.phone(), 400).transferId();
        TestUser zain = newUser(http, sms, "Zain Ali");

        assertProblem(404, "TRANSFER_NOT_FOUND", () -> details(zain.token(), transferId));
        assertProblem(404, "TRANSFER_NOT_FOUND", () -> details(zain.token(), UUID.randomUUID()));
    }

    @Test
    void nobodyCanSendMoreThanRs100000InADay() {
        topUp(http, admin.token(), ali.phone(), 10_000_000);
        topUp(http, admin.token(), ali.phone(), 1_000);
        send(http, ali.token(), sara.phone(), 6_000_000);
        send(http, ali.token(), sara.phone(), 4_000_000);   // exactly Rs 100,000 today

        // Ali still has Rs 10, but the limit is reached.
        assertProblem(422, "DAILY_LIMIT_EXCEEDED", () -> send(http, ali.token(), sara.phone(), 100));
        assertThat(balance(http, ali.token())).isEqualTo(1_000);
    }

    private TransferDetails details(String token, UUID transferId) {
        return http.get().uri("/api/v1/transfers/{id}", transferId)
                .header("Authorization", "Bearer " + token)
                .retrieve().body(TransferDetails.class);
    }
}
