/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.order.dto.*;
import ru.fooddelivery.order.service.OrderService;
import ru.fooddelivery.shared.dto.PageResponse;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public OrderResponse create(@AuthenticationPrincipal SecurityUser user,
            @Valid @RequestBody CreateOrderRequest request) {
        return orderService.create(user.getId(), request);
    }

    @GetMapping("/orders")
    public PageResponse<OrderSummaryResponse> getMine(
            @AuthenticationPrincipal SecurityUser user,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return orderService.getCustomerOrders(user.getId(), pageable);
    }

    @GetMapping("/orders/{id}")
    public OrderResponse getOne(@PathVariable("id") Long id, @AuthenticationPrincipal SecurityUser user) {
        return orderService.getOne(id, user);
    }

    @GetMapping("/orders/{id}/history")
    public List<OrderHistoryResponse> getHistory(@PathVariable("id") Long id,
            @AuthenticationPrincipal SecurityUser user) {
        return orderService.getHistory(id, user);
    }

    @GetMapping("/establishments/{establishmentId}/orders")
    public PageResponse<OrderSummaryResponse> getByEstablishment(
            @PathVariable("establishmentId") Long establishmentId,
            @AuthenticationPrincipal SecurityUser user,
            @ModelAttribute OrderFilterRequest orderFilterRequest,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return orderService.getEstablishmentOrders(
                establishmentId,
                user,
                orderFilterRequest,
                pageable
        );
    }
}
