package com.kakum.lodge.service;

import com.kakum.lodge.FixedClockConfig;
import com.kakum.lodge.dto.GuestBookingRequest;
import com.kakum.lodge.exception.BookingConflictException;
import com.kakum.lodge.repository.BookingRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.*;

/** The per-cabin lock: simultaneous requests never produce two bookings for the same nights. */
@SpringBootTest
@Import(FixedClockConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class GuestBookingConcurrencyTest {

    private static final int THREADS = 10;
    private static final GuestBookingRequest REQUEST = new GuestBookingRequest(
            LocalDate.of(2027, 1, 8), LocalDate.of(2027, 1, 11), 2, "Nana Asante", "0277001122");

    @Autowired private GuestBookingService service;
    @Autowired private BookingRepository bookings;

    @Test
    void tenSimultaneousCopiesOfOneRequestCreateOneBooking() throws Exception {
        List<Future<BookingResult>> attempts = runTogether(i -> service.book(3L, "same-key", REQUEST));

        List<BookingResult> results = new ArrayList<>();
        for (Future<BookingResult> attempt : attempts) {
            results.add(attempt.get());
        }
        assertEquals(1, bookings.findByCabinId(3L).size());
        assertEquals(1, results.stream().filter(r -> !r.replayed()).count(), "exactly one creates");
        assertEquals(1, results.stream().map(r -> r.booking().id()).distinct().count(), "all see the same booking");
    }

    @Test
    void tenGuestsRacingForTheSameNightsGetOneBooking() throws Exception {
        List<Future<BookingResult>> attempts = runTogether(i -> service.book(3L, "guest-" + i, REQUEST));

        int created = 0;
        int refused = 0;
        for (Future<BookingResult> attempt : attempts) {
            try {
                attempt.get();
                created++;
            } catch (ExecutionException e) {
                assertInstanceOf(BookingConflictException.class, e.getCause());
                refused++;
            }
        }
        assertEquals(1, created);
        assertEquals(THREADS - 1, refused);
        assertEquals(1, bookings.findByCabinId(3L).size());
    }

    /** Starts every attempt at the same moment, so they really compete for the lock. */
    private List<Future<BookingResult>> runTogether(IntFunction<BookingResult> attempt) throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch startGun = new CountDownLatch(1);
        try {
            List<Future<BookingResult>> futures = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                int attemptNo = i;
                futures.add(pool.submit(() -> {
                    startGun.await();
                    return attempt.apply(attemptNo);
                }));
            }
            startGun.countDown();
            pool.shutdown();
            assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS), "attempts did not finish");
            return futures;
        } finally {
            pool.shutdownNow();
        }
    }
}
