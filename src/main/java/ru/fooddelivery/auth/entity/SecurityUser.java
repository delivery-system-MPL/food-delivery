/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.entity;

import java.util.Collection;

import org.jspecify.annotations.Nullable;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import lombok.AllArgsConstructor;

@AllArgsConstructor
public class SecurityUser implements UserDetails, CredentialsContainer {

    private static final String ROLE_PREFIX = "ROLE_";

    private final Long userId;
    private final String email;
    private final String name;
    private final @Nullable String imageUrl;
    private @Nullable String password;
    private final Collection<? extends GrantedAuthority> authorities;

    public Long getId() {
        return userId;
    }

    @Override
    public String getUsername() {
        return email;
    }

    public String getName() {
        return name;
    }

    public @Nullable String getImageUrl() {
        return imageUrl;
    }

    @Override
    public @Nullable String getPassword() {
        return password;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public void eraseCredentials() {
        password = null;
    }

    public static String toAuthority(String roleName) {
        return roleName.startsWith(ROLE_PREFIX) ? roleName : ROLE_PREFIX + roleName;
    }

    public static String toRoleName(String authority) {
        return authority.startsWith(ROLE_PREFIX) ? authority.substring(ROLE_PREFIX.length()) : authority;
    }

    public boolean hasRole(String role) {
        String targetAuthority = toAuthority(role);

        return authorities.stream()
                .anyMatch(auth -> targetAuthority.equals(auth.getAuthority()));
    }
}
