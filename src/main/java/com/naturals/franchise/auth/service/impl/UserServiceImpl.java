package com.naturals.franchise.auth.service.impl;

import com.naturals.franchise.auth.dto.request.CreateUserRequest;
import com.naturals.franchise.auth.dto.response.UserResponse;
import com.naturals.franchise.auth.entity.User;
import com.naturals.franchise.auth.enums.TokenType;
import com.naturals.franchise.auth.enums.UserStatus;
import com.naturals.franchise.auth.repository.UserRepository;
import com.naturals.franchise.auth.service.EmailService;
import com.naturals.franchise.auth.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final TokenHelper tokenHelper;
    private final EmailService emailService;

    public UserServiceImpl(UserRepository userRepository,
                           TokenHelper tokenHelper,
                           EmailService emailService) {
        this.userRepository = userRepository;
        this.tokenHelper = tokenHelper;
        this.emailService = emailService;
    }

    @Override
    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("A user with this email already exists");
        }

        User user = new User();
        user.setEmail(request.getEmail().toLowerCase().strip());
        user.setFullName(request.getFullName().strip());
        user.setPhoneNumber(request.getPhoneNumber());
        user.setStatus(UserStatus.PENDING_ACTIVATION);

        User saved = userRepository.save(user);

        String rawToken = tokenHelper.createActionToken(saved.getId(), TokenType.ACTIVATION);
        emailService.sendActivationToken(saved.getEmail(), saved.getFullName(), rawToken);

        return UserResponse.from(saved);
    }
}
