package com.ledgerpk.transfer;

import java.util.UUID;

/** transactionId is set when POSTED; failureCode is set when REJECTED. */
public record TransferResponse(UUID transferId, TransferStatus status, long amount,
                               UUID transactionId, String failureCode) {
}