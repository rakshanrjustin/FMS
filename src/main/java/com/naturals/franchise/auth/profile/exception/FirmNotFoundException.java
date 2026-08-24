package com.naturals.franchise.auth.profile.exception;

public class FirmNotFoundException extends RuntimeException {
    public FirmNotFoundException(Long id) {
        super("Firm not found: " + id);
    }
}
