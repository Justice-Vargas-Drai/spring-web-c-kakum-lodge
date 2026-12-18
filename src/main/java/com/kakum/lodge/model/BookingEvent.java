package com.kakum.lodge.model;

import java.time.Instant;
import java.util.Objects;

/**
 * One write to a booking, never edited or removed. The snapshot is the booking as it stood
 * after the write (or just before a delete). The idempotency key is set only for guest-app creates.
 */
public record BookingEvent(Long id, Long bookingId, BookingEventType type, BookingChannel channel,
                           Instant occurredAt, Booking snapshot, String idempotencyKey) {

    public BookingEvent {
        Objects.requireNonNull(bookingId, "bookingId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(snapshot, "snapshot");
    }

    public BookingEvent withId(Long newId) {
        return new BookingEvent(newId, bookingId, type, channel, occurredAt, snapshot, idempotencyKey);
    }
}
