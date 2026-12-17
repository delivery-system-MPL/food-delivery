/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.dto;

import ru.fooddelivery.order.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record OrderFilterRequest(
        OrderStatus status,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        OffsetDateTime createdAfter,
        OffsetDateTime createdBefore) {

}
