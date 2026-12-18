/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.fooddelivery.establishment.entity.Establishment;

import java.util.Optional;

public interface EstablishmentRepository extends JpaRepository<Establishment, Long> {

    @EntityGraph(attributePaths = { "type", "address" })
    Page<Establishment> findByActiveTrue(Pageable pageable);

    @EntityGraph(attributePaths = { "type", "address" })
    Optional<Establishment> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = { "type", "address" })
    Page<Establishment> findByActiveTrueAndTypeName(String typeName, Pageable pageable);

    @Query(value = """
            SELECT EXISTS (SELECT 1 FROM establishment_admins
                           WHERE establishment_id = :establishmentId AND user_id = :userId)
            """, nativeQuery = true)
    boolean isAdmin(@Param("establishmentId") Long establishmentId, @Param("userId") Long userId);

    @Modifying
    @Query(value = """
            INSERT INTO establishment_admins (establishment_id, user_id)
            VALUES (:establishmentId, :userId)
            ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    void addAdmin(@Param("establishmentId") Long establishmentId, @Param("userId") Long userId);
}
