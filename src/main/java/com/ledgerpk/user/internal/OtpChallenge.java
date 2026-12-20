package com.ledgerpk.user.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** One request for a code, such as one login. A new code for the same request replaces the old one. */
@Entity
@Table(name = "otp_challenges")
public class OtpChallenge {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    private OtpPurpose purpose;

    private String phone;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "pending_full_name")
    private String pendingFullName;

    @Column(name = "pending_password_hash")
    private String pendingPasswordHash;

    @Column(name = "code_hash")
    @JdbcTypeCode(SqlTypes.CHAR)   // the column is CHAR(64), not VARCHAR
    private String codeHash;

    private int attempts;

    private int sends;

    @Column(name = "last_sent_at")
    private Instant lastSentAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "created_at")
    private Instant createdAt;

    protected OtpChallenge() {
        // for JPA
    }

    static OtpChallenge forSignup(String phone, String fullName, String passwordHash, Instant now) {
        OtpChallenge challenge = create(OtpPurpose.SIGNUP, phone, now);
        challenge.pendingFullName = fullName;
        challenge.pendingPasswordHash = passwordHash;
        return challenge;
    }

    static OtpChallenge forUser(OtpPurpose purpose, UUID userId, String phone, Instant now) {
        OtpChallenge challenge = create(purpose, phone, now);
        challenge.userId = userId;
        return challenge;
    }

    private static OtpChallenge create(OtpPurpose purpose, String phone, Instant now) {
        OtpChallenge challenge = new OtpChallenge();
        challenge.id = UUID.randomUUID();
        challenge.purpose = purpose;
        challenge.phone = phone;
        challenge.createdAt = now;
        return challenge;
    }

    /** A new code: the old one stops working and the wrong-guess count starts again. */
    void newCode(String codeHash, Instant now, Duration lifetime) {
        this.codeHash = codeHash;
        this.attempts = 0;
        this.sends++;
        this.lastSentAt = now;
        this.expiresAt = now.plus(lifetime);
    }

    /** Not used yet, and not older than the whole request may last. */
    boolean isOpen(Instant now, Duration maxAge) {
        return usedAt == null && now.isBefore(createdAt.plus(maxAge));
    }

    boolean isCodeExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    long secondsUntilResend(Instant now, Duration delay) {
        long millis = Duration.between(now, lastSentAt.plus(delay)).toMillis();
        return Math.max(0, (millis + 999) / 1000);   // round up, so "0 seconds" really means now
    }

    void recordWrongAttempt() {
        attempts++;
    }

    void markUsed(Instant now) {
        usedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public OtpPurpose getPurpose() {
        return purpose;
    }

    public String getPhone() {
        return phone;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getPendingFullName() {
        return pendingFullName;
    }

    public String getPendingPasswordHash() {
        return pendingPasswordHash;
    }

    String getCodeHash() {
        return codeHash;
    }

    int getAttempts() {
        return attempts;
    }

    int getSends() {
        return sends;
    }
}
