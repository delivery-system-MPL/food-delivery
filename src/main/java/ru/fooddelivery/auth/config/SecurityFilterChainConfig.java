/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

import jakarta.servlet.DispatcherType;
import lombok.RequiredArgsConstructor;
import ru.fooddelivery.auth.handlers.JsonAccessDeniedHandler;
import ru.fooddelivery.auth.handlers.JsonLoginFailureHandler;
import ru.fooddelivery.auth.handlers.JsonLoginSuccessHandler;
import ru.fooddelivery.auth.handlers.JsonLogoutSuccessHandler;
import ru.fooddelivery.auth.mapper.UserMapper;
import tools.jackson.databind.ObjectMapper;

@Configuration
@RequiredArgsConstructor
public class SecurityFilterChainConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, UserMapper userMapper, ObjectMapper objectMapper) {
        // @formatter:off
        return http
            .authorizeHttpRequests((authorize) -> {
                var spec = authorize
                    .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                    .requestMatchers(HttpMethod.POST, "/auth/register").permitAll();

                // Container HEALTHCHECK probe (see api/Dockerfile); status word only.
                spec.requestMatchers(HttpMethod.GET, "/actuator/health").permitAll();

                spec.anyRequest().authenticated();
            })
            .csrf((csrf) -> {
                var csrfTokenRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
                csrfTokenRepository.setCookieCustomizer(cookie -> cookie.path("/"));

                csrf.spa().csrfTokenRepository(csrfTokenRepository);
            })
            .formLogin((form) -> form
                .usernameParameter("email")
                .loginProcessingUrl("/auth/login")
                .successHandler(new JsonLoginSuccessHandler(userMapper, objectMapper))
                .failureHandler(new JsonLoginFailureHandler(objectMapper)))
            .logout((logout) -> logout
                .logoutRequestMatcher(PathPatternRequestMatcher.pathPattern(HttpMethod.POST, "/auth/logout"))
                .logoutSuccessHandler(new JsonLogoutSuccessHandler()))
            .exceptionHandling((exception) -> exception
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                .accessDeniedHandler(new JsonAccessDeniedHandler(objectMapper)))
            .build();
        // @formatter:on
    }
}
