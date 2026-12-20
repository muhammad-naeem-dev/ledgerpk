package com.ledgerpk.ledger;

import com.ledgerpk.ledger.ReconciliationReport.AccountMismatch;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Checks that the books agree with themselves:
 * 1. every account's counters equal the sum of its entries, and
 * 2. every transaction's debits equal its credits.
 */
@Service
public class Reconciliation {

    private final JdbcClient jdbc;

    public Reconciliation(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // REPEATABLE READ: every query below sees the same moment, even while transfers keep running.
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ReconciliationReport run() {
        int accountsChecked = jdbc.sql("SELECT count(*) FROM accounts").query(Integer.class).single();

        List<AccountMismatch> mismatches = jdbc.sql("""
                        SELECT a.id, a.posted_debits, a.posted_credits,
                               COALESCE(SUM(e.amount) FILTER (WHERE e.direction = 'DEBIT'), 0)  AS entry_debits,
                               COALESCE(SUM(e.amount) FILTER (WHERE e.direction = 'CREDIT'), 0) AS entry_credits
                        FROM accounts a
                        LEFT JOIN ledger_entries e ON e.account_id = a.id
                        GROUP BY a.id, a.posted_debits, a.posted_credits
                        HAVING a.posted_debits  <> COALESCE(SUM(e.amount) FILTER (WHERE e.direction = 'DEBIT'), 0)
                            OR a.posted_credits <> COALESCE(SUM(e.amount) FILTER (WHERE e.direction = 'CREDIT'), 0)
                        """)
                .query((rs, rowNum) -> new AccountMismatch(
                        rs.getObject("id", UUID.class),
                        rs.getLong("posted_debits"),
                        rs.getLong("posted_credits"),
                        rs.getLong("entry_debits"),
                        rs.getLong("entry_credits")))
                .list();

        List<UUID> unbalanced = jdbc.sql("""
                        SELECT transaction_id
                        FROM ledger_entries
                        GROUP BY transaction_id
                        HAVING SUM(CASE WHEN direction = 'DEBIT' THEN amount ELSE -amount END) <> 0
                        """)
                .query((rs, rowNum) -> rs.getObject("transaction_id", UUID.class))
                .list();

        boolean ok = mismatches.isEmpty() && unbalanced.isEmpty();
        return new ReconciliationReport(ok, Instant.now(), accountsChecked, mismatches, unbalanced);
    }
}