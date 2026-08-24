package com.naturals.franchise.auth.profile.exception;

import java.util.List;

public class ProfileValidationException extends RuntimeException {

    private final List<String> errors;

    public ProfileValidationException(List<String> errors) {
        super("Profile validation failed: " + String.join("; ", errors));
        this.errors = errors;
    }

    public List<String> getErrors() {
        return errors;
    }
}
