/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.repository.UserRepository;
import ru.fooddelivery.establishment.entity.Establishment;
import ru.fooddelivery.establishment.service.EstablishmentAccess;
import ru.fooddelivery.order.entity.Order;
import ru.fooddelivery.order.entity.OrderStatus;
import ru.fooddelivery.order.entity.OrderStatusHistory;
import ru.fooddelivery.order.mapper.OrderMapper;
import ru.fooddelivery.order.repository.OrderRepository;
import ru.fooddelivery.order.repository.OrderStatusHistoryRepository;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;
import ru.fooddelivery.shared.exception.StateConflictException;

@ExtendWith(MockitoExtension.class)
class OrderStatusServiceTest {

    private static final long ORDER_ID = 5L;
    private static final long CUSTOMER_ID = 10L;
    private static final long ESTABLISHMENT_ID = 1L;
    private static final long MANAGER_ID = 30L;
    private static final long COURIER_ID = 20L;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderStatusHistoryRepository historyRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EstablishmentAccess establishmentAccess;

    @Mock
    private OrderAccess orderAccess;

    @Mock
    private OrderMapper mapper;

    @InjectMocks
    private OrderStatusService orderStatusService;

    private static SecurityUser securityUser(long id, String email) {
        return new SecurityUser(id, email, "User " + id, null, null, List.of());
    }

    private static Order order(OrderStatus status, boolean withAssignedCourier) {
        var order = new Order();
        var customer = new User();
        customer.setId(CUSTOMER_ID);
        order.setCustomer(customer);
        var establishment = new Establishment();
        establishment.setId(ESTABLISHMENT_ID);
        order.setEstablishment(establishment);
        if (withAssignedCourier) {
            var courier = new User();
            courier.setId(COURIER_ID);
            order.setCourier(courier);
        }
        order.setStatus(status);
        return order;
    }

    private Order stubOrder(OrderStatus status, boolean withAssignedCourier) {
        var order = order(status, withAssignedCourier);
        when(orderRepository.findWithLockById(ORDER_ID)).thenReturn(Optional.of(order));
        return order;
    }

    static Stream<Arguments> managerTransitions() {
        return Stream.of(
                Arguments.of(OrderStatus.CREATED, OrderStatus.CONFIRMED),
                Arguments.of(OrderStatus.CONFIRMED, OrderStatus.PREPARING),
                Arguments.of(OrderStatus.PREPARING, OrderStatus.READY_FOR_PICKUP));
    }

    static Stream<Arguments> courierTransitions() {
        return Stream.of(
                Arguments.of(OrderStatus.READY_FOR_PICKUP, OrderStatus.ON_THE_WAY),
                Arguments.of(OrderStatus.ON_THE_WAY, OrderStatus.DELIVERED));
    }

    @ParameterizedTest
    @MethodSource("managerTransitions")
    void shouldTransition_whenManagerAdvancesStatus(OrderStatus current, OrderStatus next) {
        var manager = securityUser(MANAGER_ID, "manager@example.com");
        var order = stubOrder(current, false);
        when(establishmentAccess.manages(manager, ESTABLISHMENT_ID)).thenReturn(true);
        when(userRepository.getReferenceById(MANAGER_ID)).thenReturn(new User());

        orderStatusService.changeStatus(ORDER_ID, next, manager);

        assertThat(order.getStatus()).isEqualTo(next);
        ArgumentCaptor<OrderStatusHistory> captor = ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(historyRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(next);
        verify(mapper).toResponse(order);
    }

    @Test
    void shouldCancel_whenManagerCancelsPreparingOrder() {
        var manager = securityUser(MANAGER_ID, "manager@example.com");
        var order = stubOrder(OrderStatus.PREPARING, false);
        when(establishmentAccess.manages(manager, ESTABLISHMENT_ID)).thenReturn(true);
        when(userRepository.getReferenceById(MANAGER_ID)).thenReturn(new User());

        orderStatusService.changeStatus(ORDER_ID, OrderStatus.CANCELLED, manager);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        verify(historyRepository).save(any(OrderStatusHistory.class));
    }

    @Test
    void shouldCancel_whenCustomerCancelsOwnCreatedOrder() {
        var customer = securityUser(CUSTOMER_ID, "customer@example.com");
        var order = stubOrder(OrderStatus.CREATED, false);
        when(userRepository.getReferenceById(CUSTOMER_ID)).thenReturn(new User());

        orderStatusService.changeStatus(ORDER_ID, OrderStatus.CANCELLED, customer);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        ArgumentCaptor<OrderStatusHistory> captor = ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(historyRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void shouldDeny_whenCustomerAdvancesStatus() {
        var customer = securityUser(CUSTOMER_ID, "customer@example.com");
        stubOrder(OrderStatus.CREATED, false);

        assertThatThrownBy(() -> orderStatusService.changeStatus(ORDER_ID, OrderStatus.CONFIRMED, customer))
                .isInstanceOf(AccessDeniedException.class);

        verify(historyRepository, never()).save(any());
    }

    @Test
    void shouldDeny_whenCustomerCancelsNonCreatedOrder() {
        var customer = securityUser(CUSTOMER_ID, "customer@example.com");
        stubOrder(OrderStatus.CONFIRMED, false);

        assertThatThrownBy(() -> orderStatusService.changeStatus(ORDER_ID, OrderStatus.CANCELLED, customer))
                .isInstanceOf(AccessDeniedException.class);

        verify(historyRepository, never()).save(any());
    }

    @ParameterizedTest
    @MethodSource("courierTransitions")
    void shouldTransition_whenAssignedCourierAdvances(OrderStatus current, OrderStatus next) {
        var courier = securityUser(COURIER_ID, "courier@example.com");
        var order = stubOrder(current, true);
        when(userRepository.getReferenceById(COURIER_ID)).thenReturn(new User());

        orderStatusService.changeStatus(ORDER_ID, next, courier);

        assertThat(order.getStatus()).isEqualTo(next);
        verify(historyRepository).save(any(OrderStatusHistory.class));
    }

    @Test
    void shouldDeny_whenUnassignedCourierAdvancesStatus() {
        var courier = securityUser(COURIER_ID, "courier@example.com");
        stubOrder(OrderStatus.READY_FOR_PICKUP, false);

        assertThatThrownBy(() -> orderStatusService.changeStatus(ORDER_ID, OrderStatus.ON_THE_WAY, courier))
                .isInstanceOf(AccessDeniedException.class);

        verify(historyRepository, never()).save(any());
    }

    @Test
    void shouldThrowStateConflict_whenTransitionIsIllegal() {
        var customer = securityUser(CUSTOMER_ID, "customer@example.com");
        stubOrder(OrderStatus.CREATED, false);

        assertThatThrownBy(() -> orderStatusService.changeStatus(ORDER_ID, OrderStatus.DELIVERED, customer))
                .isInstanceOf(StateConflictException.class);

        verify(historyRepository, never()).save(any());
    }

    @Test
    void shouldThrowNotFound_whenOrderIsMissing() {
        when(orderRepository.findWithLockById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderStatusService.changeStatus(999L, OrderStatus.CONFIRMED,
                securityUser(MANAGER_ID, "manager@example.com")))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(historyRepository, never()).save(any());
    }
}