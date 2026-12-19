package com.kakum.lodge.model;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdempotencyRecordTest {

    private static final Instant CREATED = Instant.parse("2026-12-18T09:00:00Z");
    private static final Duration DAY = Duration.ofHours(24);

    private final IdempotencyRecord record = new IdempotencyRecord("key-1", 3L, CREATED);

    @Test
    void stillValidOneSecondBeforeTheWindowCloses() {
        assertFalse(record.isExpired(CREATED.plus(DAY).minusSeconds(1), DAY));
    }

    @Test
    void expiredTheMomentTheWindowCloses() {
        assertTrue(record.isExpired(CREATED.plus(DAY), DAY));
    }
}
