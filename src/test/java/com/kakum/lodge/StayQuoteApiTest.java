package com.kakum.lodge;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** The quote: same rules as booking, never an error for a taken stay, and never a write. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FixedClockConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class StayQuoteApiTest {

    @Autowired
    private MockMvc mockMvc;

    private ResultActions quote(long cabinId, String checkIn, String checkOut) throws Exception {
        return mockMvc.perform(get("/api/cabins/{cabinId}/quote", cabinId)
                .param("checkIn", checkIn).param("checkOut", checkOut));
    }

    @Test
    void quotesAFreeStayWithItsPrice() throws Exception {
        quote(3, "2027-01-08", "2027-01-11")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.nights.length()").value(3))
                .andExpect(jsonPath("$.totalPrice").value(3600.0))
                .andExpect(jsonPath("$.takenFrom").value(nullValue()))
                .andExpect(jsonPath("$.takenUntil").value(nullValue()));
    }

    @Test
    void reportsATakenStayAsAnAnswerNotAnError() throws Exception {
        // seeded front-desk booking: cabin 2, 2026-12-20 to 2026-12-23, 900.00 a night
        quote(2, "2026-12-21", "2026-12-22")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.totalPrice").value(900.0))
                .andExpect(jsonPath("$.takenFrom").value("2026-12-20"))
                .andExpect(jsonPath("$.takenUntil").value("2026-12-23"));
    }

    @Test
    void theQuotedPriceIsThePriceBooked() throws Exception {
        quote(3, "2027-01-08", "2027-01-11").andExpect(jsonPath("$.totalPrice").value(3600.0));
        mockMvc.perform(post("/api/cabins/3/bookings").header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":5,
                                 "guestName":"Nana Asante","phone":"0277001122"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalPrice").value(3600.0));
    }

    @Test
    void aQuoteHoldsNothing() throws Exception {
        quote(3, "2027-01-08", "2027-01-11").andExpect(status().isOk());
        mockMvc.perform(get("/api/bookings").param("cabinId", "3"))
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/bookings/3/history")).andExpect(status().isNotFound());
    }

    @Test
    void refusesAMissingDateWithFieldLevelDetail() throws Exception {
        mockMvc.perform(get("/api/cabins/3/quote").param("checkIn", "2027-01-08"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Missing required parameter"))
                .andExpect(jsonPath("$.fields.checkOut").value("is required"));
    }

    @Test
    void refusesADateInTheWrongFormat() throws Exception {
        quote(3, "08/01/2027", "2027-01-11")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid request"))
                .andExpect(jsonPath("$.fields.checkIn").value("must be a date in yyyy-MM-dd format"));
    }

    @Test
    void refusesACabinIdThatIsNotANumber() throws Exception {
        mockMvc.perform(get("/api/cabins/abc/quote").param("checkIn", "2027-01-08").param("checkOut", "2027-01-11"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid request"))
                .andExpect(jsonPath("$.fields.cabinId").value("has an invalid value"));
    }

    @Test
    void refusesACheckOutThatIsNotAfterCheckIn() throws Exception {
        quote(3, "2027-01-08", "2027-01-08")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Check-out must be after check-in"));
    }

    @Test
    void refusesACheckInInThePast() throws Exception {
        quote(3, "2026-12-17", "2026-12-19")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Check-in cannot be in the past"));
    }

    @Test
    void refusesAStayLongerThanTheMaximum() throws Exception {
        quote(3, "2027-01-01", "2027-02-01") // 31 nights
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A stay can be at most 30 nights"));
    }

    @Test
    void refusesAnUnknownCabin() throws Exception {
        quote(99, "2027-01-08", "2027-01-11")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Cabin 99 not found"));
    }
}
