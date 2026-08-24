package com.naturals.franchise.auth.service;

import com.naturals.franchise.auth.dto.request.CreateUserRequest;
import com.naturals.franchise.auth.dto.response.UserResponse;

import java.util.Set;

public interface UserService {

    UserResponse createUser(CreateUserRequest request);

    UserResponse addRoles(Long userId, Set<String> roleNames);

    UserResponse removeRole(Long userId, Long roleId);
}
