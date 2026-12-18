/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.delivery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import ru.fooddelivery.order.dto.OrderResponse;
import ru.fooddelivery.order.entity.Order;
import ru.fooddelivery.order.entity.OrderStatus;
import ru.fooddelivery.order.mapper.OrderMapper;
import ru.fooddelivery.order.repository.OrderRepository;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;
import ru.fooddelivery.shared.exception.StateConflictException;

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

    @Test
    void shouldReturnMappedOrder_whenAcceptSucceeds() {
        var order = new Order();
        var expected = new OrderResponse(1L, 10L, 2L, 3L, null, OrderStatus.READY_FOR_PICKUP,
                new BigDecimal("9.99"), null, List.of());
        when(orderRepository.assignCourier(1L, 2L)).thenReturn(1);
        when(orderRepository.findWithDetailsById(1L)).thenReturn(Optional.of(order));
        when(orderMapper.toResponse(order)).thenReturn(expected);

        var result = courierService.accept(1L, 2L);

        assertThat(result).isSameAs(expected);
        verify(orderMapper).toResponse(order);
    }

    @Test
    void shouldStripClientSort_whenGetAvailable() {
        var sorted = PageRequest.of(2, 5, Sort.by(Sort.Direction.ASC, "createdAt"));
        when(orderRepository.findAvailableForCourier(any())).thenReturn(new PageImpl<>(List.of()));

        courierService.getAvailable(sorted);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(orderRepository).findAvailableForCourier(captor.capture());
        var unsorted = captor.getValue();
        assertThat(unsorted.getPageNumber()).isEqualTo(2);
        assertThat(unsorted.getPageSize()).isEqualTo(5);
        assertThat(unsorted.getSort().isUnsorted()).isTrue();
    }
}
