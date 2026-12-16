/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.fooddelivery.establishment.entity.MenuItem;

import java.util.List;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

    List<MenuItem> findByEstablishmentIdAndAvailableTrueOrderById(Long establishmentId);
}
