package com.ledgerpk.user.internal;

import com.ledgerpk.security.RateLimits;
import com.ledgerpk.shared.PhoneMask;
import com.ledgerpk.shared.TooManyRequestsException;
import com.ledgerpk.user.OtpException;
import com.ledgerpk.user.OtpSentResponse;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * One-time SMS codes. A code has 6 digits, works for 5 minutes, allows 5 wrong guesses and works only once.
 * One request may ask for at most 3 codes, one a minute. Only an HMAC of the code is stored, so a copy of the
 * database does not reveal codes that still work.
 */
@Component
public class OneTimeCodes {

    static final Duration CODE_LIFETIME = Duration.ofMinutes(5);
    static final Duration RESEND_DELAY = Duration.ofSeconds(60);
    static final Duration REQUEST_LIFETIME = Duration.ofMinutes(30);
    static final int MAX_WRONG_ATTEMPTS = 5;
    static final int MAX_SENDS = 3;

    private final OtpChallengeRepository challenges;
    private final EntityManager entityManager;
    private final SmsSender sms;
    private final RateLimits rateLimits;
    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    public OneTimeCodes(OtpChallengeRepository challenges, EntityManager entityManager, SmsSender sms,
                        RateLimits rateLimits, @Value("${ledgerpk.otp.secret}") String secret) {
        this.challenges = challenges;
        this.entityManager = entityManager;
        this.sms = sms;
        this.rateLimits = rateLimits;
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    /** Keeps the new user's details with the code; the user is created only when the code is right. */
    @Transactional
    public OtpSentResponse startSignup(String phone, String fullName, String passwordHash) {
        return send(OtpChallenge.forSignup(phone, fullName, passwordHash, Instant.now()));
    }

    @Transactional
    public OtpSentResponse start(OtpPurpose purpose, UUID userId, String phone) {
        return send(OtpChallenge.forUser(purpose, userId, phone, Instant.now()));
    }

    /** The same answer as start(), but nothing is saved or sent. For a phone with no account. */
    public OtpSentResponse pretend(String phone) {
        rateLimits.checkCodeSend(phone);
        return response(UUID.randomUUID(), phone);
    }

    @Transactional
    public OtpSentResponse resend(UUID challengeId) {
        Instant now = Instant.now();
        OtpChallenge challenge = challenges.findWithLockById(challengeId)
                .filter(c -> c.isOpen(now, REQUEST_LIFETIME) && c.getSends() < MAX_SENDS)
                .orElseThrow(OtpException::startAgain);
        long wait = challenge.secondsUntilResend(now, RESEND_DELAY);
        if (wait > 0) {
            throw new TooManyRequestsException("OTP_RESEND_TOO_SOON", "Please wait before asking for a new code.", wait);
        }
        return send(challenge);
    }

    /** The phone a code went to. Lets a new password be checked before the code is used up. */
    @Transactional(readOnly = true)
    public String phoneOf(UUID challengeId, OtpPurpose purpose) {
        return challenges.findById(challengeId)
                .filter(c -> c.getPurpose() == purpose)
                .map(OtpChallenge::getPhone)
                .orElseThrow(OtpException::wrongCode);
    }

    /**
     * Checks a code. It runs in its own transaction, so a wrong guess is counted even when the caller's
     * transaction rolls back. A right code closes the request, so the same code cannot be used again.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = OtpException.class)
    public OtpChallenge verify(UUID challengeId, OtpPurpose purpose, String code) {
        Instant now = Instant.now();
        OtpChallenge challenge = challenges.findWithLockById(challengeId)
                .filter(c -> c.getPurpose() == purpose)
                .orElseThrow(OtpException::wrongCode);
        if (!challenge.isOpen(now, REQUEST_LIFETIME) || challenge.isCodeExpired(now)) {
            throw OtpException.expired();
        }
        if (challenge.getAttempts() >= MAX_WRONG_ATTEMPTS) {
            throw OtpException.tooManyAttempts();
        }
        if (!matches(challenge, code)) {
            challenge.recordWrongAttempt();
            throw challenge.getAttempts() >= MAX_WRONG_ATTEMPTS ? OtpException.tooManyAttempts() : OtpException.wrongCode();
        }
        challenge.markUsed(now);
        return challenge;
    }

    /** Old requests are of no use, so they are deleted after a day. */
    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.HOURS)
    @Transactional
    public void deleteOldChallenges() {
        challenges.deleteCreatedBefore(Instant.now().minus(Duration.ofDays(1)));
    }

    private OtpSentResponse send(OtpChallenge challenge) {
        rateLimits.checkCodeSend(challenge.getPhone());
        String code = "%06d".formatted(random.nextInt(1_000_000));
        challenge.newCode(hash(challenge.getId(), code), Instant.now(), CODE_LIFETIME);
        if (!entityManager.contains(challenge)) {
            entityManager.persist(challenge);   // a new request; a resent one is saved when the transaction ends
        }
        sms.send(challenge.getPhone(),
                "Your LedgerPK code is " + code + ". It works for 5 minutes. Never share it with anyone.");
        return response(challenge.getId(), challenge.getPhone());
    }

    private static OtpSentResponse response(UUID challengeId, String phone) {
        return new OtpSentResponse(challengeId, PhoneMask.mask(phone), CODE_LIFETIME.toSeconds(), RESEND_DELAY.toSeconds());
    }

    private boolean matches(OtpChallenge challenge, String code) {
        byte[] expected = challenge.getCodeHash().getBytes(StandardCharsets.US_ASCII);
        byte[] actual = hash(challenge.getId(), code).getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(expected, actual);   // takes the same time wherever the first difference is
    }

    private String hash(UUID challengeId, String code) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            byte[] digest = mac.doFinal((challengeId + ":" + code).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is not available", e);
        }
    }
}
