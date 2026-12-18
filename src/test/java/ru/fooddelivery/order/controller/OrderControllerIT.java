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
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.auth.config.SecurityFilterChainConfig;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.auth.mapper.UserMapperImpl;
import ru.fooddelivery.order.dto.CreateOrderRequest;
import ru.fooddelivery.order.dto.OrderItemRequest;
import ru.fooddelivery.order.dto.OrderItemResponse;
import ru.fooddelivery.order.dto.OrderResponse;
import ru.fooddelivery.order.entity.OrderStatus;
import ru.fooddelivery.order.service.OrderService;
import ru.fooddelivery.shared.dto.AddressDto;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(OrderController.class)
@Import({SecurityFilterChainConfig.class, UserMapperImpl.class})
@RequiredArgsConstructor
class OrderControllerIT {

    @MockitoBean
    private final OrderService orderService;

    private final MockMvc mockMvc;

    private final ObjectMapper objectMapper;

    private static SecurityUser customer() {
        return new SecurityUser(10L, "customer@example.com", "Customer", null, null,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));
    }

    @Test
    void shouldReturn401_whenAnonymousRequestsOrders() throws Exception {
        mockMvc.perform(get("/orders"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturn400Validation_whenItemsAreEmpty() throws Exception {
        var request = new CreateOrderRequest(1L, new AddressDto("Springfield", "Main St", "1"), List.of());

        mockMvc.perform(post("/orders")
                .with(csrf())
                .with(user(customer()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", startsWith("application/problem+json")))
                .andExpect(jsonPath("$.type").value("urn:food-delivery:validation-failed"))
                .andExpect(jsonPath("$.invalidParams").isArray());
    }

    @Test
    void shouldReturn400Validation_whenQuantityIsBelowMinimum() throws Exception {
        var request = new CreateOrderRequest(1L, new AddressDto("Springfield", "Main St", "1"),
                List.of(new OrderItemRequest(1L, 0)));

        mockMvc.perform(post("/orders")
                .with(csrf())
                .with(user(customer()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("urn:food-delivery:validation-failed"))
                .andExpect(jsonPath("$.invalidParams[?(@.name == 'items[0].quantity')]").exists());
    }

    @Test
    void shouldReturn201_whenRequestIsValid() throws Exception {
        var request = new CreateOrderRequest(1L, new AddressDto("Springfield", "Main St", "1"),
                List.of(new OrderItemRequest(1L, 2)));
        var expected = new OrderResponse(5L, 10L, null, 1L, request.address(), OrderStatus.CREATED,
                new BigDecimal("19.98"), null,
                List.of(new OrderItemResponse(1L, "Burger", 2, new BigDecimal("9.99"))));
        when(orderService.create(eq(10L), any(CreateOrderRequest.class))).thenReturn(expected);

        mockMvc.perform(post("/orders")
                .with(csrf())
                .with(user(customer()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().json(objectMapper.writeValueAsString(expected), JsonCompareMode.STRICT));
    }

    @Test
    void shouldReturn404_whenOrderIsMissing() throws Exception {
        when(orderService.getOne(eq(404L), any(SecurityUser.class))).thenAnswer(invocation -> {
            throw new ResourceNotFoundException("Order not found: 404");
        });

        mockMvc.perform(get("/orders/404").with(user(customer())))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Content-Type", startsWith("application/problem+json")))
                .andExpect(jsonPath("$.type").value("urn:food-delivery:not-found"))
                .andExpect(jsonPath("$.title").value("Resource Not Found"));
    }

    @Test
    void shouldReturn403_whenUserHasNoAccessToOrder() throws Exception {
        when(orderService.getOne(eq(6L), any(SecurityUser.class))).thenAnswer(invocation -> {
            throw new AccessDeniedException("No access to this order");
        });

        mockMvc.perform(get("/orders/6").with(user(customer())))
                .andExpect(status().isForbidden())
                .andExpect(header().string("Content-Type", startsWith("application/problem+json")))
                .andExpect(jsonPath("$.type").value("urn:food-delivery:access-denied"))
                .andExpect(jsonPath("$.title").value("Access Denied"));
    }
}