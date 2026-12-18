/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.delivery.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fooddelivery.order.dto.OrderResponse;
import ru.fooddelivery.order.dto.OrderSummaryResponse;
import ru.fooddelivery.order.mapper.OrderMapper;
import ru.fooddelivery.order.repository.OrderRepository;
import ru.fooddelivery.shared.dto.PageResponse;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;
import ru.fooddelivery.shared.exception.StateConflictException;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourierService {

    private final OrderRepository orderRepository;
    private final OrderMapper mapper;

    public PageResponse<OrderSummaryResponse> getAvailable(Pageable pageable) {
        Pageable unsorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        return PageResponse.from(orderRepository.findAvailableForCourier(unsorted), mapper::toSummary);
    }

    public PageResponse<OrderSummaryResponse> getMine(Long courierId, Pageable pageable) {
        return PageResponse.from(orderRepository.findByCourierId(courierId, pageable), mapper::toSummary);
    }

    @Transactional
    public OrderResponse accept(Long orderId, Long courierId) {
        if (orderRepository.assignCourier(orderId, courierId) == 0) {
            throw new StateConflictException("Order is not available: " + orderId);
        }
        log.info("Courier id={} accepted order id={}", courierId, orderId);
        return mapper.toResponse(orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId)));
    }
}
