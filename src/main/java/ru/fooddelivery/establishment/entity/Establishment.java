/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import ru.fooddelivery.shared.entity.Address;
import ru.fooddelivery.shared.entity.BaseEntity;

@Getter
@Setter
@Entity(name = "establishments")
public class Establishment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "type_id")
    private EstablishmentType type;

    private String name;

    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "address")
    private Address address;

    private String phone;

    private boolean active = true;
}
