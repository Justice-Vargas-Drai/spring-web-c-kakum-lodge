package com.kakum.lodge.dto;

import java.time.Instant;

/** One entry in a booking's history. */
public record BookingEventResponse(Long eventId, String type, String channel, Instant occurredAt,
                                   String idempotencyKey, BookingSnapshotResponse booking) {
}
