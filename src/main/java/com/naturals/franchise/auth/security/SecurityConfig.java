package com.naturals.franchise.auth.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.naturals.franchise.auth.dto.response.ApiError;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Clock;
import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    private final JwtTokenProvider jwtTokenProvider;
    private final ObjectMapper objectMapper;
    private final List<String> allowedOrigins;

    public SecurityConfig(JwtTokenProvider jwtTokenProvider,
                          ObjectMapper objectMapper,
                          @Value("${app.cors.allowed-origins}") String allowedOriginsRaw) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.objectMapper = objectMapper;
        this.allowedOrigins = Arrays.asList(allowedOriginsRaw.split(","));
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // CSRF is explicitly disabled because this API uses stateless Bearer token
            // authentication, not cookie-based sessions. There is no session cookie for
            // an attacker to exploit via cross-site request forgery.
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(HttpStatus.UNAUTHORIZED.value());
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    objectMapper.writeValue(response.getOutputStream(),
                        new ApiError(401, "Unauthorized", "Authentication required"));
                })
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(HttpStatus.FORBIDDEN.value());
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    objectMapper.writeValue(response.getOutputStream(),
                        new ApiError(403, "Forbidden", "Insufficient permissions"));
                })
            )
            .authorizeHttpRequests(auth -> auth
                // Public auth endpoints
                .requestMatchers(
                    "/api/v1/auth/login",
                    "/api/v1/auth/register",
                    "/api/v1/auth/refresh",
                    "/api/v1/auth/activate",
                    "/api/v1/auth/forgot-password",
                    "/api/v1/auth/reset-password"
                ).permitAll()
                // MFA verify and logout: pre-auth or fully-authenticated
                .requestMatchers("/api/v1/auth/mfa/verify").hasAnyRole("PRE_AUTH", "SUPER_ADMIN",
                    "CORPORATE_ADMIN", "STATE_HEAD", "REGIONAL_MANAGER", "CLUSTER_MANAGER", "FRANCHISEE")
                .requestMatchers("/api/v1/auth/logout").authenticated()
                // MFA setup and enable: accept both pre-auth (for mandatory-MFA first login)
                // and fully authenticated users (existing users adding MFA voluntarily)
                .requestMatchers("/api/v1/auth/mfa/setup", "/api/v1/auth/mfa/enable")
                    .hasAnyRole("PRE_AUTH", "SUPER_ADMIN", "CORPORATE_ADMIN", "STATE_HEAD",
                        "REGIONAL_MANAGER", "CLUSTER_MANAGER", "FRANCHISEE")
                // Admin user provisioning: SUPER_ADMIN and CORPORATE_ADMIN only
                .requestMatchers("/api/v1/admin/users")
                    .hasAnyRole("SUPER_ADMIN", "CORPORATE_ADMIN")
                .anyRequest().authenticated()
            )
            .addFilterBefore(new JwtAuthenticationFilter(jwtTokenProvider),
                UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
