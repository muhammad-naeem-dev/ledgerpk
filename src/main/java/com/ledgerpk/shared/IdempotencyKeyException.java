package com.ledgerpk.shared;

import org.springframework.http.HttpStatus;

import java.util.UUID;

/** Problems with the Idempotency-Key header. Used by every endpoint that moves money. */
public class IdempotencyKeyException extends ApiException {

    private IdempotencyKeyException(HttpStatus status, String code, String message) {
        super(status, code, message);
    }

    public static void check(String key) {
        if (key == null || key.isBlank() || key.length() > 64) {
            throw new IdempotencyKeyException(HttpStatus.BAD_REQUEST, "INVALID_IDEMPOTENCY_KEY",
                    "Idempotency-Key header must be 1 to 64 characters");
        }
    }

    /** Transfers need a UUID key, e.g. 3f1c0d9e-6b2a-4c55-9e43-0f6f4c7a2b11. */
    public static UUID parseUuid(String key) {
        try {
            return UUID.fromString(key);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IdempotencyKeyException(HttpStatus.BAD_REQUEST, "INVALID_IDEMPOTENCY_KEY",
                    "Idempotency-Key header must be a UUID");
        }
    }

    public static IdempotencyKeyException reused() {
        return new IdempotencyKeyException(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_REUSED",
                "This Idempotency-Key was already used for a different request");
    }
}