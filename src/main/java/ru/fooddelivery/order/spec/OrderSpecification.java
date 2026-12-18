/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */


package ru.fooddelivery.order.spec;

import org.springframework.data.jpa.domain.Specification;
import ru.fooddelivery.order.entity.Order;
import ru.fooddelivery.order.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class OrderSpecification {

    public static Specification<Order> hasEstablishmentId(Long establishmentId) {
        return (root, query, cb) ->
                cb.equal(root.get("establishment").get("id"), establishmentId);
    }

    public static Specification<Order> hasStatus(OrderStatus status) {
        return (root, query, cb) -> status == null ? null
                : cb.equal(root.get("status"), status);
    }

    public static Specification<Order> hasMinPrice(BigDecimal minPrice) {
        return (root, query, cb) -> minPrice == null ? null
                : cb.greaterThanOrEqualTo(root.get("totalPrice"), minPrice);
    }

    public static Specification<Order> hasMaxPrice(BigDecimal maxPrice) {
        return (root, query, cb) -> maxPrice == null ? null
                : cb.lessThanOrEqualTo(root.get("totalPrice"), maxPrice);
    }

    public static Specification<Order> createdAfter(OffsetDateTime date) {
        return (root, query, cb) -> date == null ? null
                : cb.greaterThanOrEqualTo(root.get("createdAt"), date);
    }

    public static Specification<Order> createdBefore(OffsetDateTime date) {
        return (root, query, cb) -> date == null ? null
                : cb.lessThanOrEqualTo(root.get("createdAt"), date);
    }
}