/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.repository.UserRepository;
import ru.fooddelivery.establishment.entity.MenuItem;
import ru.fooddelivery.establishment.repository.MenuItemRepository;
import ru.fooddelivery.establishment.service.EstablishmentAccess;
import ru.fooddelivery.establishment.service.EstablishmentService;
import ru.fooddelivery.order.dto.*;
import ru.fooddelivery.order.entity.Order;
import ru.fooddelivery.order.entity.OrderStatusHistory;
import ru.fooddelivery.order.mapper.OrderMapper;
import ru.fooddelivery.order.repository.OrderRepository;
import ru.fooddelivery.order.repository.OrderStatusHistoryRepository;
import ru.fooddelivery.order.spec.OrderSpecification;
import ru.fooddelivery.shared.dto.PageResponse;
import ru.fooddelivery.shared.exception.InvalidRequestException;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;
import ru.fooddelivery.shared.service.AddressService;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private static final BigDecimal MAX_TOTAL = new BigDecimal("99999999.99");
    private static final int MAX_LINE_QUANTITY = 50;

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final MenuItemRepository menuItemRepository;
    private final UserRepository userRepository;
    private final EstablishmentService establishmentService;
    private final EstablishmentAccess establishmentAccess;
    private final AddressService addressService;
    private final OrderAccess orderAccess;
    private final OrderMapper mapper;

    @Transactional
    public OrderResponse create(Long customerId, CreateOrderRequest request) {
        User customer = userRepository.getReferenceById(customerId);
        Order order = new Order();
        order.setCustomer(customer);
        order.setEstablishment(establishmentService.findActive(request.establishmentId()));
        order.setAddress(addressService.findOrCreate(request.address()));

        Map<Long, Integer> quantities = new LinkedHashMap<>();
        request.items().forEach(item -> quantities.merge(item.menuItemId(), item.quantity(), Integer::sum));

        Map<Long, MenuItem> menuItems = menuItemRepository.findAllById(quantities.keySet()).stream()
                .collect(Collectors.toMap(MenuItem::getId, Function.identity()));

        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            Long menuItemId = entry.getKey();
            int quantity = entry.getValue();
            if (quantity > MAX_LINE_QUANTITY) {
                throw new InvalidRequestException("Menu item quantity exceeds the limit: " + menuItemId);
            }
            MenuItem menuItem = menuItems.get(menuItemId);
            if (menuItem == null || !menuItem.isAvailable()
                    || !menuItem.getEstablishment().getId().equals(request.establishmentId())) {
                throw new InvalidRequestException("Menu item is not available: " + menuItemId);
            }
            order.addItem(menuItem, quantity);
            total = total.add(menuItem.getPrice().multiply(BigDecimal.valueOf(quantity)));
        }
        if (total.compareTo(MAX_TOTAL) > 0) {
            throw new InvalidRequestException("Order total is too large");
        }
        order.setTotalPrice(total);

        orderRepository.save(order);
        historyRepository.save(new OrderStatusHistory(order, customer));
        log.info("Created order id={} customerId={} total={}", order.getId(), customerId, total);
        return mapper.toResponse(order);
    }

    public PageResponse<OrderSummaryResponse> getCustomerOrders(Long customerId, Pageable pageable) {
        return PageResponse.from(orderRepository.findByCustomerId(customerId, pageable), mapper::toSummary);
    }

    public PageResponse<OrderSummaryResponse> getEstablishmentOrders(
            Long establishmentId,
            SecurityUser user,
            OrderFilterRequest filter,
            Pageable pageable
    ) {
        establishmentAccess.requireManager(user, establishmentId);

        Specification<Order> spec = OrderSpecification.hasEstablishmentId(establishmentId)
                .and(OrderSpecification.hasStatus(filter.status()))
                .and(OrderSpecification.hasMinPrice(filter.minPrice()))
                .and(OrderSpecification.hasMaxPrice(filter.maxPrice()))
                .and(OrderSpecification.createdAfter(filter.createdAfter()))
                .and(OrderSpecification.createdBefore(filter.createdBefore()));

        return PageResponse.from(orderRepository.findAll(spec, pageable), mapper::toSummary);
    }

    public OrderResponse getOne(Long orderId, SecurityUser user) {
        return mapper.toResponse(findVisible(orderId, user));
    }

    public List<OrderHistoryResponse> getHistory(Long orderId, SecurityUser user) {
        findVisible(orderId, user);
        return historyRepository.findByOrderIdOrderByChangedAtAscIdAsc(orderId).stream()
                .map(mapper::toHistoryResponse)
                .toList();
    }

    private Order findVisible(Long orderId, SecurityUser user) {
        Order order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        orderAccess.requireView(user, order);
        return order;
    }
}
