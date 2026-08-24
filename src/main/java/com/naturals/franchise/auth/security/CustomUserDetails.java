package com.naturals.franchise.auth.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class CustomUserDetails implements UserDetails {

    private final Long userId;
    private final String email;
    private final Collection<? extends GrantedAuthority> authorities;
    // null for fully-authenticated tokens; TYPE_MFA_PENDING / TYPE_MFA_SETUP_REQUIRED otherwise
    private final String preAuthType;

    public CustomUserDetails(Long userId, String email,
                             Collection<? extends GrantedAuthority> authorities,
                             String preAuthType) {
        this.userId = userId;
        this.email = email;
        this.authorities = authorities;
        this.preAuthType = preAuthType;
    }

    public Long getUserId() { return userId; }
    public String getEmail() { return email; }
    public String getPreAuthType() { return preAuthType; }
    public boolean isPreAuth() { return preAuthType != null; }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }
    @Override public String getPassword() { return null; }
    @Override public String getUsername() { return email; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return true; }
}
