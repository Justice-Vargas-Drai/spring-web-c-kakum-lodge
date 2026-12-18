package com.kakum.lodge.controller;

import com.kakum.lodge.dto.BookingEventResponse;
import com.kakum.lodge.service.BookingHistoryService;
import com.kakum.lodge.web.GlobalExceptionHandler.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Read-only booking history, kept separate so the front desk's BookingController is untouched. */
@RestController
@RequestMapping("/api/bookings")
@Tag(name = "Booking history", description = "Every change ever made to a booking, for settling disputes")
public class BookingHistoryController {

    private final BookingHistoryService history;

    public BookingHistoryController(BookingHistoryService history) { this.history = history; }

    @GetMapping("/{id}/history")
    @Operation(summary = "Read a booking's history",
            description = "Events oldest first: IMPORTED (existed before history began), CREATED, CHANGED, DELETED. "
                    + "Still available after the booking itself was deleted.")
    @ApiResponse(responseCode = "200", description = "The booking's events, oldest first",
            content = @Content(array = @ArraySchema(schema = @Schema(implementation = BookingEventResponse.class))))
    @ApiResponse(responseCode = "404", description = "No booking with this id has ever existed",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public List<BookingEventResponse> history(@PathVariable Long id) {
        return history.describe(id);
    }
}
