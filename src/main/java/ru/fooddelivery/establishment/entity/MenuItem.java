/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import ru.fooddelivery.shared.entity.BaseEntity;

import java.math.BigDecimal;

@Getter
@Setter
@Entity(name = "menu_items")
public class MenuItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "establishment_id")
    private Establishment establishment;

    private String name;

    private String description;

    private BigDecimal price;

    private String imageUrl;

    private boolean available = true;
}
