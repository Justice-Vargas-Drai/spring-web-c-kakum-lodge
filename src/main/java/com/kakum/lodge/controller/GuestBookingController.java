package com.kakum.lodge.controller;

import com.kakum.lodge.dto.GuestBookingRequest;
import com.kakum.lodge.dto.GuestBookingResponse;
import com.kakum.lodge.service.BookingResult;
import com.kakum.lodge.service.GuestBookingService;
import com.kakum.lodge.web.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/** The guest app's book-a-cabin endpoint. HTTP only: every rule lives in GuestBookingService. */
@RestController
@RequestMapping("/api/cabins/{cabinId}/bookings")
@Tag(name = "Guest bookings", description = "Retry-safe cabin booking for the guest app")
public class GuestBookingController {

    static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    static final String IDEMPOTENT_REPLAYED = "Idempotent-Replayed";

    private final GuestBookingService service;

    public GuestBookingController(GuestBookingService service) { this.service = service; }

    @PostMapping
    @Operation(summary = "Book a cabin",
            description = "Safe to retry: send the same Idempotency-Key with the same body and the original booking "
                    + "is returned again, never a second one. Keys are remembered for 24 hours.")
    @ApiResponse(responseCode = "201", description = "Booking created, or the original booking replayed for a repeated key",
            headers = {
                    @Header(name = "Location", description = "Where the booking can be read: /api/bookings/{id}",
                            schema = @Schema(type = "string")),
                    @Header(name = IDEMPOTENT_REPLAYED, description = "Present, with value true, only on a replay",
                            schema = @Schema(type = "string", allowableValues = "true"))},
            content = @Content(schema = @Schema(implementation = GuestBookingResponse.class)))
    @ApiResponse(responseCode = "400", description = "Invalid fields (see fields), missing or blank Idempotency-Key, "
            + "check-out not after check-in, check-in in the past, a stay longer than the maximum, a body that is "
            + "missing or not valid JSON, or a cabin id that is not a number (see fields)",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Cabin not found",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "The cabin is already booked for an overlapping stay",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "422", description = "This Idempotency-Key was already used with a different request",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<GuestBookingResponse> book(
            @Parameter(description = "The cabin to book", example = "3")
            @PathVariable Long cabinId,
            @Parameter(description = "A unique value per booking attempt, reused unchanged on every retry of it "
                    + "(a UUID is ideal); at most 255 characters", required = true,
                    example = "6f1c2b6e-0d7e-4a55-9a7d-2b1a8c3e5f10")
            @RequestHeader(IDEMPOTENCY_KEY) String idempotencyKey,
            @Valid @RequestBody GuestBookingRequest request) {
        BookingResult result = service.book(cabinId, idempotencyKey, request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/bookings/{id}").buildAndExpand(result.booking().id()).toUri();
        ResponseEntity.BodyBuilder response = ResponseEntity.created(location);
        if (result.replayed()) {
            response.header(IDEMPOTENT_REPLAYED, "true");
        }
        return response.body(result.booking());
    }
}
