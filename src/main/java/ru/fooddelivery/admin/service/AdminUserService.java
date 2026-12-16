/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.admin.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fooddelivery.admin.dto.RolesRequest;
import ru.fooddelivery.admin.repository.UserRoleRepository;
import ru.fooddelivery.auth.dto.UserResponse;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.entity.UserRole;
import ru.fooddelivery.auth.mapper.UserMapper;
import ru.fooddelivery.auth.repository.UserRepository;
import ru.fooddelivery.shared.exception.InvalidRequestException;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;

import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserRepository userRepository;
    private final UserRoleRepository roleRepository;
    private final UserMapper userMapper;

    @Transactional
    public UserResponse setRoles(Long userId, RolesRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        Set<UserRole> roles = roleRepository.findByNameIn(request.roles());
        if (roles.size() != request.roles().size()) {
            throw new InvalidRequestException("Unknown role in " + request.roles());
        }
        user.setRoles(roles);
        log.info("Changed roles userId={} roles={}", userId, request.roles());
        return userMapper.toResponse(user);
    }
}
