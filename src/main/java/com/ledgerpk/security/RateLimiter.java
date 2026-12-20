package com.ledgerpk.security;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

/**
 * At most {@code limit} events per key in each fixed time window, counted in memory.
 * Fine for one app instance; with several instances the counters would live in a shared store such as Redis.
 */
public class RateLimiter {

    private record Window(long startedAt, int count) {
    }

    private final int limit;
    private final long windowMillis;
    private final Clock clock;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    public RateLimiter(int limit, Duration window) {
        this(limit, window, Clock.systemUTC());
    }

    RateLimiter(int limit, Duration window, Clock clock) {
        this.limit = limit;
        this.windowMillis = window.toMillis();
        this.clock = clock;
    }

    /** Counts one event. Returns false when this key has gone over its limit in the current window. */
    public boolean tryAcquire(String key) {
        long now = clock.millis();
        Window window = windows.compute(key, (k, old) ->
                old == null || expired(old, now) ? new Window(now, 1) : new Window(old.startedAt(), old.count() + 1));
        return window.count() <= limit;
    }

    /** True when this key has already used its whole limit in the current window. Counts nothing. */
    public boolean isExhausted(String key) {
        Window window = windows.get(key);
        return window != null && !expired(window, clock.millis()) && window.count() >= limit;
    }

    /** Seconds until this key's window ends (at least 1), for the Retry-After header. */
    public long secondsUntilReset(String key) {
        Window window = windows.get(key);
        if (window == null) {
            return 1;
        }
        long millisLeft = window.startedAt() + windowMillis - clock.millis();
        return Math.max(1, (millisLeft + 999) / 1000);
    }

    public void reset(String key) {
        windows.remove(key);
    }

    /** Forgets finished windows, so memory does not grow with every phone number ever seen. */
    public void removeExpired() {
        long now = clock.millis();
        windows.values().removeIf(window -> expired(window, now));
    }

    private boolean expired(Window window, long now) {
        return now - window.startedAt() >= windowMillis;
    }
}
