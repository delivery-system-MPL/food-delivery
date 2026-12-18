/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.controller;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.auth.config.SecurityFilterChainConfig;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.auth.mapper.UserMapperImpl;
import ru.fooddelivery.establishment.dto.MenuItemRequest;
import ru.fooddelivery.establishment.service.MenuService;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(MenuController.class)
@Import({SecurityFilterChainConfig.class, UserMapperImpl.class})
@RequiredArgsConstructor
class MenuControllerIT {

    @MockitoBean
    private final MenuService menuService;

    private final MockMvc mockMvc;

    private final ObjectMapper objectMapper;

    private static SecurityUser manager() {
        return new SecurityUser(30L, "manager@example.com", "Manager", null, null,
                List.of(new SimpleGrantedAuthority("ROLE_ESTABLISHMENT_ADMIN")));
    }

    @Test
    void shouldReturn401_whenAnonymousCreatesMenuItem() throws Exception {
        mockMvc.perform(post("/establishments/1/menu")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Burger\",\"price\":9.99}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturn400Validation_whenPriceIsNegative() throws Exception {
        var request = new MenuItemRequest("Burger", null, new BigDecimal("-1.00"), null, null);

        mockMvc.perform(post("/establishments/1/menu")
                .with(csrf())
                .with(user(manager()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", startsWith("application/problem+json")))
                .andExpect(jsonPath("$.type").value("urn:food-delivery:validation-failed"))
                .andExpect(jsonPath("$.invalidParams[?(@.name == 'price')]").exists());
    }

    @Test
    void shouldReturn404_whenMenuItemIsMissingOnUpdate() throws Exception {
        var request = new MenuItemRequest("Burger", null, new BigDecimal("9.99"), null, null);
        when(menuService.update(eq(404L), any(MenuItemRequest.class), any(SecurityUser.class)))
                .thenAnswer(invocation -> {
                    throw new ResourceNotFoundException("Menu item not found: 404");
                });

        mockMvc.perform(put("/menu-items/404")
                .with(csrf())
                .with(user(manager()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("urn:food-delivery:not-found"));
    }

    @Test
    void shouldReturn403_whenUserIsNotManager() throws Exception {
        doThrow(new AccessDeniedException("Not a manager of this establishment"))
                .when(menuService).remove(eq(7L), any(SecurityUser.class));

        mockMvc.perform(delete("/menu-items/7")
                .with(csrf())
                .with(user(manager())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.type").value("urn:food-delivery:access-denied"));
    }

    @Test
    void shouldReturn204_whenManagerRemovesMenuItem() throws Exception {
        mockMvc.perform(delete("/menu-items/7")
                .with(csrf())
                .with(user(manager())))
                .andExpect(status().isNoContent());
    }
}