/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.establishment.service.EstablishmentAccess;
import ru.fooddelivery.order.entity.Order;

@Component
@RequiredArgsConstructor
public class OrderAccess {

    private final EstablishmentAccess establishmentAccess;

    public void requireView(SecurityUser user, Order order) {
        boolean customer = order.getCustomer().getId().equals(user.getId());
        boolean courier = order.getCourier() != null && order.getCourier().getId().equals(user.getId());
        if (!customer && !courier && !establishmentAccess.manages(user, order.getEstablishment().getId())) {
            throw new AccessDeniedException("No access to this order");
        }
    }
}
