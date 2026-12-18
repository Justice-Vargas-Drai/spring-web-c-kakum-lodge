package com.kakum.lodge.service;

import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.BookingChannel;
import com.kakum.lodge.model.BookingEvent;
import com.kakum.lodge.model.BookingEventType;
import com.kakum.lodge.repository.BookingEventRepository;
import com.kakum.lodge.repository.BookingRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;

/** Records every booking write in the append-only log, and reads a booking's history back. */
@Service
public class BookingHistoryService {

    private final BookingEventRepository events;
    private final BookingRepository bookings;
    private final Clock clock;

    public BookingHistoryService(BookingEventRepository events, BookingRepository bookings, Clock clock) {
        this.events = events;
        this.bookings = bookings;
        this.clock = clock;
    }

    /** Bookings that existed before the log started get one IMPORTED event, so their history starts somewhere true. */
    @EventListener(ApplicationReadyEvent.class)
    public void importExistingBookings() {
        bookings.findAll().stream()
                .filter(b -> events.findByBookingId(b.getId()).isEmpty())
                .forEach(b -> record(BookingEventType.IMPORTED, BookingChannel.SYSTEM, b, null));
    }

    public BookingEvent record(BookingEventType type, BookingChannel channel, Booking snapshot, String idempotencyKey) {
        return events.append(new BookingEvent(null, snapshot.getId(), type, channel,
                clock.instant(), snapshot, idempotencyKey));
    }

    /** Oldest first. A booking that was deleted still has its history; one that never existed does not. */
    public List<BookingEvent> historyOf(Long bookingId) {
        List<BookingEvent> history = events.findByBookingId(bookingId);
        if (history.isEmpty()) {
            throw new NotFoundException("Booking " + bookingId + " not found");
        }
        return history;
    }
    /** The event that created a guest-app booking: the source of every replayed response. */
    public BookingEvent creationOf(Long bookingId) {
        return events.findByBookingId(bookingId).stream()
                .filter(e -> e.type() == BookingEventType.CREATED)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No CREATED event for booking " + bookingId));
    }
}
