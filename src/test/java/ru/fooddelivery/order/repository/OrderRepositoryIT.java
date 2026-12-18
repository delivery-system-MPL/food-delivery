/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.JdbcTemplate;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.repository.UserRepository;
import ru.fooddelivery.establishment.entity.Establishment;
import ru.fooddelivery.establishment.entity.MenuItem;
import ru.fooddelivery.establishment.repository.EstablishmentRepository;
import ru.fooddelivery.establishment.repository.EstablishmentTypeRepository;
import ru.fooddelivery.order.entity.Order;
import ru.fooddelivery.order.entity.OrderStatus;
import ru.fooddelivery.order.spec.OrderSpecification;
import ru.fooddelivery.shared.entity.Address;
import ru.fooddelivery.shared.test.BaseJpaTest;

@RequiredArgsConstructor
class OrderRepositoryIT extends BaseJpaTest {

    private final TestEntityManager entityManager;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final EstablishmentRepository establishmentRepository;
    private final EstablishmentTypeRepository typeRepository;
    private final JdbcTemplate jdbcTemplate;

    private User user(String prefix) {
        var user = new User();
        user.setEmail(prefix + "." + UUID.randomUUID() + "@example.com");
        user.setPasswordHash("{bcrypt}hashed");
        user.setName("Test " + prefix);
        return userRepository.saveAndFlush(user);
    }

    private Address address() {
        Long id = jdbcTemplate.queryForObject("""
                INSERT INTO addresses (city, street, house) VALUES (?, 'Main St', '10') RETURNING id
                """, Long.class, "Springfield-" + UUID.randomUUID());
        return entityManager.find(Address.class, id);
    }

    private Establishment establishment(String name) {
        var establishment = new Establishment();
        establishment.setType(typeRepository.findByName("CAFE").orElseThrow());
        establishment.setName(name);
        establishment.setPhone("+1-555-0100");
        establishment.setAddress(address());
        return establishmentRepository.saveAndFlush(establishment);
    }

    private Order order(User customer, Establishment establishment, OrderStatus status, User courier, String total) {
        var order = new Order();
        order.setCustomer(customer);
        order.setEstablishment(establishment);
        order.setAddress(establishment.getAddress());
        order.setStatus(status);
        order.setTotalPrice(new BigDecimal(total));
        if (courier != null) {
            order.setCourier(courier);
        }
        return orderRepository.saveAndFlush(order);
    }

    @Test
    void shouldAssignCourier_whenOrderIsReadyAndUnassigned() {
        var customer = user("customer");
        var courier = user("courier");
        var order = order(customer, establishment("assign-1"), OrderStatus.READY_FOR_PICKUP, null, "10.00");

        int updated = orderRepository.assignCourier(order.getId(), courier.getId());

        assertEquals(1, updated);
        entityManager.clear();
        assertEquals(courier.getId(), orderRepository.findById(order.getId()).orElseThrow().getCourier().getId());
    }

    @Test
    void shouldNotAssign_whenCourierIsAlreadyAssigned() {
        var customer = user("customer");
        var courier = user("courier");
        var order = order(customer, establishment("assign-2"), OrderStatus.READY_FOR_PICKUP, courier, "10.00");

        assertEquals(0, orderRepository.assignCourier(order.getId(), courier.getId()));

        entityManager.clear();
        assertEquals(courier.getId(), orderRepository.findById(order.getId()).orElseThrow().getCourier().getId());
    }

    @Test
    void shouldNotAssign_whenOrderIsNotReadyForPickup() {
        var customer = user("customer");
        var courier = user("courier");
        var order = order(customer, establishment("assign-3"), OrderStatus.CONFIRMED, null, "10.00");

        assertEquals(0, orderRepository.assignCourier(order.getId(), courier.getId()));

        entityManager.clear();
        assertNull(orderRepository.findById(order.getId()).orElseThrow().getCourier());
    }

    @Test
    void shouldFindOnlyReadyUnassigned_whenListingAvailableOrders() {
        var customer = user("customer");
        var courier = user("courier");
        var establishment = establishment("available-1");
        order(customer, establishment, OrderStatus.READY_FOR_PICKUP, null, "10.00");
        order(customer, establishment, OrderStatus.READY_FOR_PICKUP, courier, "11.00");
        order(customer, establishment, OrderStatus.CREATED, null, "12.00");
        order(customer, establishment, OrderStatus.DELIVERED, null, "13.00");
        order(customer, establishment, OrderStatus.READY_FOR_PICKUP, null, "14.00");
        order(customer, establishment, OrderStatus.READY_FOR_PICKUP, null, "15.00");

        Pageable page = PageRequest.of(0, 2);
        var available = orderRepository.findAvailableForCourier(page);

        assertEquals(3, available.getTotalElements());
        assertEquals(2, available.getContent().size());
        assertTrue(available.getContent().stream()
                .allMatch(o -> o.getStatus() == OrderStatus.READY_FOR_PICKUP && o.getCourier() == null));
    }

    @Test
    void shouldPopulateDetailsGraph_whenFindWithDetailsById() {
        var customer = user("customer");
        var establishment = establishment("details-1");
        var menuItem = new MenuItem();
        menuItem.setEstablishment(establishment);
        menuItem.setName("Graph Burger");
        menuItem.setPrice(new BigDecimal("9.99"));
        entityManager.persistAndFlush(menuItem);

        var order = order(customer, establishment, OrderStatus.CREATED, null, "19.98");
        order.addItem(menuItem, 2);
        orderRepository.saveAndFlush(order);
        entityManager.clear();

        var found = orderRepository.findWithDetailsById(order.getId()).orElseThrow();

        assertTrue(found.getAddress().getCity().startsWith("Springfield-"));
        assertEquals(1, found.getItems().size());
        var item = found.getItems().getFirst();
        assertEquals("Graph Burger", item.getMenuItem().getName());
        assertEquals(2, item.getQuantity());
    }

    @Test
    void shouldFetchEstablishmentGraph_whenFindByCustomerIdAndCourierId() {
        var customer = user("customer");
        var courier = user("courier");
        var establishment = establishment("graph-1");
        order(customer, establishment, OrderStatus.CREATED, null, "10.00");
        var onTheWay = order(customer, establishment, OrderStatus.ON_THE_WAY, courier, "11.00");
        entityManager.clear();

        var byCustomer = orderRepository.findByCustomerId(customer.getId(), PageRequest.of(0, 10));
        assertEquals(2, byCustomer.getTotalElements());
        assertTrue(byCustomer.getContent().stream()
                .allMatch(o -> "graph-1".equals(o.getEstablishment().getName())));

        var byCourier = orderRepository.findByCourierId(courier.getId(), PageRequest.of(0, 10));
        assertEquals(1, byCourier.getTotalElements());
        assertEquals(onTheWay.getId(), byCourier.getContent().getFirst().getId());
        assertEquals("graph-1", byCourier.getContent().getFirst().getEstablishment().getName());
    }

    @Test
    void shouldFilterByAllPredicates_whenUsingOrderSpecification() {
        var customer = user("customer");
        var establishment = establishment("spec-1");
        var other = establishment("spec-2");
        var cheap = order(customer, establishment, OrderStatus.CONFIRMED, null, "10.00");
        order(customer, establishment, OrderStatus.PREPARING, null, "50.00");
        order(customer, other, OrderStatus.CONFIRMED, null, "15.00");

        Specification<Order> spec = OrderSpecification.hasEstablishmentId(establishment.getId())
                .and(OrderSpecification.hasStatus(OrderStatus.CONFIRMED))
                .and(OrderSpecification.hasMinPrice(new BigDecimal("5.00")))
                .and(OrderSpecification.hasMaxPrice(new BigDecimal("20.00")));
        var result = orderRepository.findAll(spec, Pageable.unpaged());

        assertEquals(1, result.getTotalElements());
        assertEquals(cheap.getId(), result.getContent().getFirst().getId());
    }

    @Test
    void shouldFilterByCreatedBounds_whenUsingOrderSpecification() {
        var customer = user("customer");
        var establishment = establishment("spec-3");
        order(customer, establishment, OrderStatus.CREATED, null, "10.00");

        var future = OffsetDateTime.now().plusMinutes(5);
        var past = OffsetDateTime.now().minusMinutes(5);

        assertEquals(0, orderRepository.findAll(
                OrderSpecification.createdAfter(future), Pageable.unpaged()).getTotalElements());
        assertEquals(1, orderRepository.findAll(
                OrderSpecification.createdAfter(past), Pageable.unpaged()).getTotalElements());
        assertEquals(0, orderRepository.findAll(
                OrderSpecification.createdBefore(past), Pageable.unpaged()).getTotalElements());
        assertEquals(1, orderRepository.findAll(
                OrderSpecification.createdBefore(future), Pageable.unpaged()).getTotalElements());
    }

    @Test
    void shouldIgnoreNullPredicates_whenSpecBoundsAreNull() {
        var customer = user("customer");
        var establishment = establishment("spec-4");
        order(customer, establishment, OrderStatus.CREATED, null, "10.00");
        order(customer, establishment, OrderStatus.CANCELLED, null, "99.00");

        Specification<Order> spec = OrderSpecification.hasEstablishmentId(establishment.getId())
                .and(OrderSpecification.hasStatus(null))
                .and(OrderSpecification.hasMinPrice(null))
                .and(OrderSpecification.hasMaxPrice(null))
                .and(OrderSpecification.createdAfter(null))
                .and(OrderSpecification.createdBefore(null));
        var result = orderRepository.findAll(spec, Pageable.unpaged());

        assertEquals(2, result.getTotalElements());
    }
}