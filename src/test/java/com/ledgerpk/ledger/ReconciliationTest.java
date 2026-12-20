package com.ledgerpk.ledger;

import com.ledgerpk.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ReconciliationTest {

    @Autowired
    Ledger ledger;

    @Autowired
    Reconciliation reconciliation;

    @Autowired
    JdbcClient jdbc;

    @Test
    void healthyBooksReconcile() {
        UUID ali = newWallet();
        UUID sara = newWallet();
        ledger.post(Posting.transfer(SystemAccounts.CASH, ali, 50_000, "Top-up"));
        ledger.post(Posting.transfer(ali, sara, 20_000, "Transfer"));

        ReconciliationReport report = reconciliation.run();

        assertThat(report.ok()).isTrue();
        assertThat(report.accountsChecked()).isGreaterThanOrEqualTo(3);
    }

    @Test
    void aCounterThatDisagreesWithItsEntriesIsCaught() {
        UUID ali = newWallet();
        ledger.post(Posting.transfer(SystemAccounts.CASH, ali, 50_000, "Top-up"));

        // Simulate a bug like the one in Step 8: the counter says more than the entries can prove.
        jdbc.sql("UPDATE accounts SET posted_credits = posted_credits + 999 WHERE id = ?").param(ali).update();
        try {
            ReconciliationReport report = reconciliation.run();

            assertThat(report.ok()).isFalse();
            assertThat(report.accountMismatches())
                    .filteredOn(mismatch -> mismatch.accountId().equals(ali))
                    .singleElement()
                    .satisfies(mismatch -> assertThat(mismatch.postedCredits() - mismatch.entryCredits()).isEqualTo(999));
        } finally {
            // Undo the damage so other tests share a clean database.
            jdbc.sql("UPDATE accounts SET posted_credits = posted_credits - 999 WHERE id = ?").param(ali).update();
        }
    }

    private UUID newWallet() {
        UUID userId = UUID.randomUUID();
        String phone = "+923" + String.format("%09d", Math.floorMod(userId.getMostSignificantBits(), 1_000_000_000L));
        jdbc.sql("INSERT INTO users (id, phone, full_name, password_hash) VALUES (?, ?, ?, ?)")
                .params(userId, phone, "Test User", "not-a-real-hash")
                .update();
        return ledger.openUserWallet(userId);
    }
}