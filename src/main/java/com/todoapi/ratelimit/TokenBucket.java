package com.todoapi.ratelimit;

final class TokenBucket {

    private static final double NANOS_PER_SECOND = 1_000_000_000d;

    private final double capacity;
    private final double refillPerSecond;
    private double tokens;
    private long lastRefillNanos = System.nanoTime();

    TokenBucket(int capacity, double refillPerSecond) {
        this.capacity = capacity;
        this.refillPerSecond = refillPerSecond;
        this.tokens = capacity;
    }

    // Returns 0 when a token was taken. Otherwise returns the whole seconds until the next token.
    synchronized long tryConsume() {
        long now = System.nanoTime();
        double elapsedSeconds = Math.max(0, now - lastRefillNanos) / NANOS_PER_SECOND;
        tokens = Math.min(capacity, tokens + elapsedSeconds * refillPerSecond);
        lastRefillNanos = now;
        if (tokens >= 1.0) {
            tokens -= 1.0;
            return 0;
        }
        return Math.max(1, (long) Math.ceil((1.0 - tokens) / refillPerSecond));
    }
}
