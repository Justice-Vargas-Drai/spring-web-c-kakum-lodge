package com.kakum.lodge.controller;

import com.kakum.lodge.web.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;

/**
 * Gives the guest endpoints ApiError bodies for requests Spring cannot read. Limited to these two controllers
 * on purpose: applied to every controller, it would change the error bodies the front desk already receives.
 */
@RestControllerAdvice(assignableTypes = {GuestBookingController.class, StayQuoteController.class})
public class GuestApiExceptionHandler {

    static final String UNREADABLE_BODY =
            "Request body is missing, is not valid JSON, or has a date that is not yyyy-MM-dd";

    private final Clock clock;

    public GuestApiExceptionHandler(Clock clock) { this.clock = clock; }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadableBody(HttpMessageNotReadableException ex) {
        return ApiError.response(HttpStatus.BAD_REQUEST, UNREADABLE_BODY, Map.of(), clock);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> wrongType(MethodArgumentTypeMismatchException ex) {
        String problem = LocalDate.class.equals(ex.getRequiredType())
                ? "must be a date in yyyy-MM-dd format"
                : "has an invalid value";
        return ApiError.response(HttpStatus.BAD_REQUEST, "Invalid request", Map.of(ex.getName(), problem), clock);
    }
}
