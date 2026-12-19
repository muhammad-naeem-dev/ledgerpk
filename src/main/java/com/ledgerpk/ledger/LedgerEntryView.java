package com.ledgerpk.ledger;

import java.time.Instant;
import java.util.UUID;

/** One ledger entry, read-only. counterpartyUserId is null when the other side is a system account. */
public record LedgerEntryView(long entryId, UUID transactionId, Direction direction, long amount,
                              String description, UUID counterpartyUserId, Instant createdAt) {
}