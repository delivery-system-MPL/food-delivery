/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.fooddelivery.establishment.entity.EstablishmentType;

import java.util.Optional;

public interface EstablishmentTypeRepository extends JpaRepository<EstablishmentType, Long> {

    Optional<EstablishmentType> findByName(String name);
}
