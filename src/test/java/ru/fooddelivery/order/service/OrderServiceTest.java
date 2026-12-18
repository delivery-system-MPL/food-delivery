/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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

import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.repository.UserRepository;
import ru.fooddelivery.establishment.entity.Establishment;
import ru.fooddelivery.establishment.entity.MenuItem;
import ru.fooddelivery.establishment.repository.MenuItemRepository;
import ru.fooddelivery.establishment.service.EstablishmentAccess;
import ru.fooddelivery.establishment.service.EstablishmentService;
import ru.fooddelivery.order.dto.CreateOrderRequest;
import ru.fooddelivery.order.dto.OrderItemRequest;
import ru.fooddelivery.order.entity.Order;
import ru.fooddelivery.order.mapper.OrderMapper;
import ru.fooddelivery.order.repository.OrderRepository;
import ru.fooddelivery.order.repository.OrderStatusHistoryRepository;
import ru.fooddelivery.shared.dto.AddressDto;
import ru.fooddelivery.shared.entity.Address;
import ru.fooddelivery.shared.exception.InvalidRequestException;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;
import ru.fooddelivery.shared.service.AddressService;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderStatusHistoryRepository historyRepository;

    @Mock
    private MenuItemRepository menuItemRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EstablishmentService establishmentService;

    @Mock
    private EstablishmentAccess establishmentAccess;

    @Mock
    private AddressService addressService;

    @Mock
    private OrderAccess orderAccess;

    @Mock
    private OrderMapper mapper;

    @InjectMocks
    private OrderService orderService;

    private static MenuItem menuItem(long id, long establishmentId, boolean available) {
        return menuItem(id, establishmentId, available, "100.00");
    }

    private static MenuItem menuItem(long id, long establishmentId, boolean available, String price) {
        var menuItem = new MenuItem();
        menuItem.setId(id);
        var establishment = new Establishment();
        establishment.setId(establishmentId);
        menuItem.setEstablishment(establishment);
        menuItem.setPrice(new BigDecimal(price));
        menuItem.setAvailable(available);
        return menuItem;
    }

    private static CreateOrderRequest request(OrderItemRequest... items) {
        return new CreateOrderRequest(1L, new AddressDto("Springfield", "Main St", "1"), List.of(items));
    }

    private void stubOrderCreation() {
        var customer = new User();
        customer.setId(10L);
        when(userRepository.getReferenceById(10L)).thenReturn(customer);
        var establishment = new Establishment();
        establishment.setId(1L);
        when(establishmentService.findActive(1L)).thenReturn(establishment);
        when(addressService.findOrCreate(any())).thenReturn(new Address());
    }

    @Test
    void shouldBatchFetchItems_whenCreateOrder() {
        stubOrderCreation();
        when(menuItemRepository.findAllById(any())).thenReturn(List.of(menuItem(1L, 1L, true)));

        orderService.create(10L, request(new OrderItemRequest(1L, 2)));

        verify(menuItemRepository, times(1)).findAllById(any());
        verify(menuItemRepository, never()).findById(any());
    }

    @Test
    void shouldMergeQuantitiesAndSumTotal_whenCreateOrder() {
        stubOrderCreation();
        when(menuItemRepository.findAllById(any())).thenReturn(List.of(menuItem(1L, 1L, true)));

        orderService.create(10L, request(new OrderItemRequest(1L, 2), new OrderItemRequest(1L, 3)));

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        Order saved = captor.getValue();
        assertThat(saved.getTotalPrice()).isEqualByComparingTo("500.00");
        assertThat(saved.getItems()).hasSize(1);
        assertThat(saved.getItems().getFirst().getQuantity()).isEqualTo(5);
    }

    @Test
    void shouldReject_whenMergedQuantityExceedsCap() {
        stubOrderCreation();
        when(menuItemRepository.findAllById(any())).thenReturn(List.of(menuItem(1L, 1L, true)));

        assertThatThrownBy(() -> orderService.create(10L,
                request(new OrderItemRequest(1L, 30), new OrderItemRequest(1L, 30))))
                .isInstanceOf(InvalidRequestException.class);

        verify(orderRepository, never()).save(any());
    }

    @Test
    void shouldReject_whenMenuItemUnavailable() {
        stubOrderCreation();
        when(menuItemRepository.findAllById(any())).thenReturn(List.of(menuItem(1L, 1L, false)));

        assertThatThrownBy(() -> orderService.create(10L, request(new OrderItemRequest(1L, 1))))
                .isInstanceOf(InvalidRequestException.class);

        verify(orderRepository, never()).save(any());
    }

    @Test
    void shouldReject_whenMenuItemFromAnotherEstablishment() {
        stubOrderCreation();
        when(menuItemRepository.findAllById(any())).thenReturn(List.of(menuItem(1L, 99L, true)));

        assertThatThrownBy(() -> orderService.create(10L, request(new OrderItemRequest(1L, 1))))
                .isInstanceOf(InvalidRequestException.class);

        verify(orderRepository, never()).save(any());
    }

    @Test
    void shouldReject_whenMenuItemMissing() {
        stubOrderCreation();
        when(menuItemRepository.findAllById(any())).thenReturn(List.of());

        assertThatThrownBy(() -> orderService.create(10L, request(new OrderItemRequest(1L, 1))))
                .isInstanceOf(InvalidRequestException.class);

        verify(orderRepository, never()).save(any());
    }

    @Test
    void shouldReject_whenOrderTotalExceedsMaximum() {
        stubOrderCreation();
        when(menuItemRepository.findAllById(any()))
                .thenReturn(List.of(menuItem(1L, 1L, true, "2000000.00")));

        assertThatThrownBy(() -> orderService.create(10L, request(new OrderItemRequest(1L, 50))))
                .isInstanceOf(InvalidRequestException.class);

        verify(orderRepository, never()).save(any());
    }

    @Test
    void shouldThrowNotFound_whenGetOneIsMissing() {
        var user = new SecurityUser(10L, "customer@example.com", "Customer", null, null, List.of());
        when(orderRepository.findWithDetailsById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getOne(404L, user))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldLoadWithDetails_whenGetOne() {
        var user = new SecurityUser(10L, "customer@example.com", "Customer", null, null, List.of());
        var order = new Order();
        when(orderRepository.findWithDetailsById(5L)).thenReturn(Optional.of(order));

        orderService.getOne(5L, user);

        verify(orderRepository).findWithDetailsById(5L);
        verify(orderAccess).requireView(any(), any());
    }
}