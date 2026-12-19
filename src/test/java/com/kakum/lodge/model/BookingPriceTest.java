package com.kakum.lodge.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingPriceTest {

    private static final LocalDate NIGHT = LocalDate.of(2027, 1, 8);

    @Test
    void totalsTheNightsAtTwoDecimalPlaces() {
        BookingPrice price = BookingPrice.of(List.of(
                new NightlyRate(NIGHT, new BigDecimal("650")),
                new NightlyRate(NIGHT.plusDays(1), new BigDecimal("650")),
                new NightlyRate(NIGHT.plusDays(2), new BigDecimal("650"))));

        assertEquals(new BigDecimal("1950.00"), price.total()); // equals() checks the scale too
    }

    @Test
    void roundsTheTotalHalfUp() {
        BookingPrice price = BookingPrice.of(List.of(
                new NightlyRate(NIGHT, new BigDecimal("100.005")),
                new NightlyRate(NIGHT.plusDays(1), new BigDecimal("0"))));

        assertEquals(new BigDecimal("100.01"), price.total());
    }

    @Test
    void theNightsCannotBeChangedAfterPricing() {
        List<NightlyRate> source = new ArrayList<>(List.of(new NightlyRate(NIGHT, new BigDecimal("650.00"))));
        BookingPrice price = BookingPrice.of(source);

        source.add(new NightlyRate(NIGHT.plusDays(1), new BigDecimal("650.00")));

        assertEquals(1, price.nights().size());
        assertThrows(UnsupportedOperationException.class,
                () -> price.nights().add(new NightlyRate(NIGHT, BigDecimal.ONE)));
    }
}
