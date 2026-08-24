package com.naturals.franchise.auth.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.naturals.franchise.auth.dto.request.ActivateRequest;
import com.naturals.franchise.auth.dto.request.CreateUserRequest;
import com.naturals.franchise.auth.dto.request.LoginRequest;
import com.naturals.franchise.auth.dto.request.RefreshRequest;
import com.naturals.franchise.auth.entity.User;
import com.naturals.franchise.auth.entity.UserActionToken;
import com.naturals.franchise.auth.enums.TokenType;
import com.naturals.franchise.auth.enums.UserStatus;
import com.naturals.franchise.auth.repository.RefreshTokenRepository;
import com.naturals.franchise.auth.repository.UserActionTokenRepository;
import com.naturals.franchise.auth.repository.UserRepository;
import com.naturals.franchise.auth.service.impl.TokenHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests: Spring Boot + H2 (MySQL compatibility mode).
 *
 * H2 was chosen over Testcontainers-MySQL because the auth module's
 * correctness does not depend on MySQL-specific features. H2 MODE=MySQL
 * handles all SQL constructs in V1 (AUTO_INCREMENT, CHECK constraints,
 * VARCHAR columns). Tests run without Docker in ~2 s cold-start.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepository userRepository;
    @Autowired UserActionTokenRepository actionTokenRepository;
    @Autowired RefreshTokenRepository refreshTokenRepository;
    @Autowired PasswordEncoder passwordEncoder;

    private static final String EMAIL = "it-user@naturals.test";
    private static final String PASSWORD = "SuperSecure123!";

    @BeforeEach
    void setupUser() {
        // Create an ACTIVE user with a known password for each test
        User user = new User();
        user.setEmail(EMAIL);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setFullName("Integration Test User");
        user.setStatus(UserStatus.ACTIVE);
        user.setMfaEnabled(false);
        user.setFailedLoginAttempts(0);
        userRepository.save(user);
    }

    @Test
    @DisplayName("POST /auth/login returns access and refresh tokens for valid credentials")
    void login_validCredentials_returnsTokens() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setEmail(EMAIL);
        req.setPassword(PASSWORD);

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.refreshToken").isNotEmpty())
            .andExpect(jsonPath("$.expiresIn").isNumber());
    }

    @Test
    @DisplayName("POST /auth/login returns 401 for wrong password")
    void login_wrongPassword_returns401() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setEmail(EMAIL);
        req.setPassword("wrong-password");

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Invalid credentials"));
    }

    @Test
    @DisplayName("POST /auth/login returns 401 for unknown email (same message as wrong password)")
    void login_unknownEmail_sameErrorAsWrongPassword() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setEmail("nobody@example.com");
        req.setPassword("doesntmatter");

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isUnauthorized())
            .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).contains("Invalid credentials");
    }

    @Test
    @DisplayName("Account locks after 5 consecutive bad password attempts")
    void login_fiveFailures_locksAccount() throws Exception {
        LoginRequest bad = new LoginRequest();
        bad.setEmail(EMAIL);
        bad.setPassword("bad");

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isUnauthorized());
        }

        // 6th attempt: account should now be locked
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(bad)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value(
                "Account temporarily locked due to too many failed attempts"));
    }

    @Test
    @DisplayName("POST /auth/activate activates a PENDING_ACTIVATION user")
    void activate_validToken_activatesUser() throws Exception {
        // Create a pending user
        User pending = new User();
        pending.setEmail("pending@naturals.test");
        pending.setFullName("Pending User");
        pending.setStatus(UserStatus.PENDING_ACTIVATION);
        pending.setMfaEnabled(false);
        User saved = userRepository.save(pending);

        // Generate an activation token directly
        String rawToken = TokenHelper.generateRaw();
        UserActionToken actionToken = new UserActionToken();
        actionToken.setUserId(saved.getId());
        actionToken.setTokenHash(TokenHelper.sha256Hex(rawToken));
        actionToken.setTokenType(TokenType.ACTIVATION);
        actionToken.setExpiresAt(LocalDateTime.now(ZoneOffset.UTC).plusHours(24));
        actionToken.setUsed(false);
        actionTokenRepository.save(actionToken);

        ActivateRequest req = new ActivateRequest();
        req.setToken(rawToken);
        req.setPassword("NewSecurePassword1!");

        mockMvc.perform(post("/api/v1/auth/activate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").exists());

        User activated = userRepository.findById(saved.getId()).orElseThrow();
        assertThat(activated.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(activated.getPasswordHash()).isNotNull();
    }

    @Test
    @DisplayName("POST /auth/refresh rotates the refresh token")
    void refresh_validToken_rotates() throws Exception {
        // First login to get a refresh token
        LoginRequest login = new LoginRequest();
        login.setEmail(EMAIL);
        login.setPassword(PASSWORD);

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(login)))
            .andExpect(status().isOk())
            .andReturn();

        String responseJson = loginResult.getResponse().getContentAsString();
        String firstRefreshToken = objectMapper.readTree(responseJson).get("refreshToken").asText();

        RefreshRequest refreshReq = new RefreshRequest();
        refreshReq.setRefreshToken(firstRefreshToken);

        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(refreshReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.refreshToken").isNotEmpty())
            .andReturn();

        String secondRefreshToken = objectMapper.readTree(
            refreshResult.getResponse().getContentAsString()).get("refreshToken").asText();

        assertThat(secondRefreshToken).isNotEqualTo(firstRefreshToken);

        // Reusing the old refresh token must fail (theft detection)
        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(refreshReq)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /admin/users returns 401 for unauthenticated request")
    void adminCreateUser_unauthenticated_returns401() throws Exception {
        CreateUserRequest req = new CreateUserRequest();
        req.setEmail("new@example.com");
        req.setFullName("New User");

        mockMvc.perform(post("/api/v1/admin/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /auth/forgot-password always returns 200 regardless of email existence")
    void forgotPassword_anyEmail_returns200() throws Exception {
        String body = "{\"email\":\"nobody@nowhere.com\"}";
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").isNotEmpty());
    }
}
