/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.establishment.dto.MenuItemFilterRequest;
import ru.fooddelivery.establishment.dto.MenuItemRequest;
import ru.fooddelivery.establishment.dto.MenuItemResponse;
import ru.fooddelivery.establishment.entity.MenuItem;
import ru.fooddelivery.establishment.mapper.EstablishmentMapper;
import ru.fooddelivery.establishment.repository.MenuItemRepository;
import ru.fooddelivery.establishment.spec.MenuItemSpecification;
import ru.fooddelivery.shared.dto.PageResponse;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MenuService {

    private final MenuItemRepository menuItemRepository;
    private final EstablishmentService establishmentService;
    private final EstablishmentAccess access;
    private final EstablishmentMapper mapper;

    public PageResponse<MenuItemResponse> getMenu(
            Long establishmentId,
            MenuItemFilterRequest filter,
            Pageable pageable
    ) {
        establishmentService.findActive(establishmentId);

        Specification<MenuItem> spec = MenuItemSpecification.hasEstablishmentId(establishmentId)
                .and(MenuItemSpecification.isAvailable())
                .and(MenuItemSpecification.nameContains(filter.name()))
                .and(MenuItemSpecification.hasMinPrice(filter.minPrice()))
                .and(MenuItemSpecification.hasMaxPrice(filter.maxPrice()));

        return PageResponse.from(menuItemRepository.findAll(spec, pageable), mapper::toMenuItemResponse);
    }

    @Transactional
    public MenuItemResponse create(Long establishmentId, MenuItemRequest request, SecurityUser user) {
        access.requireManager(user, establishmentId);
        MenuItem item = new MenuItem();
        item.setEstablishment(establishmentService.findActive(establishmentId));
        apply(item, request);
        menuItemRepository.save(item);
        log.info("Created menu item id={} establishmentId={}", item.getId(), establishmentId);
        return mapper.toMenuItemResponse(item);
    }

    @Transactional
    public MenuItemResponse update(Long itemId, MenuItemRequest request, SecurityUser user) {
        MenuItem item = findManaged(itemId, user);
        apply(item, request);
        log.info("Updated menu item id={}", itemId);
        return mapper.toMenuItemResponse(item);
    }

    @Transactional
    public void remove(Long itemId, SecurityUser user) {
        findManaged(itemId, user).setAvailable(false);
        log.info("Removed menu item id={}", itemId);
    }

    private MenuItem findManaged(Long itemId, SecurityUser user) {
        MenuItem item = menuItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found: " + itemId));
        access.requireManager(user, item.getEstablishment().getId());
        return item;
    }

    private void apply(MenuItem item, MenuItemRequest request) {
        item.setName(request.name());
        item.setDescription(request.description());
        item.setPrice(request.price());
        item.setImageUrl(request.imageUrl());
        if (request.available() != null) {
            item.setAvailable(request.available());
        }
    }
}
