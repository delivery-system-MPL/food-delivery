/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.fooddelivery.shared.dto.AddressDto;

import java.util.List;

public record CreateOrderRequest(
        @NotNull Long establishmentId,
        @NotNull @Valid AddressDto address,
        @NotEmpty @Size(max = 50) List<@NotNull @Valid OrderItemRequest> items) {
}
