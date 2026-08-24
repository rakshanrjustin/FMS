package com.naturals.franchise.auth.service;

import com.naturals.franchise.auth.dto.request.CreateUserRequest;
import com.naturals.franchise.auth.dto.response.UserResponse;

public interface UserService {

    UserResponse createUser(CreateUserRequest request);
}
