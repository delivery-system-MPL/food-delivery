/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.controller;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.auth.config.SecurityFilterChainConfig;
import ru.fooddelivery.auth.dto.RegisterRequest;
import ru.fooddelivery.auth.dto.UserResponse;
import ru.fooddelivery.auth.exception.UserEmailAlreadyTakenException;
import ru.fooddelivery.auth.mapper.UserMapperImpl;
import ru.fooddelivery.auth.service.UserRegisterService;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(UserRegisterController.class)
@Import({SecurityFilterChainConfig.class, UserMapperImpl.class})
@RequiredArgsConstructor
class UserRegisterControllerIT {

    @MockitoBean
    private final UserRegisterService userRegisterService;

    private final MockMvc mockMvc;

    private final ObjectMapper objectMapper;

    @Test
    void shouldReturn201_whenRequestIsValid() throws Exception {
        var request = new RegisterRequest("new@example.com", "Password123!", "New User");
        var expected = new UserResponse(7L, "new@example.com", "New User", null, List.of());

        when(userRegisterService.register(request)).thenReturn(expected);

        mockMvc.perform(post("/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().json(objectMapper.writeValueAsString(expected), JsonCompareMode.STRICT))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void shouldReturn409_whenEmailIsAlreadyTaken() throws Exception {
        var request = new RegisterRequest("taken@example.com", "Password123!", "Taken User");
        when(userRegisterService.register(any())).thenAnswer(invocation -> {
            throw new UserEmailAlreadyTakenException("taken@example.com");
        });

        mockMvc.perform(post("/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(header().string("Content-Type", startsWith("application/problem+json")))
                .andExpect(jsonPath("$.type").value("urn:food-delivery:email-taken"))
                .andExpect(jsonPath("$.title").value("Email Already Registered"));
    }

    static Stream<RegisterRequest> invalidRequests() {
        return Stream.of(
                new RegisterRequest("not-an-email", "Password123!", "Valid Name"),
                new RegisterRequest("blank pw@example.com", "", "Valid Name"),
                new RegisterRequest("short@example.com", "short", "Valid Name"),
                new RegisterRequest("blank name@example.com", "Password123!", ""));
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void shouldReturn400ValidationProblem_whenRequestIsInvalid(RegisterRequest request) throws Exception {
        mockMvc.perform(post("/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", startsWith("application/problem+json")))
                .andExpect(jsonPath("$.type").value("urn:food-delivery:validation-failed"))
                .andExpect(jsonPath("$.title").value("Validation Failed"))
                .andExpect(jsonPath("$.invalidParams").isArray());
    }
}
