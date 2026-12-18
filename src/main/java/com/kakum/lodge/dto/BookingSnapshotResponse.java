package com.kakum.lodge.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** A booking as it stood at one point in its history. Front-desk bookings have no nights and no total. */
public record BookingSnapshotResponse(Long id, Long cabinId, LocalDate checkIn, LocalDate checkOut,
                                      int guests, String guestName, String phone,
                                      List<NightlyRateResponse> nights, BigDecimal totalPrice) {
}
