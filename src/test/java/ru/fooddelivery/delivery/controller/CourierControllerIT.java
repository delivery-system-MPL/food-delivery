/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.delivery.controller;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.auth.config.SecurityFilterChainConfig;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.auth.mapper.UserMapperImpl;
import ru.fooddelivery.delivery.service.CourierService;
import ru.fooddelivery.order.dto.OrderResponse;
import ru.fooddelivery.order.entity.OrderStatus;
import ru.fooddelivery.shared.dto.AddressDto;
import ru.fooddelivery.shared.exception.StateConflictException;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(CourierController.class)
@Import({SecurityFilterChainConfig.class, UserMapperImpl.class})
@RequiredArgsConstructor
class CourierControllerIT {

    @MockitoBean
    private final CourierService courierService;

    private final MockMvc mockMvc;

    private final ObjectMapper objectMapper;

    private static SecurityUser courier() {
        return new SecurityUser(20L, "courier@example.com", "Courier", null, null,
                List.of(new SimpleGrantedAuthority("ROLE_COURIER")));
    }

    @Test
    void shouldReturn401_whenAnonymousRequestsAvailableOrders() throws Exception {
        mockMvc.perform(get("/courier/orders/available"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturn200_whenCourierAcceptsOrder() throws Exception {
        var expected = new OrderResponse(5L, 10L, 20L, 1L, new AddressDto("Springfield", "Main St", "1"),
                OrderStatus.READY_FOR_PICKUP, new BigDecimal("19.98"), null, List.of());
        when(courierService.accept(5L, 20L)).thenReturn(expected);

        mockMvc.perform(post("/courier/orders/5/accept")
                .with(csrf())
                .with(user(courier())))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(expected), JsonCompareMode.STRICT));
    }

    @Test
    void shouldReturn409_whenOrderIsNoLongerAvailable() throws Exception {
        when(courierService.accept(anyLong(), anyLong())).thenAnswer(invocation -> {
            throw new StateConflictException("Order is not available: 5");
        });

        mockMvc.perform(post("/courier/orders/5/accept")
                .with(csrf())
                .with(user(courier())))
                .andExpect(status().isConflict())
                .andExpect(header().string("Content-Type", startsWith("application/problem+json")))
                .andExpect(jsonPath("$.type").value("urn:food-delivery:state-conflict"));
    }
}