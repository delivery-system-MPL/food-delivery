/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.dto;

import java.math.BigDecimal;

public record OrderItemResponse(Long menuItemId, String name, int quantity, BigDecimal unitPrice) {
}
