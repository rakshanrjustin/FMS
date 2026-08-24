package com.naturals.franchise.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ActivateRequest {

    @NotBlank
    private String token;

    @NotBlank
    @Size(min = 12, message = "Password must be at least 12 characters")
    private String password;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
