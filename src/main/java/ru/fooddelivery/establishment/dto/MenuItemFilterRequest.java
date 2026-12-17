package ru.fooddelivery.establishment.dto;

import java.math.BigDecimal;

public record MenuItemFilterRequest(
        String name,
        BigDecimal minPrice,
        BigDecimal maxPrice
) {
}