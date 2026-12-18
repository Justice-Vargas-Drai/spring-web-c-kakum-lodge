package com.kakum.lodge.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ClockConfig {

    /** One clock for the whole app, so tests can swap in a fixed one. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
