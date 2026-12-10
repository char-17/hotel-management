package com.hotel_management.model.enums;

import java.util.Arrays;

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

    /* The role's name as the web client and the security rules use it ("admin", "manager" ...). An
       unknown number counts as the lowest role, client. Shared by sign-in and the request filter */
    public static String nameOf(Integer value) {
        return Arrays.stream(values())
                .filter(role -> value != null && role.value == value)
                .findFirst()
                .orElse(CLIENT)
                .name().toLowerCase();
    }

    /* The one check of a role number sent by a client, shared by sign-up and the user screen; that
       screen accepted 99 or no role, and such an account was then treated as a client */
    public static UserRole of(Integer value) {
        return Arrays.stream(values())
                .filter(role -> value != null && role.value == value)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown role: " + value + ". Use 1 = admin, 2 = manager, 3 = staff, 4 = client"));
    }
}
