package com.naturals.franchise.auth.profile.exception;

public class FranchiseeNotFoundException extends RuntimeException {
    public FranchiseeNotFoundException(Long id) {
        super("Franchisee not found: " + id);
    }
    public FranchiseeNotFoundException(String message) {
        super(message);
    }
}
