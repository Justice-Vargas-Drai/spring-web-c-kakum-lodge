package com.kakum.lodge.model;

import java.time.LocalDate;
import java.util.Optional;

public class Booking {
    private final Long id;
    private final Long cabinId;
    private final LocalDate checkIn;
    private final LocalDate checkOut;
    private final int guests;
    private final String guestName;
    private final String phone;
    private final BookingPrice price; // absent for front-desk bookings

    public Booking(Long id, Long cabinId, LocalDate checkIn, LocalDate checkOut,
                   int guests, String guestName, String phone) {
        this(id, cabinId, checkIn, checkOut, guests, guestName, phone, null);
    }

    public Booking(Long id, Long cabinId, LocalDate checkIn, LocalDate checkOut,
                   int guests, String guestName, String phone, BookingPrice price) {
        this.id = id;
        this.cabinId = cabinId;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.guests = guests;
        this.guestName = guestName;
        this.phone = phone;
        this.price = price;
    }

    /** A copy of this booking with the given id; everything else, the price included, is kept. */
    public Booking withId(Long newId) {
        return new Booking(newId, cabinId, checkIn, checkOut, guests, guestName, phone, price);
    }

    /** True when this stay shares at least one night with [otherIn, otherOut). Same-day turnover is not an overlap. */
    public boolean overlaps(LocalDate otherIn, LocalDate otherOut) {
        return checkIn.isBefore(otherOut) && otherIn.isBefore(checkOut);
    }

    public Long getId() { return id; }
    public Long getCabinId() { return cabinId; }
    public LocalDate getCheckIn() { return checkIn; }
    public LocalDate getCheckOut() { return checkOut; }
    public int getGuests() { return guests; }
    public String getGuestName() { return guestName; }
    public String getPhone() { return phone; }
    public Optional<BookingPrice> getPrice() { return Optional.ofNullable(price); }
}
