package com.ledgerpk.transfer;

import java.util.UUID;

/** Published when an admin moves the money of a transfer back to its sender. */
public record TransferReversed(UUID reversalId, UUID transferId, UUID senderUserId, UUID receiverUserId, long amount) {
}
