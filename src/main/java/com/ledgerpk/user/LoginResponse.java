package com.ledgerpk.user;

public record LoginResponse(String accessToken, String tokenType, long expiresIn) {
}