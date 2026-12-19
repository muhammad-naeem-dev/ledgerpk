package com.ledgerpk.shared;

import org.springframework.http.HttpStatus;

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

    public static IdempotencyKeyException reused() {
        return new IdempotencyKeyException(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_REUSED",
                "This Idempotency-Key was already used for a different request");
    }
}