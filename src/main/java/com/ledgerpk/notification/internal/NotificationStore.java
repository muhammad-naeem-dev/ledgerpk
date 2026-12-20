package com.ledgerpk.notification.internal;

import com.ledgerpk.notification.NotificationItem;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public class NotificationStore {

    private final JdbcClient jdbc;

    public NotificationStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Safe to call twice for the same event: the second insert does nothing. */
    public void add(UUID userId, UUID sourceId, String message) {
        jdbc.sql("""
                        INSERT INTO notifications (id, user_id, source_id, message)
                        VALUES (?, ?, ?, ?)
                        ON CONFLICT (user_id, source_id) DO NOTHING
                        """)
                .params(UUID.randomUUID(), userId, sourceId, message)
                .update();
    }

    public List<NotificationItem> latestFor(UUID userId, int limit) {
        return jdbc.sql("""
                        SELECT id, message, created_at
                        FROM notifications
                        WHERE user_id = ?
                        ORDER BY created_at DESC
                        LIMIT ?
                        """)
                .params(userId, limit)
                .query((rs, rowNum) -> new NotificationItem(
                        rs.getObject("id", UUID.class),
                        rs.getString("message"),
                        rs.getObject("created_at", OffsetDateTime.class).toInstant()))
                .list();
    }
}