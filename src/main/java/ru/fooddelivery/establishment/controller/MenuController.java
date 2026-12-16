/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.establishment.dto.MenuItemRequest;
import ru.fooddelivery.establishment.dto.MenuItemResponse;
import ru.fooddelivery.establishment.service.MenuService;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class MenuController {

    private final MenuService menuService;

    @GetMapping("/establishments/{establishmentId}/menu")
    public List<MenuItemResponse> getMenu(@PathVariable("establishmentId") Long establishmentId) {
        return menuService.getMenu(establishmentId);
    }

    @PostMapping("/establishments/{establishmentId}/menu")
    @ResponseStatus(HttpStatus.CREATED)
    public MenuItemResponse create(@PathVariable("establishmentId") Long establishmentId,
                                   @Valid @RequestBody MenuItemRequest request,
                                   @AuthenticationPrincipal SecurityUser user) {
        return menuService.create(establishmentId, request, user);
    }

    @PutMapping("/menu-items/{id}")
    public MenuItemResponse update(@PathVariable("id") Long id,
                                   @Valid @RequestBody MenuItemRequest request,
                                   @AuthenticationPrincipal SecurityUser user) {
        return menuService.update(id, request, user);
    }

    @DeleteMapping("/menu-items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id, @AuthenticationPrincipal SecurityUser user) {
        menuService.remove(id, user);
    }
}
