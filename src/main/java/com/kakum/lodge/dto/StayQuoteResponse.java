package com.kakum.lodge.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Whether a stay is available and what it would cost now. Not a hold and not a price guarantee. */
public record StayQuoteResponse(
        Long cabinId,
        LocalDate checkIn,
        LocalDate checkOut,
        @Schema(description = "True when no existing stay shares a night with this one") boolean available,
        List<NightlyRateResponse> nights,
        BigDecimal totalPrice,
        @Schema(description = "First day of the clashing stay; null when available", nullable = true)
        LocalDate takenFrom,
        @Schema(description = "Departure day of the clashing stay; null when available", nullable = true)
        LocalDate takenUntil) {
}
