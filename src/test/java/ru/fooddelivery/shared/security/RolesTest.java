/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.shared.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import ru.fooddelivery.admin.controller.AdminUserController;
import ru.fooddelivery.delivery.controller.CourierController;
import ru.fooddelivery.establishment.controller.EstablishmentController;
import ru.fooddelivery.establishment.controller.MenuController;
import ru.fooddelivery.order.controller.OrderController;
import ru.fooddelivery.order.controller.OrderStatusController;
import ru.fooddelivery.user.controller.ProfileController;

/**
 * Drift guard for the D3 deviation: controllers carry plain role literals in
 * {@code @PreAuthorize} instead of SpEL {@code T(Roles.X)} references. This test
 * pins every literal used in annotations to a {@link Roles} constant so a typo or
 * a renamed role fails the build.
 */
class RolesTest {

    private static final Pattern HAS_ROLE = Pattern.compile("hasRole\\('([A-Z_]+)'\\)");

    private static final List<Class<?>> CONTROLLERS = List.of(
            AdminUserController.class,
            CourierController.class,
            EstablishmentController.class,
            MenuController.class,
            OrderController.class,
            OrderStatusController.class,
            ProfileController.class);

    private static List<String> preAuthorizeLiterals(Class<?> controller) {
        List<Annotation> annotations = new ArrayList<>(List.of(controller.getAnnotations()));
        for (var method : controller.getDeclaredMethods()) {
            annotations.addAll(List.of(method.getAnnotations()));
        }
        List<String> literals = new ArrayList<>();
        for (var annotation : annotations) {
            if (annotation instanceof PreAuthorize preAuthorize) {
                Matcher matcher = HAS_ROLE.matcher(preAuthorize.value());
                while (matcher.find()) {
                    literals.add(matcher.group(1));
                }
            }
        }
        return literals;
    }

    @Test
    void shouldUseOnlyKnownRoles_whenPreAuthorizeLiteralsAppear() {
        Set<String> known = Set.of(Roles.CUSTOMER, Roles.COURIER, Roles.ESTABLISHMENT_ADMIN, Roles.ADMIN);

        List<String> found = CONTROLLERS.stream()
                .flatMap(controller -> preAuthorizeLiterals(controller).stream())
                .toList();

        assertThat(found).isNotEmpty();
        assertThat(known).containsAll(found);
        assertThat(found).contains(Roles.CUSTOMER, Roles.COURIER, Roles.ADMIN);
    }
}