package com.naturals.franchise.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;

    public JwtAuthenticationFilter(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String bearer = extractBearer(request);
        if (bearer != null) {
            try {
                Claims claims = jwtTokenProvider.parseAndValidate(bearer);
                String type = jwtTokenProvider.getType(claims);
                Long userId = jwtTokenProvider.getUserId(claims);
                String email = jwtTokenProvider.getEmail(claims);

                CustomUserDetails principal;
                if (JwtTokenProvider.TYPE_ACCESS.equals(type)) {
                    List<SimpleGrantedAuthority> authorities = jwtTokenProvider.getRoles(claims)
                        .stream()
                        .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                        .collect(Collectors.toList());
                    principal = new CustomUserDetails(userId, email, authorities, null);
                } else if (JwtTokenProvider.TYPE_MFA_PENDING.equals(type)
                        || JwtTokenProvider.TYPE_MFA_SETUP_REQUIRED.equals(type)) {
                    List<SimpleGrantedAuthority> preAuthority =
                        List.of(new SimpleGrantedAuthority("ROLE_PRE_AUTH"));
                    principal = new CustomUserDetails(userId, email, preAuthority, type);
                } else {
                    // Unknown token type — do not authenticate
                    filterChain.doFilter(request, response);
                    return;
                }

                UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (JwtException ignored) {
                // Invalid/expired token → SecurityContext stays empty → Spring Security returns 401
            }
        }

        filterChain.doFilter(request, response);
    }

    private String extractBearer(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
