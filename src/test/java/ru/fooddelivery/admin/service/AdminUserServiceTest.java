/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import ru.fooddelivery.admin.dto.RolesRequest;
import ru.fooddelivery.admin.repository.UserRoleRepository;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.entity.UserRole;
import ru.fooddelivery.auth.mapper.UserMapper;
import ru.fooddelivery.auth.mapper.UserMapperImpl;
import ru.fooddelivery.auth.repository.UserRepository;
import ru.fooddelivery.shared.exception.InvalidRequestException;
import ru.fooddelivery.shared.exception.StateConflictException;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserRoleRepository roleRepository;

    @Spy
    private UserMapper userMapper = new UserMapperImpl();

    @InjectMocks
    private AdminUserService adminUserService;

    private static UserRole role(String name) {
        var role = new UserRole();
        role.setName(name);
        return role;
    }

    private static User userWithRoles(String... roleNames) {
        var user = new User();
        user.setEmail("target@example.com");
        user.setPasswordHash("{bcrypt}hashed");
        user.setName("Target User");
        for (String roleName : roleNames) {
            user.addRole(role(roleName));
        }
        return user;
    }

    @Test
    void shouldThrowStateConflict_whenTargetIsTheLastAdmin() {
        var user = userWithRoles("ADMIN");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(roleRepository.findByNameIn(Set.of("CUSTOMER"))).thenReturn(Set.of(role("CUSTOMER")));
        when(userRepository.countByRoleName("ADMIN")).thenReturn(1L);

        assertThrows(StateConflictException.class,
                () -> adminUserService.setRoles(1L, new RolesRequest(Set.of("CUSTOMER"))));

        assertEquals(1, user.getRoles().size());
        assertEquals("ADMIN", user.getRoles().iterator().next().getName());
    }

    @Test
    void shouldThrowStateConflict_whenStrippingAdminRoleFromTheOnlyAdminHolder() {
        var user = userWithRoles("ADMIN", "COURIER");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(roleRepository.findByNameIn(Set.of("COURIER"))).thenReturn(Set.of(role("COURIER")));
        when(userRepository.countByRoleName("ADMIN")).thenReturn(1L);

        assertThrows(StateConflictException.class,
                () -> adminUserService.setRoles(1L, new RolesRequest(Set.of("COURIER"))));

        assertEquals(2, user.getRoles().size());
    }

    @Test
    void shouldThrowInvalidRequest_whenRoleIsUnknown() {
        var user = userWithRoles("CUSTOMER");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(roleRepository.findByNameIn(Set.of("CUSTOMER", "WIZARD"))).thenReturn(Set.of(role("CUSTOMER")));

        assertThrows(InvalidRequestException.class,
                () -> adminUserService.setRoles(1L, new RolesRequest(Set.of("CUSTOMER", "WIZARD"))));

        assertEquals(1, user.getRoles().size());
        assertEquals("CUSTOMER", user.getRoles().iterator().next().getName());
    }

    @Test
    void shouldAllow_whenAnotherAdminRemains() {
        var user = userWithRoles("ADMIN");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(roleRepository.findByNameIn(Set.of("COURIER"))).thenReturn(Set.of(role("COURIER")));
        when(userRepository.countByRoleName("ADMIN")).thenReturn(2L);

        var result = adminUserService.setRoles(1L, new RolesRequest(Set.of("COURIER")));

        assertEquals(List.of("COURIER"), result.roles());
        assertEquals(1, user.getRoles().size());
        assertEquals("COURIER", user.getRoles().iterator().next().getName());
    }

    @Test
    void shouldAllow_whenTargetIsNotAdmin() {
        var user = userWithRoles("COURIER");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(roleRepository.findByNameIn(Set.of("CUSTOMER"))).thenReturn(Set.of(role("CUSTOMER")));
        when(userRepository.countByRoleName("ADMIN")).thenReturn(1L);

        var result = adminUserService.setRoles(1L, new RolesRequest(Set.of("CUSTOMER")));

        assertEquals(List.of("CUSTOMER"), result.roles());
        assertEquals(1, user.getRoles().size());
        assertEquals("CUSTOMER", user.getRoles().iterator().next().getName());
    }
}