/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.dto;

import ru.fooddelivery.order.entity.OrderStatus;
import ru.fooddelivery.shared.dto.AddressDto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record OrderResponse(Long id, Long customerId, Long courierId, Long establishmentId,
        AddressDto address, OrderStatus status, BigDecimal totalPrice,
        OffsetDateTime createdAt, List<OrderItemResponse> items) {
}
