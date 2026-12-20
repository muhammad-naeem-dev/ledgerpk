package com.ledgerpk.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

/** A plain unit test: no Spring, no database, a clock we move by hand. */
class RateLimiterTest {

    @Test
    void allowsUpToTheLimitInOneWindow() {
        RateLimiter limiter = new RateLimiter(3, Duration.ofMinutes(1), new ManualClock());

        assertThat(limiter.tryAcquire("ali")).isTrue();
        assertThat(limiter.tryAcquire("ali")).isTrue();
        assertThat(limiter.tryAcquire("ali")).isTrue();
        assertThat(limiter.tryAcquire("ali")).isFalse();
        assertThat(limiter.tryAcquire("sara")).isTrue();   // every key has its own count
    }

    @Test
    void startsCountingAgainWhenTheWindowEnds() {
        ManualClock clock = new ManualClock();
        RateLimiter limiter = new RateLimiter(1, Duration.ofMinutes(1), clock);
        limiter.tryAcquire("ali");
        assertThat(limiter.isExhausted("ali")).isTrue();
        assertThat(limiter.secondsUntilReset("ali")).isEqualTo(60);

        clock.advance(Duration.ofSeconds(61));

        assertThat(limiter.isExhausted("ali")).isFalse();
        assertThat(limiter.tryAcquire("ali")).isTrue();
    }

    private static final class ManualClock extends Clock {

        private Instant now = Instant.parse("2026-12-20T00:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
