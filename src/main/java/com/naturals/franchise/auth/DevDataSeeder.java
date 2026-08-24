package com.naturals.franchise.auth;

import com.naturals.franchise.auth.entity.Role;
import com.naturals.franchise.auth.entity.User;
import com.naturals.franchise.auth.enums.UserStatus;
import com.naturals.franchise.auth.repository.RoleRepository;
import com.naturals.franchise.auth.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@Profile("dev")
public class DevDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataSeeder(UserRepository userRepository,
                         RoleRepository roleRepository,
                         PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedUser("admin@naturals.dev", "Admin123!", "Dev Admin", "SUPER_ADMIN");
        seedUser("franchisee@naturals.dev", "Franchisee123!", "Dev Franchisee", "FRANCHISEE");
        log.info("=======================================================");
        log.info("  DEV SEED USERS:");
        log.info("  admin@naturals.dev        / Admin123!");
        log.info("  franchisee@naturals.dev   / Franchisee123!");
        log.info("=======================================================");
    }

    private void seedUser(String email, String password, String fullName, String roleName) {
        if (userRepository.existsByEmail(email)) return;

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException("Role not found: " + roleName));

        User user = new User();
        user.setEmail(email);
        user.setFullName(fullName);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setStatus(UserStatus.ACTIVE);
        user.setMfaEnabled(false);
        user.setRoles(Set.of(role));
        userRepository.save(user);
    }
}
