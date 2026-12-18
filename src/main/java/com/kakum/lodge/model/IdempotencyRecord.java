package com.kakum.lodge.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** Remembers which booking an Idempotency-Key created, and when. */
public record IdempotencyRecord(String key, Long bookingId, Instant createdAt) {

    public IdempotencyRecord {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(bookingId, "bookingId");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    /** Expired once the retention window has fully passed. */
    public boolean isExpired(Instant now, Duration retention) {
        return !now.isBefore(createdAt.plus(retention));
    }
}
