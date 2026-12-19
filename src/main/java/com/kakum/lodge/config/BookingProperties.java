package com.kakum.lodge.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Business limits on a stay. */
@ConfigurationProperties(prefix = "kakum.booking")
public record BookingProperties(@DefaultValue("30") int maxNights) {
}
