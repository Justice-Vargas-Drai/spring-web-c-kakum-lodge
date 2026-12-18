package com.kakum.lodge.service;

import com.kakum.lodge.dto.GuestBookingResponse;

/** A guest booking, and whether it was replayed for a repeated Idempotency-Key rather than newly created. */
public record BookingResult(GuestBookingResponse booking, boolean replayed) {
}
