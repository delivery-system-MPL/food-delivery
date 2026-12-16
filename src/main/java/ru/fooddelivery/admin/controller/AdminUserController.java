/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.admin.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.fooddelivery.admin.dto.RolesRequest;
import ru.fooddelivery.admin.service.AdminUserService;
import ru.fooddelivery.auth.dto.UserResponse;

@RestController
@RequestMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    @PutMapping("/{id}/roles")
    public UserResponse setRoles(@PathVariable("id") Long id, @Valid @RequestBody RolesRequest request) {
        return adminUserService.setRoles(id, request);
    }
}
