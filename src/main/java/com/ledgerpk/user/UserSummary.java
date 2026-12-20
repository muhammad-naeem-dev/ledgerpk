package com.ledgerpk.user;

import java.util.UUID;

public record UserSummary(UUID userId, String phone, String fullName, String role) {
}
