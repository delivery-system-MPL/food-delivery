/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.service;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.admin.repository.UserRoleRepository;
import ru.fooddelivery.auth.dto.RegisterRequest;
import ru.fooddelivery.auth.dto.UserResponse;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.entity.UserRole;
import ru.fooddelivery.auth.exception.UserEmailAlreadyTakenException;
import ru.fooddelivery.auth.mapper.UserMapper;
import ru.fooddelivery.auth.repository.UserRepository;
import ru.fooddelivery.shared.security.Roles;

@Service
@RequiredArgsConstructor
public class UserRegisterService {

    private static final Logger logger = LoggerFactory.getLogger(UserRegisterService.class);

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new UserEmailAlreadyTakenException(email);
        }

        UserRole customerRole = userRoleRepository.findByName(Roles.CUSTOMER)
                .orElseThrow(() -> new IllegalStateException("CUSTOMER role is not seeded"));

        var user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setName(request.name());
        user.addRole(customerRole);

        try {
            return userMapper.toResponse(userRepository.save(user));
        } catch (DataIntegrityViolationException ex) {
            logger.warn("Unexpected data integrity violation registering email {}", email, ex);
            throw new UserEmailAlreadyTakenException(email, ex);
        }
    }
}
