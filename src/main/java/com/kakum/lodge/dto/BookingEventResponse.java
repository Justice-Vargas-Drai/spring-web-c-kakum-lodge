package com.kakum.lodge.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/** One entry in a booking's history. */
public record BookingEventResponse(
        Long eventId,
        @Schema(description = "IMPORTED, CREATED, CHANGED or DELETED") String type,
        @Schema(description = "FRONT_DESK, GUEST_APP or SYSTEM") String channel,
        Instant occurredAt,
        @Schema(description = "Set only on a guest-app CREATED event; null otherwise", nullable = true)
        String idempotencyKey,
        BookingSnapshotResponse booking) {
}
