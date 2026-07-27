package com.hotel_management.model;

/* Room lifecycle: AVAILABLE → OCCUPIED (check-in) → DIRTY (check-out) → AVAILABLE (housekeeping done).
   OUT_OF_ORDER is for maintenance or damage — bypasses the normal cycle. */
public enum RoomStatus {
    AVAILABLE,
    OCCUPIED,
    DIRTY,
    OUT_OF_ORDER
}
