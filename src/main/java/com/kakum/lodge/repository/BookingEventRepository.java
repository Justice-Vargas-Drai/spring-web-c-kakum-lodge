package com.kakum.lodge.repository;

import com.kakum.lodge.model.BookingEvent;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/** Append-only store of booking events. There is deliberately no update or delete. */
@Repository
public class BookingEventRepository {

    private final Map<Long, List<BookingEvent>> eventsByBooking = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public BookingEvent append(BookingEvent event) {
        BookingEvent saved = event.withId(sequence.incrementAndGet());
        eventsByBooking.computeIfAbsent(saved.bookingId(), id -> new CopyOnWriteArrayList<>()).add(saved);
        return saved;
    }

    /** Events for one booking, oldest first; empty if none were ever recorded. */
    public List<BookingEvent> findByBookingId(Long bookingId) {
        return List.copyOf(eventsByBooking.getOrDefault(bookingId, List.of()));
    }
}
