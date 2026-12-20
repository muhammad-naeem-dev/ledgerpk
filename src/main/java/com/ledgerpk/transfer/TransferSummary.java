package com.ledgerpk.transfer;

import java.time.Instant;
import java.util.UUID;

/** A transfer for the admin screen. */
public record TransferSummary(UUID transferId, UUID senderUserId, UUID receiverUserId, long amount,
                              TransferStatus status, String failureCode, Instant createdAt, boolean reversed) {
}
