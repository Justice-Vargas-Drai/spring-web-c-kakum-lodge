package com.kakum.lodge.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;

/** The one error body every endpoint's own errors use. */
public record ApiError(Instant timestamp, int status, String error, String message, Map<String, String> fields) {

    /** Builds the response for an error, stamped with the application's clock. */
    public static ResponseEntity<ApiError> response(HttpStatus status, String message,
                                                    Map<String, String> fields, Clock clock) {
        return ResponseEntity.status(status)
                .body(new ApiError(clock.instant(), status.value(), status.getReasonPhrase(), message, fields));
    }
}
