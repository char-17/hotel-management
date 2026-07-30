package com.hotel_management.model;

/* Reservation lifecycle: PENDING → CONFIRMED → CHECKED_IN → CHECKED_OUT.
   CANCELLED and NO_SHOW are terminal states that free the room slot. */
public enum ReservationStatus {
    PENDING,
    CONFIRMED,
    CHECKED_IN,
    CHECKED_OUT,
    CANCELLED,
    NO_SHOW
}
