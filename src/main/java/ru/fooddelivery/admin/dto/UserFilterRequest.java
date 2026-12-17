/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.admin.dto;

public record UserFilterRequest(
        String name,
        String email,
        Boolean enabled,
        String role) {
}