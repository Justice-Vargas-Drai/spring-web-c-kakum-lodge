package com.kakum.lodge.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BookingTest {

    private static final LocalDate IN = LocalDate.of(2027, 1, 8);
    private static final LocalDate OUT = LocalDate.of(2027, 1, 11);

    private final Booking stay = new Booking(1L, 3L, IN, OUT, 2, "Nana Asante", "0277001122");

    @ParameterizedTest(name = "[{0}, {1}) against 8-11 Jan overlaps: {2}")
    @CsvSource({
            "2027-01-05, 2027-01-08, false",  // leaves the day this stay arrives
            "2027-01-11, 2027-01-14, false",  // arrives the day this stay leaves
            "2027-01-05, 2027-01-09, true",   // shares the first night
            "2027-01-10, 2027-01-14, true",   // shares the last night
            "2027-01-09, 2027-01-10, true",   // inside
            "2027-01-01, 2027-01-31, true",   // surrounds
            "2027-01-08, 2027-01-11, true"    // identical
    })
    void overlapsOnlyWhenANightIsShared(LocalDate otherIn, LocalDate otherOut, boolean expected) {
        assertEquals(expected, stay.overlaps(otherIn, otherOut));
    }

    @Test
    void withIdKeepsThePrice() {
        BookingPrice price = BookingPrice.of(List.of(new NightlyRate(IN, new BigDecimal("1200.00"))));
        Booking priced = new Booking(null, 3L, IN, OUT, 2, "Nana Asante", "0277001122", price);

        assertEquals(price, priced.withId(9L).getPrice().orElseThrow());
    }
}
