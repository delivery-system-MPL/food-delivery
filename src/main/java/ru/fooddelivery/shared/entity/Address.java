/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.shared.entity;

import jakarta.persistence.Entity;
import lombok.Getter;

@Getter
@Entity(name = "addresses")
public class Address extends BaseEntity {

    private String city;

    private String street;

    private String house;
}
