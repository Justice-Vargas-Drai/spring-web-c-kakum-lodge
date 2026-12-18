package com.kakum.lodge.service;

import com.kakum.lodge.config.IdempotencyProperties;
import com.kakum.lodge.dto.GuestBookingRequest;
import com.kakum.lodge.dto.GuestBookingResponse;
import com.kakum.lodge.dto.NightlyRateResponse;
import com.kakum.lodge.exception.BadRequestException;
import com.kakum.lodge.exception.BookingConflictException;
import com.kakum.lodge.exception.IdempotencyKeyReusedException;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.BookingChannel;
import com.kakum.lodge.model.BookingEvent;
import com.kakum.lodge.model.BookingEventType;
import com.kakum.lodge.model.BookingPrice;
import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.model.IdempotencyRecord;
import com.kakum.lodge.model.NightlyRate;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.repository.CabinRepository;
import com.kakum.lodge.repository.IdempotencyKeyRepository;
import com.kakum.lodge.service.pricing.NightlyRatePolicy;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Books a cabin for the guest app: safe to retry, refuses overlapping stays, locks in the price,
 * and records the creation in the booking history.
 */
@Service
public class GuestBookingService {

    private static final int MAX_KEY_LENGTH = 255;

    private final BookingRepository bookings;
    private final CabinRepository cabins;
    private final IdempotencyKeyRepository keys;
    private final BookingHistoryService history;
    private final NightlyRatePolicy ratePolicy;
    private final IdempotencyProperties idempotency;
    private final Clock clock;
    private static final Logger log = LoggerFactory.getLogger(GuestBookingService.class);

    /** One lock per existing cabin: bookings for different cabins never wait on each other. */
    private final ConcurrentMap<Long, Object> cabinLocks = new ConcurrentHashMap<>();

    public GuestBookingService(BookingRepository bookings, CabinRepository cabins, IdempotencyKeyRepository keys,
                               BookingHistoryService history, NightlyRatePolicy ratePolicy,
                               IdempotencyProperties idempotency, Clock clock) {
        this.bookings = bookings;
        this.cabins = cabins;
        this.keys = keys;
        this.history = history;
        this.ratePolicy = ratePolicy;
        this.idempotency = idempotency;
        this.clock = clock;
    }

    public BookingResult book(Long cabinId, String idempotencyKey, GuestBookingRequest request) {
        requireUsableKey(idempotencyKey);
        if (!cabins.existsById(cabinId)) {
            throw cabinNotFound(cabinId);
        }
        synchronized (cabinLocks.computeIfAbsent(cabinId, id -> new Object())) {
            Optional<BookingResult> replay = replayIfSeen(cabinId, idempotencyKey, request);
            if (replay.isPresent()) {
                return replay.get();
            }
            Cabin cabin = cabins.findById(cabinId).orElseThrow(() -> cabinNotFound(cabinId));
            checkDates(request);
            refuseOverlap(cabinId, request.checkIn(), request.checkOut());

            Booking saved = bookings.save(new Booking(null, cabinId, request.checkIn(), request.checkOut(),
                    request.guests(), request.guestName(), request.phone(),
                    priceStay(cabin, request.checkIn(), request.checkOut())));
            BookingEvent created = history.record(BookingEventType.CREATED, BookingChannel.GUEST_APP,
                    saved, idempotencyKey);
            keys.save(new IdempotencyRecord(idempotencyKey, saved.getId(), created.occurredAt()));
//            private static final Logger log = LoggerFactory.getLogger(GuestBookingService.class);
            log.info("Guest booking {} created for cabin {} ({} to {})",
                    saved.getId(), cabinId, request.checkIn(), request.checkOut());
            return new BookingResult(toResponse(created), false);
        }
    }

    private void requireUsableKey(String key) {
        if (key == null || key.isBlank()) {
            throw new BadRequestException("Idempotency-Key header must not be blank");
        }
        if (key.length() > MAX_KEY_LENGTH) {
            throw new BadRequestException("Idempotency-Key header must be at most " + MAX_KEY_LENGTH + " characters");
        }
    }

    /** Same key and same request: the original booking. Same key, different request: refused. */
    private Optional<BookingResult> replayIfSeen(Long cabinId, String key, GuestBookingRequest request) {
        Optional<IdempotencyRecord> seen = keys.findByKey(key)
                .filter(rec -> !rec.isExpired(clock.instant(), idempotency.retention()));
        if (seen.isEmpty()) {
            return Optional.empty();
        }
        BookingEvent created = history.creationOf(seen.get().bookingId());
        Booking original = created.snapshot();
        if (!original.getCabinId().equals(cabinId) || !asRequest(original).equals(request)) {
            throw new IdempotencyKeyReusedException(key);
        }
        log.info("Replayed guest booking {} for a repeated Idempotency-Key", original.getId());
        return Optional.of(new BookingResult(toResponse(created), true));
    }

    private void checkDates(GuestBookingRequest request) {
        if (!request.checkOut().isAfter(request.checkIn())) {
            throw new BadRequestException("Check-out must be after check-in");
        }
        if (request.checkIn().isBefore(LocalDate.now(clock))) {
            throw new BadRequestException("Check-in cannot be in the past");
        }
    }

    /** Counts every booking for the cabin, front-desk ones included. */
    private void refuseOverlap(Long cabinId, LocalDate checkIn, LocalDate checkOut) {
        bookings.findByCabinId(cabinId).stream()
                .filter(existing -> existing.overlaps(checkIn, checkOut))
                .findFirst()
                .ifPresent(existing -> {
                    log.info("Refused guest booking for cabin {}: overlaps booking {}", cabinId, existing.getId());
                    throw new BookingConflictException(cabinId, existing.getCheckIn(), existing.getCheckOut());
                });
    }

    /** One rate per night, from check-in up to (not including) check-out. */
    private BookingPrice priceStay(Cabin cabin, LocalDate checkIn, LocalDate checkOut) {
        List<NightlyRate> nights = checkIn.datesUntil(checkOut)
                .map(night -> new NightlyRate(night, ratePolicy.rateFor(cabin, night)))
                .toList();
        return BookingPrice.of(nights);
    }

    private static GuestBookingRequest asRequest(Booking b) {
        return new GuestBookingRequest(b.getCheckIn(), b.getCheckOut(), b.getGuests(), b.getGuestName(), b.getPhone());
    }

    /** Built from the CREATED event, so a replay is identical to the first response. */
    private static GuestBookingResponse toResponse(BookingEvent created) {
        Booking b = created.snapshot();
        BookingPrice price = b.getPrice().orElseThrow(
                () -> new IllegalStateException("Guest booking " + b.getId() + " has no stored price"));
        List<NightlyRateResponse> nights = price.nights().stream()
                .map(n -> new NightlyRateResponse(n.night(), n.rate()))
                .toList();
        return new GuestBookingResponse(b.getId(), b.getCabinId(), b.getCheckIn(), b.getCheckOut(),
                b.getGuests(), b.getGuestName(), b.getPhone(), nights, price.total(), created.occurredAt());
    }

    private static NotFoundException cabinNotFound(Long cabinId) {
        return new NotFoundException("Cabin " + cabinId + " not found");
    }
}
