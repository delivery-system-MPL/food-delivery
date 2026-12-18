/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.admin.repository.UserRoleRepository;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.shared.test.BaseJpaTest;

@RequiredArgsConstructor
class UserRepositoryIT extends BaseJpaTest {

    private final TestEntityManager entityManager;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;

    private static User user(String email) {
        var user = new User();
        user.setEmail(email);
        user.setPasswordHash("{bcrypt}hashed");
        user.setName("Test User");
        return user;
    }

    @Test
    void shouldAssignId_whenSavingUser() {
        var saved = userRepository.saveAndFlush(user("saved@example.com"));

        assertNotNull(saved.getId());
    }

    @Test
    void shouldFindByEmail_whenUserExists() {
        userRepository.saveAndFlush(user("findme@example.com"));

        var found = userRepository.findByEmail("findme@example.com");

        assertTrue(found.isPresent());
        assertEquals("findme@example.com", found.orElseThrow().getEmail());
        assertTrue(userRepository.findByEmail("missing@example.com").isEmpty());
    }

    @Test
    void shouldCheckExistence_whenEmailIsOrIsNotRegistered() {
        userRepository.saveAndFlush(user("exists@example.com"));

        assertTrue(userRepository.existsByEmail("exists@example.com"));
        assertFalse(userRepository.existsByEmail("absent@example.com"));
    }

    @Test
    void shouldThrowDataIntegrityViolation_whenEmailIsDuplicate() {
        userRepository.saveAndFlush(user("dup@example.com"));
        var duplicate = user("dup@example.com");

        assertThrows(DataIntegrityViolationException.class, () -> userRepository.saveAndFlush(duplicate));
    }

    @Test
    void shouldPopulateRoles_whenJoinTableIsPersisted() {
        var role = userRoleRepository.findByName("CUSTOMER").orElseThrow();

        var user = user("roles@example.com");
        user.addRole(role);
        var saved = userRepository.saveAndFlush(user);
        entityManager.clear();

        var refetched = userRepository.findById(saved.getId()).orElseThrow();

        assertEquals(1, refetched.getRoles().size());
        assertEquals("CUSTOMER", refetched.getRoles().iterator().next().getName());
    }

    @Test
    void shouldFetchRolesEagerly_whenFindWithRolesById() {
        var role = userRoleRepository.findByName("CUSTOMER").orElseThrow();

        var user = user("eager-roles@example.com");
        user.addRole(role);
        var saved = userRepository.saveAndFlush(user);
        entityManager.clear();

        var found = userRepository.findWithRolesById(saved.getId()).orElseThrow();

        assertEquals(1, found.getRoles().size());
        assertEquals("CUSTOMER", found.getRoles().iterator().next().getName());
    }

    @Test
    void shouldCountRoleHolders_whenCountingByRoleName() {
        var adminRole = userRoleRepository.findByName("ADMIN").orElseThrow();

        var adminUser = user("admin-holder@example.com");
        adminUser.addRole(adminRole);
        userRepository.saveAndFlush(adminUser);

        assertEquals(1, userRepository.countByRoleName("ADMIN"));
        assertEquals(0, userRepository.countByRoleName("COURIER"));
    }
}
