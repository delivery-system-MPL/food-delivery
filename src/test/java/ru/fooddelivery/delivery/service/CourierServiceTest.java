/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.delivery.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.fooddelivery.order.mapper.OrderMapper;
import ru.fooddelivery.order.repository.OrderRepository;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;
import ru.fooddelivery.shared.exception.StateConflictException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourierServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderMapper orderMapper;

    @InjectMocks
    private CourierService courierService;

    @Test
    void shouldThrowConflict_whenOrderAlreadyTaken() {
        when(orderRepository.assignCourier(1L, 2L)).thenReturn(0);

        assertThatThrownBy(() -> courierService.accept(1L, 2L))
                .isInstanceOf(StateConflictException.class);
    }

    @Test
    void shouldThrowNotFound_whenOrderMissingAfterAssign() {
        when(orderRepository.assignCourier(1L, 2L)).thenReturn(1);
        when(orderRepository.findWithDetailsById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courierService.accept(1L, 2L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
