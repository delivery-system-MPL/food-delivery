package ru.fooddelivery.admin.dto;

public record UserFilterRequest(
        String name,
        String email,
        Boolean enabled,
        String role
) {
}