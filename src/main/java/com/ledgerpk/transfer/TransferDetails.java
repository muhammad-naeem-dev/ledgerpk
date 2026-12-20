package com.ledgerpk.transfer;

import java.time.Instant;
import java.util.UUID;

/** One transfer seen by its sender or receiver. failureCode is set when REJECTED, reversedAt when an admin reversed it. */
public record TransferDetails(UUID transferId, TransferDirection direction, TransferStatus status, long amount,
                              String counterpartyName, String counterpartyPhone, Instant createdAt,
                              String failureCode, Instant reversedAt) {
}
