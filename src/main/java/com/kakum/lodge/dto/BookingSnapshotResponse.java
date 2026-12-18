package com.kakum.lodge.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** A booking as it stood at one point in its history. Front-desk bookings have no nights and no total. */
public record BookingSnapshotResponse(Long id, Long cabinId, LocalDate checkIn, LocalDate checkOut,
                                      int guests, String guestName, String phone,
                                      @Schema(description = "Empty for front-desk bookings, which are not priced")
                                      List<NightlyRateResponse> nights,
                                      @Schema(description = "Null for front-desk bookings, which are not priced", nullable = true)
                                      BigDecimal totalPrice) {
}
