/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.entity;

import jakarta.persistence.Entity;
import lombok.Getter;
import ru.fooddelivery.shared.entity.BaseEntity;

@Getter
@Entity(name = "establishment_types")
public class EstablishmentType extends BaseEntity {

    private String name;
}
