package com.ledgerpk.notification;

import java.time.Instant;
import java.util.UUID;

public record NotificationItem(UUID id, String message, Instant createdAt) {
}