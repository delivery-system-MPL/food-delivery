/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.dto;

import java.math.BigDecimal;

public record MenuItemFilterRequest(
        String name,
        BigDecimal minPrice,
        BigDecimal maxPrice) {
}