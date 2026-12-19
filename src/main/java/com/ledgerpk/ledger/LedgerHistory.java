package com.ledgerpk.ledger;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Read-only queries over the ledger for history screens. Plain SQL: no entities, no locks. */
@Service
public class LedgerHistory {

    private final JdbcClient jdbc;

    public LedgerHistory(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Entries of one account, newest first, older than the cursor (an entry id). */
    public List<LedgerEntryView> entriesOf(UUID accountId, Long beforeEntryId, int limit) {
        return jdbc.sql("""
                        SELECT e.id, e.transaction_id, e.direction, e.amount, t.description, e.created_at,
                               cp.user_id AS counterparty_user_id
                        FROM ledger_entries e
                        JOIN ledger_transactions t ON t.id = e.transaction_id
                        LEFT JOIN LATERAL (
                            SELECT a.user_id
                            FROM ledger_entries o
                            JOIN accounts a ON a.id = o.account_id
                            WHERE o.transaction_id = e.transaction_id AND o.account_id <> e.account_id
                            LIMIT 1
                        ) cp ON true
                        WHERE e.account_id = :accountId AND e.id < :before
                        ORDER BY e.id DESC
                        LIMIT :limit
                        """)
                .param("accountId", accountId)
                .param("before", beforeEntryId != null ? beforeEntryId : Long.MAX_VALUE)
                .param("limit", limit)
                .query((rs, rowNum) -> new LedgerEntryView(
                        rs.getLong("id"),
                        rs.getObject("transaction_id", UUID.class),
                        Direction.valueOf(rs.getString("direction")),
                        rs.getLong("amount"),
                        rs.getString("description"),
                        rs.getObject("counterparty_user_id", UUID.class),
                        rs.getObject("created_at", OffsetDateTime.class).toInstant()))
                .list();
    }
}