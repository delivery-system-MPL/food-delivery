/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.establishment.entity.Establishment;
import ru.fooddelivery.establishment.entity.MenuItem;
import ru.fooddelivery.shared.entity.Address;
import ru.fooddelivery.shared.entity.BaseEntity;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity(name = "orders")
public class Order extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "courier_id")
    private User courier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "establishment_id")
    private Establishment establishment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "address_id")
    private Address address;

    @Enumerated(EnumType.STRING)
    private OrderStatus status = OrderStatus.CREATED;

    private BigDecimal totalPrice;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    public void addItem(MenuItem menuItem, int quantity) {
        items.add(new OrderItem(this, menuItem, quantity, menuItem.getPrice()));
    }

    public boolean isCustomerOf(Long userId) {
        return customer.getId().equals(userId);
    }

    public boolean isAssignedCourier(Long userId) {
        return courier != null && courier.getId().equals(userId);
    }
}
