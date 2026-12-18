package com.kakum.lodge.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** What the guest app sends to book a cabin. The cabin comes from the path, so it cannot disagree with the body. */
public record GuestBookingRequest(
        @Schema(example = "2027-01-08", description = "First night of the stay; today or later")
        @NotNull LocalDate checkIn,
        @Schema(example = "2027-01-11", description = "Departure day; the stay's last night is the day before")
        @NotNull LocalDate checkOut,
        @Schema(example = "5", requiredMode = Schema.RequiredMode.REQUIRED)
        @Min(1) int guests,
        @Schema(example = "Nana Asante")
        @NotBlank @Size(min = 1, max = 100) String guestName,
        @Schema(example = "0277001122")
        @NotBlank @Pattern(regexp = "0[0-9]{9}", message = "must be 10 digits starting with 0") String phone) {
}
