/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.order.dto.OrderResponse;
import ru.fooddelivery.order.dto.OrderStatusRequest;
import ru.fooddelivery.order.service.OrderStatusService;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderStatusController {

    private final OrderStatusService orderStatusService;

    @PatchMapping("/{id}/status")
    public OrderResponse changeStatus(@PathVariable("id") Long id,
            @Valid @RequestBody OrderStatusRequest request,
            @AuthenticationPrincipal SecurityUser user) {
        return orderStatusService.changeStatus(id, request.status(), user);
    }
}
