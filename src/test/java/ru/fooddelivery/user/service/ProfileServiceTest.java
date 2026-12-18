/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.entity.UserRole;
import ru.fooddelivery.auth.mapper.UserMapperImpl;
import ru.fooddelivery.auth.repository.UserRepository;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;
import ru.fooddelivery.user.dto.UpdateProfileRequest;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock
    private UserRepository userRepository;

    @Spy
    private UserMapperImpl userMapper = new UserMapperImpl();

    @InjectMocks
    private ProfileService profileService;

    private static User user() {
        var role = new UserRole();
        role.setName("CUSTOMER");
        var user = new User();
        user.setId(10L);
        user.setEmail("customer@example.com");
        user.setPasswordHash("{bcrypt}hashed");
        user.setName("Old Name");
        user.setImageUrl("old.png");
        user.addRole(role);
        return user;
    }

    @Test
    void shouldMapProfile_whenGetProfile() {
        when(userRepository.findWithRolesById(10L)).thenReturn(Optional.of(user()));

        var response = profileService.getProfile(10L);

        verify(userRepository).findWithRolesById(10L);
        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.email()).isEqualTo("customer@example.com");
        assertThat(response.name()).isEqualTo("Old Name");
        assertThat(response.imageUrl()).isEqualTo("old.png");
        assertThat(response.roles()).containsExactly("CUSTOMER");
    }

    @Test
    void shouldMutateOnlyNameAndImage_whenUpdateProfile() {
        var user = user();
        when(userRepository.findWithRolesById(10L)).thenReturn(Optional.of(user));

        var response = profileService.updateProfile(10L, new UpdateProfileRequest("New Name", "new.png"));

        assertThat(user.getName()).isEqualTo("New Name");
        assertThat(user.getImageUrl()).isEqualTo("new.png");
        assertThat(user.getEmail()).isEqualTo("customer@example.com");
        assertThat(user.getPasswordHash()).isEqualTo("{bcrypt}hashed");
        assertThat(user.getRoles()).hasSize(1);
        assertThat(response.name()).isEqualTo("New Name");
        assertThat(response.imageUrl()).isEqualTo("new.png");
    }

    @Test
    void shouldThrowNotFound_whenUserIsMissing() {
        when(userRepository.findWithRolesById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> profileService.getProfile(404L))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> profileService.updateProfile(404L, new UpdateProfileRequest("Ghost", null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}