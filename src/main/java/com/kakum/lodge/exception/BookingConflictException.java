package com.kakum.lodge.exception;

import java.io.Serial;
import java.time.LocalDate;

/** The cabin already has a stay whose nights overlap the requested ones. Carries the clashing stay's dates only, never its guest. */
public class BookingConflictException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long cabinId;
    private final LocalDate takenFrom;
    private final LocalDate takenUntil;

    public BookingConflictException(Long cabinId, LocalDate takenFrom, LocalDate takenUntil) {
        super("Cabin " + cabinId + " is already booked from " + takenFrom + " to " + takenUntil);
        this.cabinId = cabinId;
        this.takenFrom = takenFrom;
        this.takenUntil = takenUntil;
    }

    public Long getCabinId() { return cabinId; }
    public LocalDate getTakenFrom() { return takenFrom; }
    public LocalDate getTakenUntil() { return takenUntil; }
}
