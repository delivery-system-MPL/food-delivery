/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.fooddelivery.establishment.dto.EstablishmentResponse;
import ru.fooddelivery.establishment.dto.MenuItemResponse;
import ru.fooddelivery.establishment.entity.Establishment;
import ru.fooddelivery.establishment.entity.MenuItem;

@Mapper
public interface EstablishmentMapper {

    @Mapping(target = "type", source = "type.name")
    EstablishmentResponse toResponse(Establishment establishment);

    MenuItemResponse toMenuItemResponse(MenuItem item);
}
