package com.kakum.lodge.repository;

import com.kakum.lodge.model.IdempotencyRecord;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class IdempotencyKeyRepository {

    private final Map<String, IdempotencyRecord> records = new ConcurrentHashMap<>();

    public Optional<IdempotencyRecord> findByKey(String key) {
        return Optional.ofNullable(records.get(key));
    }

    public void save(IdempotencyRecord record) {
        records.put(record.key(), record);
    }

    /** Forgets every record whose retention window has passed. */
    public void deleteExpired(Instant now, Duration retention) {
        records.values().removeIf(rec -> rec.isExpired(now, retention));
    }
}
