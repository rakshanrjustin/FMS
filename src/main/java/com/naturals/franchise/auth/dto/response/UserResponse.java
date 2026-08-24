package com.naturals.franchise.auth.dto.response;

import com.naturals.franchise.auth.entity.User;

import java.util.Set;
import java.util.stream.Collectors;

public class UserResponse {

    private Long id;
    private String email;
    private String fullName;
    private String phoneNumber;
    private String status;
    private boolean mfaEnabled;
    private Set<String> roles;

    public static UserResponse from(User user) {
        UserResponse r = new UserResponse();
        r.id = user.getId();
        r.email = user.getEmail();
        r.fullName = user.getFullName();
        r.phoneNumber = user.getPhoneNumber();
        r.status = user.getStatus().name();
        r.mfaEnabled = user.isMfaEnabled();
        r.roles = user.getRoles().stream()
            .map(role -> role.getName())
            .collect(Collectors.toSet());
        return r;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getStatus() { return status; }
    public boolean isMfaEnabled() { return mfaEnabled; }
    public Set<String> getRoles() { return roles; }
}
