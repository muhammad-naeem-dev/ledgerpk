package com.ledgerpk.admin;

import java.util.UUID;

/** Published when an admin top-up has been posted. */
public record TopUpCompleted(UUID topUpId, UUID userId, long amount) {
}