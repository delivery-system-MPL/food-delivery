/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

class SecurityUserTest {

    @Test
    void shouldAddRolePrefix_whenConvertingToAuthority() {
        assertEquals("ROLE_CUSTOMER", SecurityUser.toAuthority("CUSTOMER"));
    }

    @Test
    void shouldBeIdempotent_whenConvertingPrefixedRoleToAuthority() {
        assertEquals("ROLE_CUSTOMER", SecurityUser.toAuthority("ROLE_CUSTOMER"));
    }

    @Test
    void shouldStripRolePrefix_whenConvertingToRoleName() {
        assertEquals("CUSTOMER", SecurityUser.toRoleName("ROLE_CUSTOMER"));
    }

    @Test
    void shouldLeaveUnprefixed_whenConvertingToRoleName() {
        assertEquals("CUSTOMER", SecurityUser.toRoleName("CUSTOMER"));
    }

    @Test
    void shouldRoundTrip_whenConvertingAuthorityAndBack() {
        assertEquals("ADMIN", SecurityUser.toRoleName(SecurityUser.toAuthority("ADMIN")));
    }

    @Test
    void shouldFindRole_whenAuthorityIsPrefixedOrBare() {
        var user = new SecurityUser(1L, "user@example.com", "User", null, "password",
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));

        assertTrue(user.hasRole("CUSTOMER"));
        assertTrue(user.hasRole("ROLE_CUSTOMER"));
        assertFalse(user.hasRole("ADMIN"));
    }

    @Test
    void shouldNullPassword_whenErasingCredentials() {
        var user = new SecurityUser(1L, "user@example.com", "User", null, "password", List.of());

        user.eraseCredentials();

        assertNull(user.getPassword());
    }

    @Test
    void shouldExposeIdentityFields_whenConstructed() {
        var authorities = List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"));
        var user = new SecurityUser(7L, "user@example.com", "User Name", "http://img", "password", authorities);

        assertEquals(7L, user.getId());
        assertEquals("user@example.com", user.getUsername());
        assertEquals("User Name", user.getName());
        assertEquals("http://img", user.getImageUrl());
        assertEquals("password", user.getPassword());
        assertEquals(authorities, user.getAuthorities());
    }
}
