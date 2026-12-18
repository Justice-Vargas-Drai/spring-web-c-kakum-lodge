package com.kakum.lodge.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** The rate charged for one night of a stay. */
public record NightlyRate(LocalDate night, BigDecimal rate) {
    public NightlyRate {
        Objects.requireNonNull(night, "night");
        Objects.requireNonNull(rate, "rate");
    }
}
