/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.establishment.repository.EstablishmentRepository;
import ru.fooddelivery.shared.security.Roles;

@Component
@RequiredArgsConstructor
public class EstablishmentAccess {

    private final EstablishmentRepository establishmentRepository;

    public boolean manages(SecurityUser user, Long establishmentId) {
        return user.hasRole(Roles.ADMIN)
                || user.hasRole(Roles.ESTABLISHMENT_ADMIN)
                && establishmentRepository.isAdmin(establishmentId, user.getId());
    }

    public void requireManager(SecurityUser user, Long establishmentId) {
        if (!manages(user, establishmentId)) {
            throw new AccessDeniedException("Not a manager of this establishment");
        }
    }
}
