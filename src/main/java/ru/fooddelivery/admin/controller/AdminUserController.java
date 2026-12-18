/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.admin.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.fooddelivery.admin.dto.RolesRequest;
import ru.fooddelivery.admin.dto.UserFilterRequest;
import ru.fooddelivery.admin.service.AdminUserService;
import ru.fooddelivery.auth.dto.UserResponse;
import ru.fooddelivery.shared.dto.PageResponse;

@RestController
@RequestMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping
    public PageResponse<UserResponse> search(
            @ModelAttribute UserFilterRequest filter,
            @PageableDefault(size = 20, sort = "id") Pageable pageable
    ) {
        return adminUserService.search(filter, pageable);
    }


    @PutMapping("/{id}/roles")
    public UserResponse setRoles(@PathVariable("id") Long id, @Valid @RequestBody RolesRequest request) {
        return adminUserService.setRoles(id, request);
    }



}
