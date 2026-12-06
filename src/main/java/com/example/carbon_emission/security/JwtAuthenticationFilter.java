package com.example.carbon_emission.security;

import com.example.carbon_emission.entity.User;
import com.example.carbon_emission.repository.UserRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class JwtAuthenticationFilter
        extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(
            JwtUtil jwtUtil,
            UserRepository userRepository) {

        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {

            String token = header.substring(7);

            try {

                String email = jwtUtil.extractEmail(token);
                String tokenRole = jwtUtil.extractRole(token);

                User user = userRepository.findByEmail(email)
                        .orElse(null);

                if (user != null
                        && user.isActive()
                        && SecurityContextHolder.getContext()
                        .getAuthentication() == null) {

                    String effectiveRole;

                    if (user.isMustChangePassword()) {

                        boolean validTemporaryPassword =
                                user.getTemporaryPasswordExpiry()
                                        != null
                                && user.getTemporaryPasswordExpiry()
                                        .isAfter(LocalDateTime.now());

                        if (!validTemporaryPassword
                                || !"PASSWORD_CHANGE_REQUIRED"
                                .equals(tokenRole)) {

                            filterChain.doFilter(
                                    request, response
                            );

                            return;
                        }

                        effectiveRole =
                                "PASSWORD_CHANGE_REQUIRED";

                    } else {

                        if (!user.getRole().equals(tokenRole)) {

                            filterChain.doFilter(
                                    request, response
                            );

                            return;
                        }

                        effectiveRole = user.getRole();
                    }

                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    user.getEmail(),
                                    null,
                                    List.of(
                                            new SimpleGrantedAuthority(
                                                    "ROLE_" + effectiveRole
                                            )
                                    )
                            );

                    SecurityContextHolder.getContext()
                            .setAuthentication(authentication);
                }

            } catch (Exception e) {

                SecurityContextHolder.clearContext();

                System.out.println("Invalid JWT token");
            }
        }

        filterChain.doFilter(request, response);
    }
}