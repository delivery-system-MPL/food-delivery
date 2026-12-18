/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.shared.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.fooddelivery.shared.entity.Address;

public interface AddressRepository extends JpaRepository<Address, Long> {

    @Modifying
    @Query(value = """
            INSERT INTO addresses (city, street, house)
            VALUES (:city, :street, :house)
            ON CONFLICT (city, street, house) DO NOTHING
            """, nativeQuery = true)
    void insertIfAbsent(@Param("city") String city, @Param("street") String street, @Param("house") String house);

    Address findByCityAndStreetAndHouse(String city, String street, String house);
}
