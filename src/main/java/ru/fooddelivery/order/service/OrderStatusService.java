/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.auth.repository.UserRepository;
import ru.fooddelivery.establishment.service.EstablishmentAccess;
import ru.fooddelivery.order.dto.OrderResponse;
import ru.fooddelivery.order.entity.Order;
import ru.fooddelivery.order.entity.OrderStatus;
import ru.fooddelivery.order.entity.OrderStatusHistory;
import ru.fooddelivery.order.mapper.OrderMapper;
import ru.fooddelivery.order.repository.OrderRepository;
import ru.fooddelivery.order.repository.OrderStatusHistoryRepository;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;
import ru.fooddelivery.shared.exception.StateConflictException;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderStatusService {

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final EstablishmentAccess establishmentAccess;
    private final OrderAccess orderAccess;
    private final OrderMapper mapper;

    @Transactional
    public OrderResponse changeStatus(Long orderId, OrderStatus next, SecurityUser user) {
        Order order = orderRepository.findWithLockById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        orderAccess.requireView(user, order);
        OrderStatus current = order.getStatus();
        if (!current.canTransitionTo(next)) {
            throw new StateConflictException("Cannot change status from " + current + " to " + next);
        }
        requireActor(order, next, user);
        order.setStatus(next);
        historyRepository.save(new OrderStatusHistory(order, userRepository.getReferenceById(user.getId())));
        log.info("Order id={} status {} -> {}", orderId, current, next);
        return mapper.toResponse(order);
    }

    private void requireActor(Order order, OrderStatus next, SecurityUser user) {
        Long establishmentId = order.getEstablishment().getId();
        boolean allowed = switch (next) {
            case CONFIRMED, PREPARING, READY_FOR_PICKUP -> establishmentAccess.manages(user, establishmentId);
            case ON_THE_WAY, DELIVERED ->
                order.getCourier() != null && order.getCourier().getId().equals(user.getId());
            case CANCELLED ->
                order.getStatus() == OrderStatus.CREATED && order.getCustomer().getId().equals(user.getId())
                        || establishmentAccess.manages(user, establishmentId);
            case CREATED -> false;
        };
        if (!allowed) {
            throw new AccessDeniedException("Status change is not allowed for this user");
        }
    }
}
