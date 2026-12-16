/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.dto;

import ru.fooddelivery.order.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record OrderSummaryResponse(Long id, String establishmentName, OrderStatus status,
        BigDecimal totalPrice, OffsetDateTime createdAt) {
}
