package com.hotel_management.exceptions;

/* Sign-in refused for a while after repeated wrong passwords; answered with 429 */
public class TooManyLoginAttemptsException extends RuntimeException {

    public TooManyLoginAttemptsException(String message) {
        super(message);
    }
}
