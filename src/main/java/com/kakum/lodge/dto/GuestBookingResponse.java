package com.kakum.lodge.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** A guest-app booking with the price that was locked in when it was made. */
public record GuestBookingResponse(Long id, Long cabinId, LocalDate checkIn, LocalDate checkOut,
                                   int guests, String guestName, String phone,
                                   List<NightlyRateResponse> nights, BigDecimal totalPrice,
                                   Instant createdAt) {
}
