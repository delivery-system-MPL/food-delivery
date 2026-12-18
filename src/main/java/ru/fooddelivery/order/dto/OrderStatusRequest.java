/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.dto;

import jakarta.validation.constraints.NotNull;
import ru.fooddelivery.order.entity.OrderStatus;

public record OrderStatusRequest(@NotNull OrderStatus status) {
}
