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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.endsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** The guest app's booking contract: every status code, and what a retry does. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FixedClockConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class GuestBookingApiTest {

    private static final String KEY = "Idempotency-Key";
    private static final String BODY = """
            {"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":5,
             "guestName":"Nana Asante","phone":"0277001122"}
            """;

    @Autowired
    private MockMvc mockMvc;

    private ResultActions book(long cabinId, String key, String body) throws Exception {
        MockHttpServletRequestBuilder request = post("/api/cabins/{cabinId}/bookings", cabinId)
                .contentType(MediaType.APPLICATION_JSON).content(body);
        if (key != null) {
            request.header(KEY, key);
        }
        return mockMvc.perform(request);
    }

    private void expectBookingsForCabin(long cabinId, int count) throws Exception {
        mockMvc.perform(get("/api/bookings").param("cabinId", String.valueOf(cabinId)))
                .andExpect(jsonPath("$.length()").value(count));
    }

    // ---- happy path -------------------------------------------------------------------------

    @Test
    void booksACabinAndLocksInThePrice() throws Exception {
        book(3, "key-1", BODY)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/bookings/3")))
                .andExpect(header().doesNotExist("Idempotent-Replayed"))
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.cabinId").value(3))
                .andExpect(jsonPath("$.nights.length()").value(3))
                .andExpect(jsonPath("$.nights[0].night").value("2027-01-08"))
                .andExpect(jsonPath("$.nights[0].rate").value(1200.0))
                .andExpect(jsonPath("$.totalPrice").value(3600.0))
                .andExpect(jsonPath("$.createdAt").value("2026-12-18T09:00:00Z"));
    }

    @Test
    void theLocationHeaderLeadsToTheBooking() throws Exception {
        book(3, "key-1", BODY);
        mockMvc.perform(get("/api/bookings/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guestName").value("Nana Asante"));
    }

    @Test
    void allowsSameDayTurnover() throws Exception {
        book(3, "key-1", BODY).andExpect(status().isCreated());
        book(3, "key-2", BODY.replace("2027-01-11", "2027-01-13").replace("2027-01-08", "2027-01-11"))
                .andExpect(status().isCreated());
        expectBookingsForCabin(3, 2);
    }

    // ---- retry safety -----------------------------------------------------------------------

    @Test
    void aRetryReplaysTheOriginalBookingAndCreatesNoDuplicate() throws Exception {
        String first = book(3, "key-1", BODY)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String second = book(3, "key-1", BODY)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/bookings/3")))
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andReturn().getResponse().getContentAsString();

        assertEquals(first, second, "a replay must return the original response");
        expectBookingsForCabin(3, 1);
        mockMvc.perform(get("/api/bookings/3/history"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("CREATED"));
    }

    @Test
    void refusesAKeyReusedWithADifferentRequest() throws Exception {
        book(3, "key-1", BODY);
        book(3, "key-1", BODY.replace("\"guests\":5", "\"guests\":4"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message")
                        .value("Idempotency-Key key-1 was already used with a different booking request"));
        expectBookingsForCabin(3, 1);
    }

    @Test
    void refusesAKeyReusedForAnotherCabin() throws Exception {
        book(3, "key-1", BODY);
        book(1, "key-1", BODY)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message")
                        .value("Idempotency-Key key-1 was already used with a different booking request"));
        expectBookingsForCabin(1, 1); // only the seeded booking
    }

    // ---- conflicts --------------------------------------------------------------------------

    @Test
    void refusesAnOverlappingStay() throws Exception {
        book(3, "key-1", BODY);
        book(3, "key-2", BODY.replace("2027-01-08", "2027-01-10").replace("2027-01-11", "2027-01-12"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Cabin 3 is already booked from 2027-01-08 to 2027-01-11"));
        expectBookingsForCabin(3, 1);
    }

    @Test
    void refusesAStayOverlappingAFrontDeskBooking() throws Exception {
        // seeded front-desk booking: cabin 2, 2026-12-20 to 2026-12-23
        book(2, "key-1", BODY.replace("2027-01-08", "2026-12-21").replace("2027-01-11", "2026-12-22"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Cabin 2 is already booked from 2026-12-20 to 2026-12-23"));
        expectBookingsForCabin(2, 1);
    }

    // ---- bad requests -----------------------------------------------------------------------

    @Test
    void refusesAMissingKey() throws Exception {
        book(3, null, BODY)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Missing required header"))
                .andExpect(jsonPath("$.fields['Idempotency-Key']").value("is required"));
        expectBookingsForCabin(3, 0);
    }

    @Test
    void refusesABlankKey() throws Exception {
        book(3, "   ", BODY)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Idempotency-Key header must not be blank"));
    }

    @Test
    void refusesAKeyLongerThan255Characters() throws Exception {
        book(3, "k".repeat(256), BODY)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Idempotency-Key header must be at most 255 characters"));
    }

    @Test
    void refusesInvalidFieldsWithFieldLevelDetail() throws Exception {
        book(3, "key-1", """
                {"checkOut":"2027-01-11","guests":0,"guestName":"","phone":"123"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid request"))
                .andExpect(jsonPath("$.fields.checkIn").exists())
                .andExpect(jsonPath("$.fields.guests").exists())
                .andExpect(jsonPath("$.fields.guestName").exists())
                .andExpect(jsonPath("$.fields.phone").value("must be 10 digits starting with 0"));
    }

    @Test
    void refusesABodyThatIsNotValidJson() throws Exception {
        book(3, "key-1", "{\"checkIn\":\"2027-01-08\",")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Request body is missing, is not valid JSON, or has a date that is not yyyy-MM-dd"));
        expectBookingsForCabin(3, 0);
    }

    @Test
    void refusesADateInTheWrongFormatInsideTheBody() throws Exception {
        book(3, "key-1", BODY.replace("2027-01-08", "08/01/2027"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Request body is missing, is not valid JSON, or has a date that is not yyyy-MM-dd"));
    }

    @Test
    void refusesACheckOutThatIsNotAfterCheckIn() throws Exception {
        book(3, "key-1", BODY.replace("2027-01-11", "2027-01-08"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Check-out must be after check-in"));
    }

    @Test
    void refusesACheckInInThePast() throws Exception {
        book(3, "key-1", BODY.replace("2027-01-08", "2026-12-17").replace("2027-01-11", "2026-12-19"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Check-in cannot be in the past"));
    }

    @Test
    void refusesAnUnknownCabin() throws Exception {
        book(99, "key-1", BODY)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Cabin 99 not found"));
    }

    @Test
    void refusesAStayLongerThanTheMaximum() throws Exception {
        book(3, "key-1", BODY.replace("2027-01-08", "2027-01-01").replace("2027-01-11", "2027-02-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A stay can be at most 30 nights"));
        expectBookingsForCabin(3, 0);
    }
}
