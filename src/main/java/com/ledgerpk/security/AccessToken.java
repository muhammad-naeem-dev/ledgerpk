package com.ledgerpk.security;

public record AccessToken(String value, long expiresInSeconds) {
}