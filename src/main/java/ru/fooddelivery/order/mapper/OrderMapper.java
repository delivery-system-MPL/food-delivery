/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.fooddelivery.order.dto.OrderHistoryResponse;
import ru.fooddelivery.order.dto.OrderItemResponse;
import ru.fooddelivery.order.dto.OrderResponse;
import ru.fooddelivery.order.dto.OrderSummaryResponse;
import ru.fooddelivery.order.entity.Order;
import ru.fooddelivery.order.entity.OrderItem;
import ru.fooddelivery.order.entity.OrderStatusHistory;

@Mapper
public interface OrderMapper {

    @Mapping(target = "customerId", source = "customer.id")
    @Mapping(target = "courierId", source = "courier.id")
    @Mapping(target = "establishmentId", source = "establishment.id")
    OrderResponse toResponse(Order order);

    @Mapping(target = "establishmentName", source = "establishment.name")
    OrderSummaryResponse toSummary(Order order);

    @Mapping(target = "menuItemId", source = "menuItem.id")
    @Mapping(target = "name", source = "menuItem.name")
    OrderItemResponse toItemResponse(OrderItem item);

    @Mapping(target = "changedBy", source = "changedBy.id")
    OrderHistoryResponse toHistoryResponse(OrderStatusHistory history);
}
