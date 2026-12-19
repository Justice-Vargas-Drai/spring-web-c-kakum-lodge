package com.kakum.lodge;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

/** Pins "now" to 18 Dec 2026, so date rules give the same answer whatever day the tests run. */
@TestConfiguration
public class FixedClockConfig {

    static final Instant NOW = Instant.parse("2026-12-18T09:00:00Z");

    @Bean
    @Primary
    Clock fixedClock() {
        return Clock.fixed(NOW, ZoneOffset.UTC);
    }
}
