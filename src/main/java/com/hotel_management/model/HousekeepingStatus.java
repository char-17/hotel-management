package com.hotel_management.model;

/* Housekeeping task lifecycle: PENDING → IN_PROGRESS → COMPLETED.
   COMPLETED triggers room status transition DIRTY → AVAILABLE. */
public enum HousekeepingStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED
}
