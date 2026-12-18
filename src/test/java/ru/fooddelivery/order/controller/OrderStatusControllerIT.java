/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.controller;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.auth.config.SecurityFilterChainConfig;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.auth.mapper.UserMapperImpl;
import ru.fooddelivery.order.dto.OrderResponse;
import ru.fooddelivery.order.entity.OrderStatus;
import ru.fooddelivery.order.service.OrderStatusService;
import ru.fooddelivery.shared.dto.AddressDto;
import ru.fooddelivery.shared.exception.StateConflictException;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(OrderStatusController.class)
@Import({SecurityFilterChainConfig.class, UserMapperImpl.class})
@RequiredArgsConstructor
class OrderStatusControllerIT {

    @MockitoBean
    private final OrderStatusService orderStatusService;

    private final MockMvc mockMvc;

    private final ObjectMapper objectMapper;

    private static SecurityUser manager() {
        return new SecurityUser(30L, "manager@example.com", "Manager", null, null,
                List.of(new SimpleGrantedAuthority("ROLE_ESTABLISHMENT_ADMIN")));
    }

    @Test
    void shouldReturn200_whenStatusChangeSucceeds() throws Exception {
        var expected = new OrderResponse(5L, 10L, null, 1L, new AddressDto("Springfield", "Main St", "1"),
                OrderStatus.CONFIRMED, new BigDecimal("19.98"), null, List.of());
        when(orderStatusService.changeStatus(eq(5L), eq(OrderStatus.CONFIRMED), any(SecurityUser.class)))
                .thenReturn(expected);

        mockMvc.perform(patch("/orders/5/status")
                .with(csrf())
                .with(user(manager()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(expected), JsonCompareMode.STRICT));
    }

    @Test
    void shouldReturn400Validation_whenStatusIsNull() throws Exception {
        mockMvc.perform(patch("/orders/5/status")
                .with(csrf())
                .with(user(manager()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", startsWith("application/problem+json")))
                .andExpect(jsonPath("$.type").value("urn:food-delivery:validation-failed"))
                .andExpect(jsonPath("$.invalidParams").isArray());
    }

    @Test
    void shouldReturn400_whenStatusEnumValueIsUnknown() throws Exception {
        mockMvc.perform(patch("/orders/5/status")
                .with(csrf())
                .with(user(manager()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"NOT_A_STATUS\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"));
    }

    @Test
    void shouldReturn409_whenTransitionIsIllegal() throws Exception {
        when(orderStatusService.changeStatus(eq(5L), any(OrderStatus.class), any(SecurityUser.class)))
                .thenAnswer(invocation -> {
                    throw new StateConflictException("Cannot change status from CREATED to DELIVERED");
                });

        mockMvc.perform(patch("/orders/5/status")
                .with(csrf())
                .with(user(manager()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isConflict())
                .andExpect(header().string("Content-Type", startsWith("application/problem+json")))
                .andExpect(jsonPath("$.type").value("urn:food-delivery:state-conflict"))
                .andExpect(jsonPath("$.title").value("State Conflict"));
    }

    @Test
    void shouldReturn403_whenActorIsNotAllowed() throws Exception {
        when(orderStatusService.changeStatus(eq(5L), any(OrderStatus.class), any(SecurityUser.class)))
                .thenAnswer(invocation -> {
                    throw new AccessDeniedException("Status change is not allowed for this user");
                });

        mockMvc.perform(patch("/orders/5/status")
                .with(csrf())
                .with(user(manager()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.type").value("urn:food-delivery:access-denied"));
    }
}