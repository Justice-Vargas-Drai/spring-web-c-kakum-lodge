package com.kakum.lodge.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/** How long an Idempotency-Key is remembered. */
@ConfigurationProperties(prefix = "kakum.idempotency")
public record IdempotencyProperties(@DefaultValue("PT24H") Duration retention) {
}
