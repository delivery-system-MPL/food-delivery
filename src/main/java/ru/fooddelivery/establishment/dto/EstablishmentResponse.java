/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.dto;

import ru.fooddelivery.shared.dto.AddressDto;

public record EstablishmentResponse(Long id, String type, String name, String description,
                                    AddressDto address, String phone) {
}
