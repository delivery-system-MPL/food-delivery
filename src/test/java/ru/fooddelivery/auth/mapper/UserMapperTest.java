/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.entity.UserRole;

class UserMapperTest {

    private final UserMapper mapper = new UserMapperImpl();

    private static UserRole role(String name) {
        var role = new UserRole();
        role.setName(name);
        return role;
    }

    private static User user() {
        var user = new User();
        user.setId(7L);
        user.setEmail("user@example.com");
        user.setPasswordHash("{bcrypt}hashed");
        user.setName("User Name");
        user.setImageUrl("http://img");
        user.addRole(role("CUSTOMER"));
        return user;
    }

    @Test
    void shouldMapSecurityUser_whenUserHasRoles() {
        var security = mapper.toSecurity(user());

        assertEquals(7L, security.getId());
        assertEquals("user@example.com", security.getUsername());
        assertEquals("User Name", security.getName());
        assertEquals("http://img", security.getImageUrl());
        assertEquals("{bcrypt}hashed", security.getPassword());
        assertEquals(List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), List.copyOf(security.getAuthorities()));
    }

    @Test
    void shouldMapEmptyAuthorities_whenUserHasNoRoles() {
        var user = user();
        user.getRoles().clear();

        var security = mapper.toSecurity(user);

        assertTrue(security.getAuthorities().isEmpty());
    }

    @Test
    void shouldReturnNull_whenUserIsNull() {
        assertNull(mapper.toSecurity((User) null));
    }

    @Test
    void shouldMapResponse_whenUserHasRoles() {
        var response = mapper.toResponse(user());

        assertEquals(7L, response.id());
        assertEquals("user@example.com", response.email());
        assertEquals("User Name", response.name());
        assertEquals("http://img", response.imageUrl());
        assertEquals(List.of("CUSTOMER"), response.roles());
    }

    @Test
    void shouldMapResponse_whenPrincipalHasAuthorities() {
        var principal = new SecurityUser(7L, "user@example.com", "User Name", "http://img", "password",
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"), new SimpleGrantedAuthority("ROLE_ADMIN")));

        var response = mapper.toResponse(principal);

        assertEquals(7L, response.id());
        assertEquals("user@example.com", response.email());
        assertEquals("User Name", response.name());
        assertEquals("http://img", response.imageUrl());
        assertEquals(List.of("CUSTOMER", "ADMIN"), response.roles());
    }

    @Test
    void shouldReturnNull_whenPrincipalIsNull() {
        assertNull(mapper.toResponse((SecurityUser) null));
    }

    @Test
    void shouldMapEmptyRoles_whenUserRolesAreEmpty() {
        var user = new User();
        user.setId(1L);
        user.setEmail("bare@example.com");
        user.setPasswordHash("hash");
        user.setName("Bare");
        user.setRoles(Set.of());

        var response = mapper.toResponse(user);

        assertTrue(response.roles().isEmpty());
    }
}
