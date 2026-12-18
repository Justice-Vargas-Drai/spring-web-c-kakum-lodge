package com.kakum.lodge.model;

/** What happened to a booking. IMPORTED marks a booking that already existed when the history log started. */
public enum BookingEventType { IMPORTED, CREATED, CHANGED, DELETED }
