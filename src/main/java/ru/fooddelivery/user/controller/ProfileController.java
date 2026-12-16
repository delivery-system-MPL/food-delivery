/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.user.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.fooddelivery.auth.dto.UserResponse;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.user.dto.UpdateProfileRequest;
import ru.fooddelivery.user.service.ProfileService;

@RestController
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    public UserResponse get(@AuthenticationPrincipal SecurityUser user) {
        return profileService.getProfile(user.getId());
    }

    @PutMapping
    public UserResponse update(@AuthenticationPrincipal SecurityUser user,
                               @Valid @RequestBody UpdateProfileRequest request) {
        return profileService.updateProfile(user.getId(), request);
    }
}
