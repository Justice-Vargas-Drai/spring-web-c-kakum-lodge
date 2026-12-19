package com.kakum.lodge;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** History is never lost: every write is recorded, and it outlives a front-desk delete. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FixedClockConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class BookingHistoryApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void aBookingThatPredatesTheLogStartsWithImported() throws Exception {
        mockMvc.perform(get("/api/bookings/1/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("IMPORTED"))
                .andExpect(jsonPath("$[0].channel").value("SYSTEM"))
                .andExpect(jsonPath("$[0].booking.guestName").value("Efua Sarpong"));
    }

    @Test
    void frontDeskChangesAndDeletesAreKeptAfterTheBookingIsGone() throws Exception {
        mockMvc.perform(put("/api/bookings/2").contentType(MediaType.APPLICATION_JSON).content("""
                {"cabinId":1,"checkIn":"2026-12-27","checkOut":"2026-12-30","guests":2,
                 "guestName":"Kwame Owusu","phone":"0201234567"}
                """)).andExpect(status().isOk());
        mockMvc.perform(delete("/api/bookings/2")).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/bookings/2")).andExpect(status().isNotFound()); // front-desk contract unchanged
        mockMvc.perform(get("/api/bookings/2/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].type").value("IMPORTED"))
                .andExpect(jsonPath("$[1].type").value("CHANGED"))
                .andExpect(jsonPath("$[1].channel").value("FRONT_DESK"))
                .andExpect(jsonPath("$[1].booking.checkOut").value("2026-12-30"))
                .andExpect(jsonPath("$[2].type").value("DELETED"))
                .andExpect(jsonPath("$[2].booking.checkOut").value("2026-12-30"));
    }

    @Test
    void aGuestBookingRecordsItsKeyAndPrice() throws Exception {
        mockMvc.perform(post("/api/cabins/3/bookings").header("Idempotency-Key", "key-1")
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"checkIn":"2027-01-08","checkOut":"2027-01-10","guests":2,
                         "guestName":"Nana Asante","phone":"0277001122"}
                        """)).andExpect(status().isCreated());

        mockMvc.perform(get("/api/bookings/3/history"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("CREATED"))
                .andExpect(jsonPath("$[0].channel").value("GUEST_APP"))
                .andExpect(jsonPath("$[0].idempotencyKey").value("key-1"))
                .andExpect(jsonPath("$[0].booking.totalPrice").value(2400.0));
    }

    @Test
    void refusesHistoryForABookingThatNeverExisted() throws Exception {
        mockMvc.perform(get("/api/bookings/99/history"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Booking 99 not found"));
    }
}
