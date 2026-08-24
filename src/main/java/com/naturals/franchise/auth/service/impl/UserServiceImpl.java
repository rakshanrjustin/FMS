package com.naturals.franchise.auth.service.impl;

import com.naturals.franchise.auth.dto.request.CreateUserRequest;
import com.naturals.franchise.auth.dto.response.UserResponse;
import com.naturals.franchise.auth.entity.Role;
import com.naturals.franchise.auth.entity.User;
import com.naturals.franchise.auth.enums.TokenType;
import com.naturals.franchise.auth.enums.UserStatus;
import com.naturals.franchise.auth.repository.RoleRepository;
import com.naturals.franchise.auth.repository.UserRepository;
import com.naturals.franchise.auth.service.EmailService;
import com.naturals.franchise.auth.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final TokenHelper tokenHelper;
    private final EmailService emailService;

    public UserServiceImpl(UserRepository userRepository,
                           RoleRepository roleRepository,
                           TokenHelper tokenHelper,
                           EmailService emailService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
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

        if (request.getRoleNames() != null && !request.getRoleNames().isEmpty()) {
            Set<Role> roles = request.getRoleNames().stream()
                    .map(name -> roleRepository.findByName(name)
                            .orElseThrow(() -> new IllegalArgumentException("Unknown role: " + name)))
                    .collect(Collectors.toSet());
            user.setRoles(roles);
        }

        User saved = userRepository.save(user);

        String rawToken = tokenHelper.createActionToken(saved.getId(), TokenType.ACTIVATION);
        emailService.sendActivationToken(saved.getEmail(), saved.getFullName(), rawToken);

        return UserResponse.from(saved);
    }

    @Override
    @Transactional
    public UserResponse addRoles(Long userId, Set<String> roleNames) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        Set<Role> toAdd = roleNames.stream()
                .map(name -> roleRepository.findByName(name)
                        .orElseThrow(() -> new IllegalArgumentException("Unknown role: " + name)))
                .collect(Collectors.toSet());

        user.getRoles().addAll(toAdd);
        return UserResponse.from(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserResponse removeRole(Long userId, Long roleId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        user.getRoles().removeIf(r -> r.getId().equals(roleId));
        return UserResponse.from(userRepository.save(user));
    }
}
