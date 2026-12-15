/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.dto;

import java.util.List;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotNull;

public record UserResponse(
        @NotNull Long id,
        @NotNull String email,
        @NotNull String name,
        @Nullable String imageUrl,
        @NotNull List<String> roles) {
}
