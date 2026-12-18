package com.ledgerpk.user;

import java.util.UUID;

public record SignupResponse(UUID userId, UUID walletId) {
}