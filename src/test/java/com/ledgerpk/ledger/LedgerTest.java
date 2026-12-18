package com.ledgerpk.ledger;

import com.ledgerpk.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class LedgerTest {

    @Autowired
    Ledger ledger;

    @Autowired
    JdbcClient jdbc;

    @Test
    void topUpAndTransferKeepTheBooksBalanced() {
        UUID ali = newWallet();
        UUID sara = newWallet();

        // Top-up Rs 500 to Ali, then Ali sends Rs 100 to Sara
        assertThat(ledger.post(Posting.transfer(SystemAccounts.CASH, ali, 50_000, "Top-up")))
                .isInstanceOf(PostingResult.Posted.class);
        assertThat(ledger.post(Posting.transfer(ali, sara, 10_000, "Ali to Sara")))
                .isInstanceOf(PostingResult.Posted.class);

        assertThat(ledger.balanceOf(ali)).isEqualTo(40_000);
        assertThat(ledger.balanceOf(sara)).isEqualTo(10_000);
        assertTotalDebitsEqualTotalCredits();
    }

    @Test
    void walletCannotGoBelowZero() {
        UUID ali = newWallet();
        UUID sara = newWallet();

        PostingResult result = ledger.post(Posting.transfer(ali, sara, 1, "From an empty wallet"));

        assertThat(result).isEqualTo(new PostingResult.Rejected(PostingResult.Reason.INSUFFICIENT_FUNDS));
        assertThat(ledger.balanceOf(ali)).isZero();
        assertThat(ledger.balanceOf(sara)).isZero();
    }

    @Test
    void unknownAccountIsRejected() {
        UUID ali = newWallet();

        PostingResult result = ledger.post(Posting.transfer(ali, UUID.randomUUID(), 1, "To nobody"));

        assertThat(result).isEqualTo(new PostingResult.Rejected(PostingResult.Reason.ACCOUNT_NOT_FOUND));
    }

    @Test
    void unbalancedPostingCannotBeCreated() {
        UUID ali = UUID.randomUUID();
        UUID sara = UUID.randomUUID();

        assertThatThrownBy(() -> new Posting("Broken", List.of(
                new Posting.Line(ali, Direction.DEBIT, 100),
                new Posting.Line(sara, Direction.CREDIT, 99))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private UUID newWallet() {
        UUID userId = UUID.randomUUID();
        String phone = "+923" + String.format("%09d", Math.floorMod(userId.getMostSignificantBits(), 1_000_000_000L));
        jdbc.sql("INSERT INTO users (id, phone, full_name, password_hash) VALUES (?, ?, ?, ?)")
                .params(userId, phone, "Test User", "not-a-real-hash")
                .update();
        return ledger.openUserWallet(userId);
    }

    private void assertTotalDebitsEqualTotalCredits() {
        long debits = jdbc.sql("SELECT COALESCE(SUM(amount), 0) FROM ledger_entries WHERE direction = 'DEBIT'")
                .query(Long.class).single();
        long credits = jdbc.sql("SELECT COALESCE(SUM(amount), 0) FROM ledger_entries WHERE direction = 'CREDIT'")
                .query(Long.class).single();
        assertThat(debits).isEqualTo(credits);
    }
}