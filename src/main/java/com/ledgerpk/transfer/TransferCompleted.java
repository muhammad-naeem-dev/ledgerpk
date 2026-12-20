package com.ledgerpk.transfer;

import java.util.UUID;

/** Published when money has moved. Other modules react to it after the transfer commits. */
public record TransferCompleted(UUID transferId, UUID senderUserId, UUID receiverUserId, long amount) {
}