package com.kakum.lodge.dto;

import com.kakum.lodge.model.BookingChannel;
import com.kakum.lodge.model.BookingEventType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/** One entry in a booking's history. */
public record BookingEventResponse(
        Long eventId,
        BookingEventType type,
        BookingChannel channel,
        Instant occurredAt,
        @Schema(description = "Set only on a guest-app CREATED event; null otherwise", nullable = true)
        String idempotencyKey,
        BookingSnapshotResponse booking) {
}
