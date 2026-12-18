/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.user.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fooddelivery.auth.dto.UserResponse;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.mapper.UserMapper;
import ru.fooddelivery.auth.repository.UserRepository;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;
import ru.fooddelivery.user.dto.UpdateProfileRequest;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProfileService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public UserResponse getProfile(Long userId) {
        return userMapper.toResponse(find(userId));
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = find(userId);
        user.setName(request.name());
        user.setImageUrl(request.imageUrl());
        log.info("Updated profile userId={}", userId);
        return userMapper.toResponse(user);
    }

    private User find(Long userId) {
        return userRepository.findWithRolesById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
    }
}
