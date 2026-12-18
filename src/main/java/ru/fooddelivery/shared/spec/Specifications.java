/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.shared.spec;

import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

public final class Specifications {

    public static <T> Specification<T> containsIgnoreCase(String property, String value) {
        return (root, query, cb) -> {
            if (value == null || value.isBlank()) {
                return null;
            }
            String escaped = value.toLowerCase(Locale.ROOT)
                    .replace("\\", "\\\\")
                    .replace("%", "\\%")
                    .replace("_", "\\_");
            return cb.like(cb.lower(root.get(property)), "%" + escaped + "%", '\\');
        };
    }

    private Specifications() {
    }
}