package com.naturals.franchise.auth.profile.exception;

public class SalonNotFoundException extends RuntimeException {
    public SalonNotFoundException(Long id) {
        super("Salon not found: " + id);
    }

    public SalonNotFoundException(String message) {
        super(message);
    }
}
