package com.kakum.lodge.controller;

import com.kakum.lodge.dto.BookingEventResponse;
import com.kakum.lodge.service.BookingHistoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Read-only booking history, kept separate so the front desk's BookingController is untouched. */
@RestController
@RequestMapping("/api/bookings")
public class BookingHistoryController {

    private final BookingHistoryService history;

    public BookingHistoryController(BookingHistoryService history) { this.history = history; }

    @GetMapping("/{id}/history")
    public List<BookingEventResponse> history(@PathVariable Long id) {
        return history.describe(id);
    }
}
