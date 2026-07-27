package com.hotel_management.exceptions;

/* Thrown when a reservation or booking conflicts with an existing one for the same room */
public class ReservationConflictException extends RuntimeException {
    public ReservationConflictException(String message) {
        super(message);
    }
}
