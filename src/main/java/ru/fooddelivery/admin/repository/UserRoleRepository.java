/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.admin.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.fooddelivery.auth.entity.UserRole;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

public interface UserRoleRepository extends JpaRepository<UserRole, Long> {

    Set<UserRole> findByNameIn(Collection<String> names);

    Optional<UserRole> findByName(String name);
}
