/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.entity.UserRole;
import ru.fooddelivery.auth.mapper.UserMapper;
import ru.fooddelivery.auth.mapper.UserMapperImpl;
import ru.fooddelivery.auth.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class JpaUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @Spy
    private UserMapper userMapper = new UserMapperImpl();

    @InjectMocks
    private JpaUserDetailsService userDetailsService;

    @Test
    void shouldReturnSecurityUser_whenEmailExistsIgnoringCase() {
        var role = new UserRole();
        role.setName("CUSTOMER");
        var user = new User();
        user.setId(5L);
        user.setEmail("existing@example.com");
        user.setPasswordHash("{bcrypt}hashed");
        user.setName("Existing User");
        user.addRole(role);
        when(userRepository.findByEmail("existing@example.com")).thenReturn(Optional.of(user));

        var result = userDetailsService.loadUserByUsername("ExIsTiNg@Example.COM");

        verify(userRepository).findByEmail("existing@example.com");
        assertEquals(5L, result.getId());
        assertEquals("existing@example.com", result.getUsername());
        assertEquals("Existing User", result.getName());
        assertEquals("{bcrypt}hashed", result.getPassword());
        assertEquals(List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), List.copyOf(result.getAuthorities()));
    }

    @Test
    void shouldThrowUsernameNotFound_whenEmailIsUnknown() {
        when(userRepository.findByEmail("ghost@example.com")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("ghost@example.com"));
    }
}
