/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.fooddelivery.shared.dto.AddressDto;

public record EstablishmentRequest(
        @NotBlank String type,
        @NotBlank @Size(max = 150) String name,
        String description,
        @NotNull @Valid AddressDto address,
        @NotBlank @Size(max = 20) String phone) {
}
