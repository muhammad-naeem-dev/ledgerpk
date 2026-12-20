package com.ledgerpk.security;

import com.ledgerpk.shared.TooManyRequestsException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** The limits that stop guessing and abuse (OWASP API2, API4 and API6). */
@Component
public class RateLimits {

    private final RateLimiter loginFailures = new RateLimiter(5, Duration.ofMinutes(15));
    private final RateLimiter transfers = new RateLimiter(30, Duration.ofMinutes(1));
    private final RateLimiter recipientLookups = new RateLimiter(30, Duration.ofMinutes(1));
    private final RateLimiter codeSends = new RateLimiter(5, Duration.ofHours(1));

    /** After 5 wrong passwords for a phone, every login for it waits until the 15-minute window ends. */
    public void checkLoginAllowed(String phone) {
        if (loginFailures.isExhausted(phone)) {
            throw new TooManyRequestsException("LOGIN_LOCKED",
                    "Too many wrong passwords. Try again later.", loginFailures.secondsUntilReset(phone));
        }
    }

    public void recordLoginFailure(String phone) {
        loginFailures.tryAcquire(phone);
    }

    public void clearLoginFailures(String phone) {
        loginFailures.reset(phone);
    }

    /** At most 30 transfers a minute per user. */
    public void checkTransfer(UUID userId) {
        check(transfers, userId.toString());
    }

    /** At most 30 number lookups a minute per user, so nobody can collect the names behind many numbers. */
    public void checkRecipientLookup(UUID userId) {
        check(recipientLookups, userId.toString());
    }

    /** At most 5 SMS codes an hour per phone, so nobody can flood a number with messages or keep guessing codes. */
    public void checkCodeSend(String phone) {
        if (!codeSends.tryAcquire(phone)) {
            throw new TooManyRequestsException("OTP_LIMIT",
                    "Too many codes were sent to this number. Try again later.", codeSends.secondsUntilReset(phone));
        }
    }

    @Scheduled(fixedDelay = 10, timeUnit = TimeUnit.MINUTES)
    public void forgetOldWindows() {
        List.of(loginFailures, transfers, recipientLookups, codeSends).forEach(RateLimiter::removeExpired);
    }

    private static void check(RateLimiter limiter, String key) {
        if (!limiter.tryAcquire(key)) {
            throw new TooManyRequestsException("RATE_LIMITED",
                    "Too many requests. Please wait a moment and try again.", limiter.secondsUntilReset(key));
        }
    }
}
