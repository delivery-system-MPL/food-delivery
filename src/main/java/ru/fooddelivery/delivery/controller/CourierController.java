/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.delivery.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.delivery.service.CourierService;
import ru.fooddelivery.order.dto.OrderResponse;
import ru.fooddelivery.order.dto.OrderSummaryResponse;
import ru.fooddelivery.shared.dto.PageResponse;

@RestController
@RequestMapping("/courier/orders")
@PreAuthorize("hasRole('COURIER')")
@RequiredArgsConstructor
public class CourierController {

    private final CourierService courierService;

    @GetMapping("/available")
    public PageResponse<OrderSummaryResponse> getAvailable(@PageableDefault(size = 20) Pageable pageable) {
        return courierService.getAvailable(pageable);
    }

    @GetMapping
    public PageResponse<OrderSummaryResponse> getMine(
            @AuthenticationPrincipal SecurityUser user,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return courierService.getMine(user.getId(), pageable);
    }

    @PostMapping("/{id}/accept")
    public OrderResponse accept(@PathVariable("id") Long id, @AuthenticationPrincipal SecurityUser user) {
        return courierService.accept(id, user.getId());
    }
}
