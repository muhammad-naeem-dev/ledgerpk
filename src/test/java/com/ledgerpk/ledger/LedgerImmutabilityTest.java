package com.ledgerpk.ledger;

import com.ledgerpk.TestApi.TestUser;
import com.ledgerpk.TestcontainersConfiguration;
import com.ledgerpk.user.internal.FakeSmsGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.RestClient;

import java.util.UUID;

import static com.ledgerpk.TestApi.newAdmin;
import static com.ledgerpk.TestApi.newUser;
import static com.ledgerpk.TestApi.topUp;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The database itself refuses to change or delete ledger rows, whatever the application does. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class LedgerImmutabilityTest {

    @Value("${local.server.port}")
    int port;

    @Autowired
    FakeSmsGateway sms;

    @Autowired
    JdbcClient jdbc;

    long entryId;
    UUID transactionId;

    @BeforeEach
    void postSomething() {
        RestClient http = RestClient.create("http://localhost:" + port);
        TestUser admin = newAdmin(http, sms, jdbc);
        TestUser ali = newUser(http, sms, "Ali Khan");
        topUp(http, admin.token(), ali.phone(), 500);
        entryId = jdbc.sql("SELECT max(id) FROM ledger_entries").query(Long.class).single();
        transactionId = jdbc.sql("SELECT transaction_id FROM ledger_entries WHERE id = ?").param(entryId).query(UUID.class).single();
    }

    @Test
    void anEntryCannotBeChanged() {
        assertThatThrownBy(() -> jdbc.sql("UPDATE ledger_entries SET amount = amount + 1 WHERE id = ?").param(entryId).update())
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("append-only");
        assertThat(jdbc.sql("SELECT amount FROM ledger_entries WHERE id = ?").param(entryId).query(Long.class).single())
                .isEqualTo(500);
    }

    @Test
    void anEntryCannotBeDeleted() {
        assertThatThrownBy(() -> jdbc.sql("DELETE FROM ledger_entries WHERE id = ?").param(entryId).update())
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("append-only");
    }

    @Test
    void aTransactionCannotBeChanged() {
        assertThatThrownBy(() -> jdbc.sql("UPDATE ledger_transactions SET description = 'edited' WHERE id = ?")
                .param(transactionId).update())
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("append-only");
    }
}
