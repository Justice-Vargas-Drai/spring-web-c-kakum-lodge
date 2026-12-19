package com.kakum.lodge.controller;

import com.kakum.lodge.dto.StayQuoteResponse;
import com.kakum.lodge.service.GuestBookingService;
import com.kakum.lodge.web.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** Availability and price before booking, so the guest app can avoid a 409 instead of discovering it. */
@RestController
@RequestMapping("/api/cabins/{cabinId}/quote")
@Tag(name = "Guest bookings")
public class StayQuoteController {

    private final GuestBookingService service;

    public StayQuoteController(GuestBookingService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "Check availability and price before booking",
            description = "Read-only: holds nothing and guarantees nothing. Uses the same overlap rule and nightly "
                    + "rates as booking. A taken stay is a normal answer (200 with available false), not an error.")
    @ApiResponse(responseCode = "200", description = "The stay's availability and current price")
    @ApiResponse(responseCode = "400", description = "Missing check-in or check-out, a date not in yyyy-MM-dd format, "
            + "or a cabin id that is not a number (see fields); check-out not after check-in, check-in in the past, "
            + "or a stay longer than the maximum",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Cabin not found",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public StayQuoteResponse quote(
            @Parameter(description = "The cabin", example = "3") @PathVariable Long cabinId,
            @Parameter(description = "First night of the stay", example = "2027-01-08")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @Parameter(description = "Departure day", example = "2027-01-11")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {
        return service.quote(cabinId, checkIn, checkOut);
    }
}
