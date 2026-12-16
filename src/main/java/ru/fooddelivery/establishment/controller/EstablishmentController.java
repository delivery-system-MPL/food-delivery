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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.establishment.dto.EstablishmentRequest;
import ru.fooddelivery.establishment.dto.EstablishmentResponse;
import ru.fooddelivery.establishment.service.EstablishmentService;
import ru.fooddelivery.shared.dto.PageResponse;

@RestController
@RequestMapping("/establishments")
@RequiredArgsConstructor
public class EstablishmentController {

    private final EstablishmentService establishmentService;

    @GetMapping
    public PageResponse<EstablishmentResponse> getAll(
            @RequestParam(name = "type", required = false) String type,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return establishmentService.getAll(type, pageable);
    }

    @GetMapping("/{id}")
    public EstablishmentResponse getOne(@PathVariable("id") Long id) {
        return establishmentService.getOne(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public EstablishmentResponse create(@Valid @RequestBody EstablishmentRequest request) {
        return establishmentService.create(request);
    }

    @PutMapping("/{id}")
    public EstablishmentResponse update(@PathVariable("id") Long id,
                                        @Valid @RequestBody EstablishmentRequest request,
                                        @AuthenticationPrincipal SecurityUser user) {
        return establishmentService.update(id, request, user);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable("id") Long id) {
        establishmentService.deactivate(id);
    }

    @PutMapping("/{id}/admins/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void addAdmin(@PathVariable("id") Long id, @PathVariable("userId") Long userId) {
        establishmentService.addAdmin(id, userId);
    }
}
