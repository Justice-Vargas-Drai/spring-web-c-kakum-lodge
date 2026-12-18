package com.kakum.lodge.controller;

import com.kakum.lodge.dto.BookingRequest;
import com.kakum.lodge.dto.BookingResponse;
import com.kakum.lodge.service.BookingService;
import com.kakum.lodge.web.GlobalExceptionHandler.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@Tag(name = "Bookings (front desk)", description = "Booking management used by the front desk")
public class BookingController {

    private final BookingService service;

    public BookingController(BookingService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "List bookings", description = "Optionally only those for one cabin.")
    @ApiResponse(responseCode = "200", description = "The bookings, by id")
    public List<BookingResponse> list(@RequestParam(required = false) Long cabinId) {
        return service.list(cabinId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Fetch one booking")
    @ApiResponse(responseCode = "200", description = "The booking")
    @ApiResponse(responseCode = "404", description = "Booking not found",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public BookingResponse get(@PathVariable Long id) { return service.get(id); }

    @PostMapping
    @Operation(summary = "Make a booking (front desk)",
            description = "Does not check for overlapping stays and is not retry-safe. "
                    + "The guest app books through POST /api/cabins/{cabinId}/bookings.")
    @ApiResponse(responseCode = "201", description = "Booking made",
            headers = @Header(name = "Location", description = "Where the new booking can be read",
                    schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "400", description = "Invalid fields (see fields), or check-out not after check-in",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Cabin not found",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody BookingRequest request) {
        BookingResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Change a booking", description = "The previous version is kept in the booking's history.")
    @ApiResponse(responseCode = "200", description = "The changed booking")
    @ApiResponse(responseCode = "400", description = "Invalid fields (see fields), or check-out not after check-in",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Booking or cabin not found",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public BookingResponse update(@PathVariable Long id, @Valid @RequestBody BookingRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancel a booking",
            description = "Removes the booking; its history stays readable at /api/bookings/{id}/history.")
    @ApiResponse(responseCode = "204", description = "Booking cancelled")
    @ApiResponse(responseCode = "404", description = "Booking not found",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
