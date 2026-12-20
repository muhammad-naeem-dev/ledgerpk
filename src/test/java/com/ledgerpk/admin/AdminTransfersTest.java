package com.ledgerpk.admin;

import com.ledgerpk.TestApi.TestUser;
import com.ledgerpk.TestcontainersConfiguration;
import com.ledgerpk.transfer.ReversalResponse;
import com.ledgerpk.transfer.TransferDetails;
import com.ledgerpk.transfer.TransferDirection;
import com.ledgerpk.transfer.TransferResponse;
import com.ledgerpk.user.internal.FakeSmsGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

import static com.ledgerpk.TestApi.assertProblem;
import static com.ledgerpk.TestApi.balance;
import static com.ledgerpk.TestApi.me;
import static com.ledgerpk.TestApi.newAdmin;
import static com.ledgerpk.TestApi.newUser;
import static com.ledgerpk.TestApi.send;
import static com.ledgerpk.TestApi.topUp;
import static org.assertj.core.api.Assertions.assertThat;

/** An admin looks at a user's transfers and reverses one. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class AdminTransfersTest {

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
        topUp(http, admin.token(), ali.phone(), 1_000);
    }

    @Test
    void adminSeesAUsersRecentTransfers() {
        send(http, ali.token(), sara.phone(), 400);

        List<AdminTransferRow> rows = http.get().uri("/api/v1/admin/users/{id}/transfers", me(http, ali.token()).userId())
                .header("Authorization", "Bearer " + admin.token())
                .retrieve().body(new ParameterizedTypeReference<>() {});

        assertThat(rows).singleElement().satisfies(row -> {
            assertThat(row.direction()).isEqualTo(TransferDirection.SENT);
            assertThat(row.counterpartyName()).isEqualTo("Sara Ahmed");
            assertThat(row.amount()).isEqualTo(400);
            assertThat(row.reversed()).isFalse();
        });
    }

    @Test
    void adminReversesATransfer() {
        TransferResponse transfer = send(http, ali.token(), sara.phone(), 400);

        ReversalResponse reversal = reverse(admin.token(), transfer.transferId());

        assertThat(reversal.amount()).isEqualTo(400);
        assertThat(balance(http, ali.token())).isEqualTo(1_000);
        assertThat(balance(http, sara.token())).isZero();
        TransferDetails details = http.get().uri("/api/v1/transfers/{id}", transfer.transferId())
                .header("Authorization", "Bearer " + ali.token())
                .retrieve().body(TransferDetails.class);
        assertThat(details.reversedAt()).isNotNull();
    }

    @Test
    void aTransferCanBeReversedOnlyOnce() {
        TransferResponse transfer = send(http, ali.token(), sara.phone(), 400);
        reverse(admin.token(), transfer.transferId());

        assertProblem(409, "ALREADY_REVERSED", () -> reverse(admin.token(), transfer.transferId()));
        assertThat(balance(http, ali.token())).isEqualTo(1_000);
    }

    @Test
    void reversalFailsWhenTheReceiverHasSpentTheMoney() {
        TransferResponse transfer = send(http, ali.token(), sara.phone(), 400);
        send(http, sara.token(), newUser(http, sms, "Zain Ali").phone(), 400);

        assertProblem(422, "INSUFFICIENT_FUNDS", () -> reverse(admin.token(), transfer.transferId()));
        assertThat(balance(http, ali.token())).isEqualTo(600);
    }

    @Test
    void aFrozenWalletCanStillBeCorrected() {
        TransferResponse transfer = send(http, ali.token(), sara.phone(), 400);
        http.post().uri("/api/v1/admin/wallets/freeze")
                .header("Authorization", "Bearer " + admin.token())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new WalletStatusRequest(sara.phone(), "Reported as fraud"))
                .retrieve().toBodilessEntity();

        reverse(admin.token(), transfer.transferId());

        assertThat(balance(http, ali.token())).isEqualTo(1_000);
    }

    @Test
    void onlyAnAdminCanReverse() {
        TransferResponse transfer = send(http, ali.token(), sara.phone(), 400);

        assertProblem(403, "FORBIDDEN", () -> reverse(ali.token(), transfer.transferId()));
    }

    private ReversalResponse reverse(String token, UUID transferId) {
        return http.post().uri("/api/v1/admin/transfers/{id}/reversal", transferId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ReversalRequest("Sent to the wrong number"))
                .retrieve().body(ReversalResponse.class);
    }
}
