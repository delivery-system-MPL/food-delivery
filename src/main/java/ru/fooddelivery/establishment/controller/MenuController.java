/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.establishment.dto.MenuItemFilterRequest;
import ru.fooddelivery.establishment.dto.MenuItemRequest;
import ru.fooddelivery.establishment.dto.MenuItemResponse;
import ru.fooddelivery.establishment.service.MenuService;
import ru.fooddelivery.shared.dto.PageResponse;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class MenuController {

    private final MenuService menuService;

    @GetMapping("/establishments/{establishmentId}/menu")
    public PageResponse<MenuItemResponse> getMenu(
            @PathVariable("establishmentId") Long establishmentId,
            @ModelAttribute MenuItemFilterRequest menuItemFilterRequest,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return menuService.getMenu(establishmentId, menuItemFilterRequest, pageable);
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
