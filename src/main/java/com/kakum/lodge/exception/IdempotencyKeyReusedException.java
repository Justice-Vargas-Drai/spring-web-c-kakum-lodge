package com.kakum.lodge.exception;

import java.io.Serial;

/** The Idempotency-Key was already used for a different booking request. */
public class IdempotencyKeyReusedException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String key;

    public IdempotencyKeyReusedException(String key) {
        super("Idempotency-Key " + key + " was already used with a different booking request");
        this.key = key;
    }

    public String getKey() { return key; }
}
