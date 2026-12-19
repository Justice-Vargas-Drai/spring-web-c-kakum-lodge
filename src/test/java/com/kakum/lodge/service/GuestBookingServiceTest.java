package com.kakum.lodge.service;

import com.kakum.lodge.config.IdempotencyProperties;
import com.kakum.lodge.dto.GuestBookingRequest;
import com.kakum.lodge.exception.BookingConflictException;
import com.kakum.lodge.model.*;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.repository.CabinRepository;
import com.kakum.lodge.repository.IdempotencyKeyRepository;
import com.kakum.lodge.service.pricing.FlatNightlyRatePolicy;
import com.kakum.lodge.config.BookingProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/** The service's guarantees about writes, checked against its collaborators. */
@ExtendWith(MockitoExtension.class)
class GuestBookingServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-18T09:00:00Z");
    private static final LocalDate IN = LocalDate.of(2027, 1, 8);
    private static final LocalDate OUT = LocalDate.of(2027, 1, 9);
    private static final GuestBookingRequest REQUEST =
            new GuestBookingRequest(IN, OUT, 2, "Nana Asante", "0277001122");
    private static final Cabin CABIN = new Cabin(3L, "Forest Family", 6, new BigDecimal("1200.00"));

    @Mock private BookingRepository bookings;
    @Mock private CabinRepository cabins;
    @Mock private IdempotencyKeyRepository keys;
    @Mock private BookingHistoryService history;

    private GuestBookingService service;

    @BeforeEach
    void setUp() {
        service = new GuestBookingService(bookings, cabins, keys, history, new FlatNightlyRatePolicy(),
                new IdempotencyProperties(Duration.ofHours(24)), new BookingProperties(30),
                Clock.fixed(NOW, ZoneOffset.UTC));
        when(cabins.existsById(3L)).thenReturn(true);
    }

    @Test
    void aReplayWritesNothing() {
        Booking original = new Booking(7L, 3L, IN, OUT, 2, "Nana Asante", "0277001122",
                BookingPrice.of(List.of(new NightlyRate(IN, new BigDecimal("1200.00")))));
        when(keys.findByKey("key-1")).thenReturn(Optional.of(new IdempotencyRecord("key-1", 7L, NOW)));
        when(history.creationOf(7L)).thenReturn(new BookingEvent(1L, 7L, BookingEventType.CREATED,
                BookingChannel.GUEST_APP, NOW, original, "key-1"));

        BookingResult result = service.book(3L, "key-1", REQUEST);

        assertTrue(result.replayed());
        assertEquals(7L, result.booking().id());
        verify(bookings, never()).save(any());
        verify(history, never()).record(any(), any(), any(), any());
        verify(keys, never()).save(any());
    }

    @Test
    void anExpiredKeyIsTreatedAsANewRequest() {
        when(keys.findByKey("key-1"))
                .thenReturn(Optional.of(new IdempotencyRecord("key-1", 7L, NOW.minus(Duration.ofHours(25)))));
        when(cabins.findById(3L)).thenReturn(Optional.of(CABIN));
        when(bookings.findByCabinId(3L)).thenReturn(List.of());
        when(bookings.save(any())).thenAnswer(call -> call.<Booking>getArgument(0).withId(8L));
        when(history.record(any(), any(), any(), any())).thenAnswer(call -> new BookingEvent(2L,
                call.<Booking>getArgument(2).getId(), call.getArgument(0), call.getArgument(1), NOW,
                call.getArgument(2), call.getArgument(3)));

        BookingResult result = service.book(3L, "key-1", REQUEST);

        assertFalse(result.replayed());
        assertEquals(8L, result.booking().id());
        verify(history, never()).creationOf(anyLong());
        verify(keys).save(new IdempotencyRecord("key-1", 8L, NOW));
        verify(keys).deleteExpired(NOW, Duration.ofHours(24));
    }

    @Test
    void aConflictWritesNothing() {
        when(keys.findByKey("key-1")).thenReturn(Optional.empty());
        when(cabins.findById(3L)).thenReturn(Optional.of(CABIN));
        when(bookings.findByCabinId(3L)).thenReturn(List.of(
                new Booking(1L, 3L, IN, OUT.plusDays(2), 4, "Kofi Mensah", "0244000111")));

        BookingConflictException ex = assertThrows(BookingConflictException.class,
                () -> service.book(3L, "key-1", REQUEST));

        assertEquals("Cabin 3 is already booked from 2027-01-08 to 2027-01-11", ex.getMessage());
        verify(bookings, never()).save(any());
        verify(keys, never()).save(any());
    }
}
