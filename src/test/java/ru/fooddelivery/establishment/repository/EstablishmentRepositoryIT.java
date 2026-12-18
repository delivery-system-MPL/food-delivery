/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.repository.UserRepository;
import ru.fooddelivery.establishment.entity.Establishment;
import ru.fooddelivery.shared.entity.Address;
import ru.fooddelivery.shared.test.BaseJpaTest;

@RequiredArgsConstructor
class EstablishmentRepositoryIT extends BaseJpaTest {

    private final TestEntityManager entityManager;
    private final EstablishmentRepository establishmentRepository;
    private final EstablishmentTypeRepository typeRepository;
    private final UserRepository userRepository;
    private final JdbcTemplate jdbcTemplate;

    private User user(String prefix) {
        var user = new User();
        user.setEmail(prefix + "." + UUID.randomUUID() + "@example.com");
        user.setPasswordHash("{bcrypt}hashed");
        user.setName("Test " + prefix);
        return userRepository.saveAndFlush(user);
    }

    private Address address() {
        Long id = jdbcTemplate.queryForObject(
                "INSERT INTO addresses (city, street, house) VALUES (?, 'Main St', '10') RETURNING id",
                Long.class, "Springfield-" + UUID.randomUUID());
        return entityManager.find(Address.class, id);
    }

    private Establishment establishment(String name, boolean active) {
        var establishment = new Establishment();
        establishment.setType(typeRepository.findByName("CAFE").orElseThrow());
        establishment.setName(name);
        establishment.setPhone("+1-555-0100");
        establishment.setAddress(address());
        establishment.setActive(active);
        return establishmentRepository.saveAndFlush(establishment);
    }

    @Test
    void shouldCheckMembership_whenQueryingIsAdmin() {
        var manager = user("manager");
        var stranger = user("stranger");
        var establishment = establishment("admin-check", true);

        assertFalse(establishmentRepository.isAdmin(establishment.getId(), manager.getId()));

        establishmentRepository.addAdmin(establishment.getId(), manager.getId());

        assertTrue(establishmentRepository.isAdmin(establishment.getId(), manager.getId()));
        assertFalse(establishmentRepository.isAdmin(establishment.getId(), stranger.getId()));
    }

    @Test
    void shouldStayIdempotent_whenAddingSameAdminTwice() {
        var manager = user("double-admin");
        var establishment = establishment("double-admin-check", true);

        establishmentRepository.addAdmin(establishment.getId(), manager.getId());
        establishmentRepository.addAdmin(establishment.getId(), manager.getId());

        assertTrue(establishmentRepository.isAdmin(establishment.getId(), manager.getId()));
        Long count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM establishment_admins WHERE establishment_id = ? AND user_id = ?",
                Long.class, establishment.getId(), manager.getId());
        assertEquals(1, count);
    }

    @Test
    void shouldExcludeInactive_whenFindingActive() {
        establishment("active-1", true);
        establishment("inactive-1", false);

        var page = establishmentRepository.findByActiveTrue(PageRequest.of(0, 10));

        assertTrue(page.getContent().stream().anyMatch(e -> "active-1".equals(e.getName())));
        assertFalse(page.getContent().stream().anyMatch(e -> "inactive-1".equals(e.getName())));
    }

    @Test
    void shouldMatchTypeNameExactly_whenFilteringByType() {
        establishment("typed-1", true);

        assertEquals(1, establishmentRepository.findByActiveTrueAndTypeName("CAFE", PageRequest.of(0, 10))
                .getTotalElements());
        assertEquals(0, establishmentRepository.findByActiveTrueAndTypeName("cafe", PageRequest.of(0, 10))
                .getTotalElements());
    }

    @Test
    void shouldPopulateTypeAndAddress_whenFindWithDetailsById() {
        var establishment = establishment("details-1", true);
        entityManager.clear();

        var found = establishmentRepository.findWithDetailsById(establishment.getId()).orElseThrow();

        assertEquals("CAFE", found.getType().getName());
        assertTrue(found.getAddress().getCity().startsWith("Springfield-"));
    }
}