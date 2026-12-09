package com.example.carbon_emission.config;

import com.example.carbon_emission.security.JwtAuthenticationFilter;

import jakarta.servlet.DispatcherType;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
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

import java.util.ArrayList;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Value("${app.ngrok.origin:}")
    private String ngrokOrigin;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter) {

        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf.disable())

                .cors(cors -> cors.configurationSource(
                        corsConfigurationSource()
                ))

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .formLogin(form -> form.disable())

                .httpBasic(basic -> basic.disable())

                .authorizeHttpRequests(auth -> auth

                        // ERROR DISPATCH

                        .dispatcherTypeMatchers(
                                DispatcherType.ERROR
                        ).permitAll()

                        // CORS PREFLIGHT

                        .requestMatchers(
                                HttpMethod.OPTIONS,
                                "/**"
                        ).permitAll()

                        // PUBLIC AUTHENTICATION

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/register",
                                "/api/auth/login",
                                "/api/auth/google",
                                "/api/auth/forgot-password",
                                "/api/auth/verify-otp",
                                "/api/auth/reset-password",
                                "/api/auth/organization/register"
                        ).permitAll()

                        // MANDATORY PASSWORD CHANGE

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/change-temporary-password"
                        ).hasRole("PASSWORD_CHANGE_REQUIRED")

                        // PLATFORM ADMIN

                        .requestMatchers(
                                "/api/admin/**"
                        ).hasRole("ADMIN")

                        // ORGANIZATION HEAD

                        .requestMatchers(
                                "/api/organization/**"
                        ).hasRole("ORG_HEAD")

                        // SUPPORT TICKETS - ALL ROLES

                        .requestMatchers(
                                "/api/support",
                                "/api/support/**"
                        ).hasAnyRole(
                                "USER",
                                "EMPLOYEE",
                                "ORG_HEAD",
                                "ADMIN"
                        )

                        // NOTIFICATIONS - ALL ROLES

                        .requestMatchers(
                                "/api/notifications",
                                "/api/notifications/**"
                        ).hasAnyRole(
                                "USER",
                                "EMPLOYEE",
                                "ORG_HEAD",
                                "ADMIN"
                        )

                        // EMISSION FACTORS

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/emission-factors",
                                "/api/emission-factors/**"
                        ).hasAnyRole(
                                "USER",
                                "EMPLOYEE",
                                "ADMIN",
                                "ORG_HEAD"
                        )

                        // ASK CARDO - ALL FOUR ROLES

                        .requestMatchers(
                                "/api/chatbot",
                                "/api/chatbot/**"
                        ).hasAnyRole(
                                "USER",
                                "EMPLOYEE",
                                "ORG_HEAD",
                                "ADMIN"
                        )

                        // INDIVIDUAL WORKSPACE

                        .anyRequest().hasAnyRole(
                                "USER",
                                "EMPLOYEE",
                                "ADMIN"
                        )
                )

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    // CORS CONFIGURATION

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration =
                new CorsConfiguration();

        List<String> allowedOrigins = new ArrayList<>();

        allowedOrigins.add("http://localhost:5173");
        allowedOrigins.add("http://127.0.0.1:5173");

        if (ngrokOrigin != null && !ngrokOrigin.isBlank()) {
            allowedOrigins.add(ngrokOrigin.trim());
        }

        configuration.setAllowedOrigins(allowedOrigins);

        configuration.setAllowedMethods(
                List.of(
                        "GET",
                        "POST",
                        "PUT",
                        "PATCH",
                        "DELETE",
                        "OPTIONS"
                )
        );

        configuration.setAllowedHeaders(
                List.of(
                        "Authorization",
                        "Content-Type",
                        "Accept",
                        "ngrok-skip-browser-warning"
                )
        );

        configuration.setAllowCredentials(true);

        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/**",
                configuration
        );

        return source;
    }
}