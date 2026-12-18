/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.admin.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fooddelivery.admin.dto.RolesRequest;
import ru.fooddelivery.admin.dto.UserFilterRequest;
import ru.fooddelivery.admin.repository.UserRoleRepository;
import ru.fooddelivery.admin.spec.UserSpecification;
import ru.fooddelivery.auth.dto.UserResponse;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.entity.UserRole;
import ru.fooddelivery.auth.mapper.UserMapper;
import ru.fooddelivery.auth.repository.UserRepository;
import ru.fooddelivery.shared.dto.PageResponse;
import ru.fooddelivery.shared.exception.InvalidRequestException;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;
import ru.fooddelivery.shared.exception.StateConflictException;
import ru.fooddelivery.shared.security.Roles;

import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserRepository userRepository;
    private final UserRoleRepository roleRepository;
    private final UserMapper userMapper;

    public PageResponse<UserResponse> search(UserFilterRequest filter, Pageable pageable) {
        Specification<User> spec = UserSpecification.nameContains(filter.name())
                .and(UserSpecification.emailContains(filter.email()))
                .and(UserSpecification.isEnabled(filter.enabled()))
                .and(UserSpecification.hasRole(filter.role()));

        return PageResponse.from(userRepository.findAll(spec, pageable), userMapper::toResponse);
    }

    @Transactional
    public UserResponse setRoles(Long userId, RolesRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        Set<UserRole> roles = roleRepository.findByNameIn(request.roles());
        if (roles.size() != request.roles().size()) {
            throw new InvalidRequestException("Unknown role in " + request.roles());
        }
        boolean holdsAdmin = user.getRoles().stream().anyMatch(role -> Roles.ADMIN.equals(role.getName()));
        boolean willHoldAdmin = roles.stream().anyMatch(role -> Roles.ADMIN.equals(role.getName()));
        long adminHolders = userRepository.countByRoleName(Roles.ADMIN) - (holdsAdmin ? 1 : 0) + (willHoldAdmin ? 1 : 0);
        if (adminHolders < 1) {
            throw new StateConflictException("Cannot remove the last ADMIN role");
        }
        user.setRoles(roles);
        log.info("Changed roles userId={} roles={}", userId, request.roles());
        return userMapper.toResponse(user);
    }
}
