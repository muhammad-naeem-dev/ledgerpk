package com.ledgerpk.admin;

import java.util.UUID;

public record TopUpResponse(UUID topUpId, UUID transactionId, UUID walletId, long amount) {
}