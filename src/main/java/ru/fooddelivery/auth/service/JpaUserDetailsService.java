/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.service;

import java.util.Locale;

import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.auth.mapper.UserMapper;
import ru.fooddelivery.auth.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class JpaUserDetailsService implements UserDetailsService {

    private final UserMapper userMapper;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public SecurityUser loadUserByUsername(String email) throws UsernameNotFoundException {
        return userRepository
                .findByEmail(email.toLowerCase(Locale.ROOT))
                .map((user) -> userMapper.toSecurity(user))
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }
}
