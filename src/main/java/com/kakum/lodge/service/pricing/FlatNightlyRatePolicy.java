package com.kakum.lodge.service.pricing;

import com.kakum.lodge.model.Cabin;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Today's rule: every night costs the cabin's nightly rate, whatever the date. */
@Component
public class FlatNightlyRatePolicy implements NightlyRatePolicy {

    @Override
    public BigDecimal rateFor(Cabin cabin, LocalDate night) {
        return cabin.getNightlyRate();
    }
}
