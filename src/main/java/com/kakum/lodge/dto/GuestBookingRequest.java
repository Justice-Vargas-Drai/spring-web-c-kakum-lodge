package com.kakum.lodge.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** What the guest app sends to book a cabin. The cabin comes from the path, so it cannot disagree with the body. */
public record GuestBookingRequest(
        @NotNull LocalDate checkIn,
        @NotNull LocalDate checkOut,
        @Min(1) int guests,
        @NotBlank @Size(max = 100) String guestName,
        @NotBlank @Pattern(regexp = "0[0-9]{9}", message = "must be 10 digits starting with 0") String phone) {
}
