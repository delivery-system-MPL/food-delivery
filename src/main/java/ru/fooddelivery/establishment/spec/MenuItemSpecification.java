/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */


package ru.fooddelivery.establishment.spec;

import org.springframework.data.jpa.domain.Specification;
import ru.fooddelivery.establishment.entity.MenuItem;
import ru.fooddelivery.shared.spec.Specifications;

import java.math.BigDecimal;

public class MenuItemSpecification {

    public static Specification<MenuItem> hasEstablishmentId(Long establishmentId) {
        return (root, query, cb) ->
                cb.equal(root.get("establishment").get("id"), establishmentId);
    }

    public static Specification<MenuItem> isAvailable() {
        return (root, query, cb) -> cb.isTrue(root.get("available"));
    }

    public static Specification<MenuItem> nameContains(String name) {
        return Specifications.containsIgnoreCase("name", name);
    }

    public static Specification<MenuItem> hasMinPrice(BigDecimal minPrice) {
        return (root, query, cb) -> minPrice == null ? null
                : cb.greaterThanOrEqualTo(root.get("price"), minPrice);
    }

    public static Specification<MenuItem> hasMaxPrice(BigDecimal maxPrice) {
        return (root, query, cb) -> maxPrice == null ? null
                : cb.lessThanOrEqualTo(root.get("price"), maxPrice);
    }
}