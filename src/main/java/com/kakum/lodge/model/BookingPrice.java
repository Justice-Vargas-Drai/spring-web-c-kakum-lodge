package com.kakum.lodge.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/** The price locked into a booking when it is made: one rate per night, and their total. */
public record BookingPrice(List<NightlyRate> nights, BigDecimal total) {

    public BookingPrice {
        nights = List.copyOf(nights);
        Objects.requireNonNull(total, "total");
    }

    /** Totals the nights at two decimal places, rounding half up. */
    public static BookingPrice of(List<NightlyRate> nights) {
        BigDecimal total = nights.stream()
                .map(NightlyRate::rate)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        return new BookingPrice(nights, total);
    }
}
