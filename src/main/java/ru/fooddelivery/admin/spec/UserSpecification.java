/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */


package ru.fooddelivery.admin.spec;

import org.springframework.data.jpa.domain.Specification;
import ru.fooddelivery.auth.entity.User;

import java.util.Locale;

public class UserSpecification {

    public static Specification<User> nameContains(String name) {
        return contains("name", name);
    }

    public static Specification<User> emailContains(String email) {
        return contains("email", email);
    }

    public static Specification<User> isEnabled(Boolean enabled) {
        return (root, query, cb) -> enabled == null ? null
                : cb.equal(root.get("enabled"), enabled);
    }

    public static Specification<User> hasRole(String role) {
        return (root, query, cb) -> role == null || role.isBlank() ? null
                : cb.equal(root.join("roles").get("name"), role.toUpperCase(Locale.ROOT));
    }

    private static Specification<User> contains(String field, String value) {
        return (root, query, cb) -> value == null || value.isBlank() ? null
                : cb.like(cb.lower(root.get(field)), "%" + value.toLowerCase(Locale.ROOT) + "%");
    }
}