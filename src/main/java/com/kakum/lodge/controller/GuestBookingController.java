package com.kakum.lodge.controller;

import com.kakum.lodge.dto.GuestBookingRequest;
import com.kakum.lodge.dto.GuestBookingResponse;
import com.kakum.lodge.service.BookingResult;
import com.kakum.lodge.service.GuestBookingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/** The guest app's book-a-cabin endpoint. HTTP only: every rule lives in GuestBookingService. */
@RestController
@RequestMapping("/api/cabins/{cabinId}/bookings")
public class GuestBookingController {

    static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    static final String IDEMPOTENT_REPLAYED = "Idempotent-Replayed";

    private final GuestBookingService service;

    public GuestBookingController(GuestBookingService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<GuestBookingResponse> book(@PathVariable Long cabinId,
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
