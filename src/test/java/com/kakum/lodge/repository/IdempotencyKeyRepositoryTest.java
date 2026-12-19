package com.kakum.lodge.repository;

import com.kakum.lodge.model.IdempotencyRecord;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertTrue;

class IdempotencyKeyRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-12-18T09:00:00Z");
    private static final Duration DAY = Duration.ofHours(24);

    private final IdempotencyKeyRepository keys = new IdempotencyKeyRepository();

    @Test
    void deleteExpiredForgetsOnlyRecordsPastTheirWindow() {
        keys.save(new IdempotencyRecord("old", 1L, NOW.minus(DAY)));
        keys.save(new IdempotencyRecord("fresh", 2L, NOW.minusSeconds(60)));

        keys.deleteExpired(NOW, DAY);

        assertTrue(keys.findByKey("old").isEmpty());
        assertTrue(keys.findByKey("fresh").isPresent());
    }
}
