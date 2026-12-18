/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.dto;

import ru.fooddelivery.order.entity.OrderStatus;

import java.time.OffsetDateTime;

public record OrderHistoryResponse(OrderStatus status, Long changedBy, OffsetDateTime changedAt) {
}
