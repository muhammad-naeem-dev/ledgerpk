package com.ledgerpk.user;

import java.time.Instant;
import java.util.UUID;

/** One line of the passbook. type is IN or OUT. Amount is in paisa. */
public record HistoryItem(long entryId, UUID transactionId, String type, long amount, String description,
                          String counterpartyName, String counterpartyPhone, Instant createdAt) {
}