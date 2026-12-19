package com.kakum.lodge.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** Business limits on a stay. A non-positive maximum stops the app from starting. */
@Validated
@ConfigurationProperties(prefix = "kakum.booking")
public record BookingProperties(@DefaultValue("30") @Positive int maxNights) {
}
