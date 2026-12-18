package com.kakum.lodge.service.pricing;

import com.kakum.lodge.model.Cabin;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Decides what one night in a cabin costs. Seasonal pricing is a new implementation of this, nothing else. */
public interface NightlyRatePolicy {
    BigDecimal rateFor(Cabin cabin, LocalDate night);
}
