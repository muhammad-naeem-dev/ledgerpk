package com.ledgerpk.admin;

import java.util.UUID;

/** One line of the admin users table. Balance is in paisa. */
public record AdminUserRow(UUID userId, String phone, String fullName, String role,
                           UUID walletId, long balance, boolean frozen) {
}
