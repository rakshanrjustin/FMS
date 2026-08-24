package com.naturals.franchise.auth.controller;

import com.naturals.franchise.auth.dto.request.CreateUserRequest;
import com.naturals.franchise.auth.dto.response.UserResponse;
import com.naturals.franchise.auth.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/users")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CORPORATE_ADMIN')")
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        UserResponse response = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/users/{id}/roles")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CORPORATE_ADMIN')")
    public ResponseEntity<UserResponse> addRoles(
            @PathVariable Long id,
            @RequestBody Set<String> roleNames) {
        return ResponseEntity.ok(userService.addRoles(id, roleNames));
    }

    @DeleteMapping("/users/{id}/roles/{roleId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CORPORATE_ADMIN')")
    public ResponseEntity<UserResponse> removeRole(
            @PathVariable Long id,
            @PathVariable Long roleId) {
        return ResponseEntity.ok(userService.removeRole(id, roleId));
    }
}
