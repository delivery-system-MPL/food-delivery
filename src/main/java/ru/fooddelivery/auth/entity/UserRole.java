/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.entity;

import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToMany;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import ru.fooddelivery.shared.entity.BaseEntity;

@Setter
@Getter
@Entity(name = "roles")
public class UserRole extends BaseEntity {

    @Column(nullable = false, unique = true)
    private @NotNull String name;

    @ManyToMany(mappedBy = "roles")
    private @NotNull Set<User> users = new HashSet<>();

    public void setUsers(Set<User> users) {
        this.users.clear();
        if (users != null) {
            this.users.addAll(users);
        }
    }
}
