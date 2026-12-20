package com.ledgerpk.user;

import java.util.UUID;

/** A code was sent. The client shows the code screen and sends challengeId back with the code. */
public record OtpSentResponse(UUID challengeId, String sentTo, long expiresInSeconds, long resendInSeconds) {
}
