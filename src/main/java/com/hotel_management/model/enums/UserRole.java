package com.hotel_management.model.enums;

/* Guests are tracked via the Guest entity — no system account needed */
public enum UserRole {
    ADMIN(1),
    MANAGER(2),
    STAFF(3),
    CLIENT(4);

    private final int value;

    UserRole(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }

}
