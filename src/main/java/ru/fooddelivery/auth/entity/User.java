/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.entity;

import java.util.HashSet;
import java.util.Set;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.NamedAttributeNode;
import jakarta.persistence.NamedEntityGraph;
import jakarta.validation.constraints.Email;
import lombok.Getter;
import lombok.Setter;
import ru.fooddelivery.shared.entity.BaseEntity;

@Setter
@Getter
@Entity(name = "users")
@NamedEntityGraph(name = "roles", attributeNodes = @NamedAttributeNode("roles"))
public class User extends BaseEntity {

    @Email
    @Column(nullable = false, unique = true)
    private @NonNull String email;

    @Column(nullable = false)
    private @NonNull String passwordHash;

    @Column(nullable = false)
    private @NonNull String name;

    private @Nullable String imageUrl;

    @ManyToMany
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private @NonNull Set<UserRole> roles = new HashSet<>();

    public void setRoles(Set<UserRole> roles) {
        this.roles.clear();
        if (roles != null) {
            this.roles.addAll(roles);
        }
    }

    @Column(nullable = false)
    private boolean enabled = true;

    public void addRole(UserRole role) {
        roles.add(role);
    }

    public void removeRole(UserRole role) {
        roles.remove(role);
    }
}
