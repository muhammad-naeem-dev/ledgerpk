package com.ledgerpk.user;

import java.util.UUID;

/** The logged-in user's own profile. Balance is in paisa. Role is USER or ADMIN. */
/** The logged-in user. Balance is in paisa; frozen means no money can go out or come in. */
public record MeResponse(UUID userId, String phone, String fullName, UUID walletId, long balance, String role,
                         boolean frozen) {
}