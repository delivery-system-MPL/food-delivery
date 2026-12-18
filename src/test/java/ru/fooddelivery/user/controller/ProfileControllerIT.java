/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.user.controller;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.auth.config.SecurityFilterChainConfig;
import ru.fooddelivery.auth.dto.UserResponse;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.auth.mapper.UserMapperImpl;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;
import ru.fooddelivery.user.dto.UpdateProfileRequest;
import ru.fooddelivery.user.service.ProfileService;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(ProfileController.class)
@Import({SecurityFilterChainConfig.class, UserMapperImpl.class})
@RequiredArgsConstructor
class ProfileControllerIT {

    @MockitoBean
    private final ProfileService profileService;

    private final MockMvc mockMvc;

    private final ObjectMapper objectMapper;

    private static SecurityUser customer() {
        return new SecurityUser(10L, "customer@example.com", "Customer", null, null,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));
    }

    @Test
    void shouldReturn401_whenAnonymousRequestsProfile() throws Exception {
        mockMvc.perform(get("/profile"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturn200_whenProfileIsFetched() throws Exception {
        var expected = new UserResponse(10L, "customer@example.com", "Customer", null, List.of("CUSTOMER"));
        when(profileService.getProfile(10L)).thenReturn(expected);

        mockMvc.perform(get("/profile").with(user(customer())))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(expected), JsonCompareMode.STRICT));
    }

    @Test
    void shouldReturn400Validation_whenNameIsBlank() throws Exception {
        mockMvc.perform(put("/profile")
                .with(csrf())
                .with(user(customer()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new UpdateProfileRequest("", null))))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", startsWith("application/problem+json")))
                .andExpect(jsonPath("$.type").value("urn:food-delivery:validation-failed"))
                .andExpect(jsonPath("$.invalidParams").isArray());
    }

    @Test
    void shouldReturn200_whenProfileIsUpdated() throws Exception {
        var request = new UpdateProfileRequest("New Name", "https://example.com/avatar.png");
        var expected = new UserResponse(10L, "customer@example.com", "New Name", request.imageUrl(),
                List.of("CUSTOMER"));
        when(profileService.updateProfile(eq(10L), any(UpdateProfileRequest.class))).thenReturn(expected);

        mockMvc.perform(put("/profile")
                .with(csrf())
                .with(user(customer()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(expected), JsonCompareMode.STRICT));
    }

    @Test
    void shouldReturn404_whenUserIsMissing() throws Exception {
        when(profileService.updateProfile(eq(999L), any(UpdateProfileRequest.class)))
                .thenAnswer(invocation -> {
                    throw new ResourceNotFoundException("User not found: 999");
                });
        var stranger = new SecurityUser(999L, "stranger@example.com", "Stranger", null, null, List.of());

        mockMvc.perform(put("/profile")
                .with(csrf())
                .with(user(stranger))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new UpdateProfileRequest("Ghost", null))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("urn:food-delivery:not-found"));
    }
}