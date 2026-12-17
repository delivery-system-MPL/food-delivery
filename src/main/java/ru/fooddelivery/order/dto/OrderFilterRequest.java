package ru.fooddelivery.order.dto;

import ru.fooddelivery.order.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record OrderFilterRequest(
        OrderStatus status,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        OffsetDateTime createdAfter,
        OffsetDateTime createdBefore
) {


}
