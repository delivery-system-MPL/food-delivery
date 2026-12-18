/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import ru.fooddelivery.admin.repository.UserRoleRepository;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.entity.UserRole;
import ru.fooddelivery.auth.repository.UserRepository;
import ru.fooddelivery.establishment.entity.Establishment;
import ru.fooddelivery.establishment.mapper.EstablishmentMapper;
import ru.fooddelivery.establishment.repository.EstablishmentRepository;
import ru.fooddelivery.establishment.repository.EstablishmentTypeRepository;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;
import ru.fooddelivery.shared.service.AddressService;

@ExtendWith(MockitoExtension.class)
class EstablishmentServiceTest {

    @Mock
    private EstablishmentRepository establishmentRepository;

    @Mock
    private EstablishmentTypeRepository typeRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserRoleRepository userRoleRepository;

    @Mock
    private AddressService addressService;

    @Mock
    private EstablishmentAccess access;

    @Mock
    private EstablishmentMapper mapper;

    @InjectMocks
    private EstablishmentService establishmentService;

    private static User user() {
        var user = new User();
        user.setEmail("admin@example.com");
        user.setPasswordHash("{bcrypt}hashed");
        user.setName("Admin User");
        return user;
    }

    @Test
    void shouldGrantRole_whenAddAdmin() {
        var establishment = new Establishment();
        when(establishmentRepository.findById(1L)).thenReturn(Optional.of(establishment));
        var user = user();
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        var role = new UserRole();
        role.setName("ESTABLISHMENT_ADMIN");
        when(userRoleRepository.findByName("ESTABLISHMENT_ADMIN")).thenReturn(Optional.of(role));

        establishmentService.addAdmin(1L, 2L);

        verify(establishmentRepository).addAdmin(1L, 2L);
        verify(userRepository).save(user);
        assertTrue(user.getRoles().contains(role));
    }

    @Test
    void shouldThrowNotFound_whenUserMissing() {
        var establishment = new Establishment();
        when(establishmentRepository.findById(1L)).thenReturn(Optional.of(establishment));
        when(userRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> establishmentService.addAdmin(1L, 404L));

        verify(establishmentRepository, never()).addAdmin(anyLong(), anyLong());
        verify(userRoleRepository, never()).findByName(anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldUseUnfilteredFinder_whenTypeIsBlank() {
        var pageable = PageRequest.of(0, 20);
        when(establishmentRepository.findByActiveTrue(pageable)).thenReturn(new PageImpl<>(List.of()));

        establishmentService.getAll("   ", pageable);

        verify(establishmentRepository).findByActiveTrue(pageable);
        verify(establishmentRepository, never()).findByActiveTrueAndTypeName(anyString(), any());
    }

    @Test
    void shouldUppercaseType_whenFilteringByType() {
        var pageable = PageRequest.of(0, 20);
        when(establishmentRepository.findByActiveTrueAndTypeName("CAFE", pageable))
                .thenReturn(new PageImpl<>(List.of()));

        establishmentService.getAll(" cafe ", pageable);

        verify(establishmentRepository).findByActiveTrueAndTypeName("CAFE", pageable);
        verify(establishmentRepository, never()).findByActiveTrue(any());
    }
}