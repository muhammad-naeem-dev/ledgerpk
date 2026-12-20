package com.ledgerpk.user;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ResendCodeRequest(@NotNull UUID challengeId) {
}
