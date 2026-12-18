/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import ru.fooddelivery.admin.repository.UserRoleRepository;
import ru.fooddelivery.auth.dto.RegisterRequest;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.entity.UserRole;
import ru.fooddelivery.auth.exception.UserEmailAlreadyTakenException;
import ru.fooddelivery.auth.mapper.UserMapper;
import ru.fooddelivery.auth.mapper.UserMapperImpl;
import ru.fooddelivery.auth.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserRegisterServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserRoleRepository userRoleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Spy
    private UserMapper userMapper = new UserMapperImpl();

    @InjectMocks
    private UserRegisterService userRegisterService;

    @BeforeEach
    void setUp() {
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(
                new MockHttpServletRequest("POST", "http://localhost/auth/register")));
    }

    private UserRole customerRole() {
        var role = new UserRole();
        role.setName("CUSTOMER");
        return role;
    }

    @Test
    void shouldReturnResponse_whenEmailIsAvailable() {
        var request = new RegisterRequest("Mixed.Case@Example.com", "Password123!", "User Name");
        var customerRole = customerRole();
        when(userRepository.existsByEmail("mixed.case@example.com")).thenReturn(false);
        when(userRoleRepository.findByName("CUSTOMER")).thenReturn(Optional.of(customerRole));
        when(passwordEncoder.encode("Password123!")).thenReturn("{bcrypt}encoded");
        when(userRepository.save(any())).thenAnswer(invocation -> {
            var saved = invocation.getArgument(0, User.class);
            saved.setId(1L);
            return saved;
        });

        var result = userRegisterService.register(request);

        assertEquals(1L, result.id());
        assertEquals("mixed.case@example.com", result.email());
        assertEquals("User Name", result.name());
        assertNull(result.imageUrl());
        assertEquals(List.of("CUSTOMER"), result.roles());

        var captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("mixed.case@example.com", captor.getValue().getEmail());
        assertEquals("{bcrypt}encoded", captor.getValue().getPasswordHash());
        assertEquals("User Name", captor.getValue().getName());
        assertTrue(captor.getValue().getRoles().contains(customerRole));
        verify(passwordEncoder).encode("Password123!");
    }

    @Test
    void shouldThrowUserEmailAlreadyTaken_whenEmailIsAlreadyTaken() {
        when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);

        var exception = assertThrows(UserEmailAlreadyTakenException.class,
                () -> userRegisterService.register(new RegisterRequest("taken@example.com", "Password123!", "Taken")));

        assertNull(exception.getCause());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldPreserveCause_whenUniqueConstraintIsViolatedOnSave() {
        when(userRepository.existsByEmail("raced@example.com")).thenReturn(false);
        when(userRoleRepository.findByName("CUSTOMER")).thenReturn(Optional.of(customerRole()));
        when(passwordEncoder.encode("Password123!")).thenReturn("{bcrypt}encoded");
        var cause = new DataIntegrityViolationException("duplicate key value");
        when(userRepository.save(any())).thenThrow(cause);

        var exception = assertThrows(UserEmailAlreadyTakenException.class,
                () -> userRegisterService.register(new RegisterRequest("raced@example.com", "Password123!", "Raced")));

        assertSame(cause, exception.getCause());
    }
}
