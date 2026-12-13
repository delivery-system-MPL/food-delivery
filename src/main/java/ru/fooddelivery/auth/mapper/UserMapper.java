/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.mapper;

import java.util.Collection;
import java.util.List;
import java.util.Set;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import ru.fooddelivery.auth.dto.UserResponse;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.entity.UserRole;

@Mapper
public interface UserMapper {

    @Mapping(target = "userId", source = "id")
    @Mapping(target = "password", source = "passwordHash")
    @Mapping(target = "authorities", source = "roles")
    SecurityUser toSecurity(User user);

    UserResponse toResponse(User user);

    @Mapping(target = "email", source = "username")
    @Mapping(target = "roles", source = "authorities")
    UserResponse toResponse(SecurityUser principal);

    default List<SimpleGrantedAuthority> rolesToAuthorities(Set<UserRole> roles) {
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority(SecurityUser.toAuthority(role.getName())))
                .toList();
    }

    default List<String> rolesToRoleNames(Set<UserRole> roles) {
        return roles.stream().map(role -> role.getName()).toList();
    }

    default List<String> authoritiesToRoleNames(Collection<? extends GrantedAuthority> authorities) {
        return authorities.stream()
                .map(authority -> authority.getAuthority())
                .map(SecurityUser::toRoleName)
                .toList();
    }
}
