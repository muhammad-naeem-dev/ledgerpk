package com.ledgerpk.transfer;

import java.util.UUID;

public record ReversalResponse(UUID reversalId, UUID transferId, long amount, UUID transactionId) {
}
