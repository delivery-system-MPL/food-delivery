/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.fooddelivery.order.entity.Order;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = "establishment")
    Page<Order> findByCustomerId(Long customerId, Pageable pageable);

    @EntityGraph(attributePaths = "establishment")
    Page<Order> findByCourierId(Long courierId, Pageable pageable);

    @EntityGraph(attributePaths = "establishment")
    Page<Order> findByEstablishmentId(Long establishmentId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Order> findWithLockById(Long id);

    @Query(value = """
            SELECT * FROM orders
            WHERE status = 'READY_FOR_PICKUP' AND courier_id IS NULL
            ORDER BY created_at
            """, countQuery = """
            SELECT count(*) FROM orders
            WHERE status = 'READY_FOR_PICKUP' AND courier_id IS NULL
            """, nativeQuery = true)
    Page<Order> findAvailableForCourier(Pageable pageable);

    @Modifying(clearAutomatically = true)
    @Query(value = """
            UPDATE orders SET courier_id = :courierId, updated_at = now()
            WHERE id = :orderId AND status = 'READY_FOR_PICKUP' AND courier_id IS NULL
            """, nativeQuery = true)
    int assignCourier(@Param("orderId") Long orderId, @Param("courierId") Long courierId);
}
