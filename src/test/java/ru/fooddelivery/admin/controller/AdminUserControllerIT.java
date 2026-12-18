/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.admin.controller;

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
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.admin.dto.RolesRequest;
import ru.fooddelivery.admin.service.AdminUserService;
import ru.fooddelivery.auth.config.SecurityFilterChainConfig;
import ru.fooddelivery.auth.dto.UserResponse;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.auth.mapper.UserMapperImpl;
import ru.fooddelivery.shared.exception.StateConflictException;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(AdminUserController.class)
@Import({SecurityFilterChainConfig.class, UserMapperImpl.class})
@RequiredArgsConstructor
class AdminUserControllerIT {

    @MockitoBean
    private final AdminUserService adminUserService;

    private final MockMvc mockMvc;

    private final ObjectMapper objectMapper;

    private static SecurityUser admin() {
        return new SecurityUser(1L, "admin@example.com", "Admin", null, null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    @Test
    void shouldReturn401_whenAnonymousSearchesUsers() throws Exception {
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturn400Validation_whenRolesAreEmpty() throws Exception {
        mockMvc.perform(put("/admin/users/7/roles")
                .with(csrf())
                .with(user(admin()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RolesRequest(Set.of()))))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", startsWith("application/problem+json")))
                .andExpect(jsonPath("$.type").value("urn:food-delivery:validation-failed"))
                .andExpect(jsonPath("$.title").value("Validation Failed"))
                .andExpect(jsonPath("$.invalidParams").isArray());
    }

    @Test
    void shouldReturn200_whenRolesAreChanged() throws Exception {
        var request = new RolesRequest(Set.of("COURIER"));
        var expected = new UserResponse(7L, "user@example.com", "User", null, List.of("COURIER"));
        when(adminUserService.setRoles(eq(7L), any(RolesRequest.class))).thenReturn(expected);

        mockMvc.perform(put("/admin/users/7/roles")
                .with(csrf())
                .with(user(admin()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(expected), JsonCompareMode.STRICT));
    }

    @Test
    void shouldReturn409_whenTargetIsTheLastAdmin() throws Exception {
        when(adminUserService.setRoles(eq(7L), any(RolesRequest.class))).thenAnswer(invocation -> {
            throw new StateConflictException("Cannot remove the last ADMIN role");
        });

        mockMvc.perform(put("/admin/users/7/roles")
                .with(csrf())
                .with(user(admin()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RolesRequest(Set.of("COURIER")))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:food-delivery:state-conflict"));
    }
}