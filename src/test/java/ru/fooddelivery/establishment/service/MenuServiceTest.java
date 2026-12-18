/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;

import org.springframework.security.access.AccessDeniedException;

import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.establishment.dto.MenuItemFilterRequest;
import ru.fooddelivery.establishment.dto.MenuItemRequest;
import ru.fooddelivery.establishment.entity.Establishment;
import ru.fooddelivery.establishment.entity.MenuItem;
import ru.fooddelivery.establishment.mapper.EstablishmentMapper;
import ru.fooddelivery.establishment.repository.MenuItemRepository;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class MenuServiceTest {

    @Mock
    private MenuItemRepository menuItemRepository;

    @Mock
    private EstablishmentService establishmentService;

    @Mock
    private EstablishmentAccess access;

    @Mock
    private EstablishmentMapper mapper;

    @InjectMocks
    private MenuService menuService;

    private static MenuItem menuItem(long id, long establishmentId, boolean available) {
        var menuItem = new MenuItem();
        menuItem.setId(id);
        var establishment = new Establishment();
        establishment.setId(establishmentId);
        menuItem.setEstablishment(establishment);
        menuItem.setName("Pizza");
        menuItem.setPrice(new BigDecimal("100.00"));
        menuItem.setAvailable(available);
        return menuItem;
    }

    private static SecurityUser manager() {
        return new SecurityUser(7L, "manager@example.com", "Manager", null, null, List.of());
    }

    private static MenuItemRequest request(Boolean available) {
        return new MenuItemRequest("Pizza", null, new BigDecimal("100.00"), null, available);
    }

    @Test
    void shouldThrowAccessDenied_whenNonManagerCreates() {
        var user = manager();
        doThrow(new AccessDeniedException("Not a manager of this establishment"))
                .when(access).requireManager(user, 10L);

        assertThatThrownBy(() -> menuService.create(10L, request(true), user))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void shouldThrowNotFound_whenUpdateTargetsMissingItem() {
        when(menuItemRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> menuService.update(404L, request(true), manager()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldRestoreMenuItem_whenUpdateWithAvailableTrue() {
        var item = menuItem(1L, 10L, false);
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(item));

        menuService.update(1L, request(true), manager());

        assertThat(item.isAvailable()).isTrue();
    }

    @Test
    void shouldKeepAvailability_whenUpdateWithoutAvailable() {
        var item = menuItem(1L, 10L, false);
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(item));

        menuService.update(1L, request(null), manager());

        assertThat(item.isAvailable()).isFalse();
    }

    @Test
    void shouldRemoveIdempotently_whenAlreadyUnavailable() {
        var item = menuItem(1L, 10L, false);
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(item));

        menuService.remove(1L, manager());

        assertThat(item.isAvailable()).isFalse();
    }

    @Test
    void shouldFilterUnavailable_whenGetMenu() {
        var pageable = PageRequest.of(0, 20);
        var establishment = new Establishment();
        establishment.setId(10L);
        when(establishmentService.findActive(10L)).thenReturn(establishment);
        when(menuItemRepository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of()));

        menuService.getMenu(10L, new MenuItemFilterRequest(null, null, null), pageable);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Specification<MenuItem>> captor = ArgumentCaptor.forClass(Specification.class);
        verify(menuItemRepository).findAll(captor.capture(), eq(pageable));

        @SuppressWarnings("unchecked")
        Root<MenuItem> root = mock(Root.class);
        @SuppressWarnings("unchecked")
        Path<Object> establishmentPath = mock(Path.class);
        when(root.get("establishment")).thenReturn(establishmentPath);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);

        captor.getValue().toPredicate(root, query, cb);

        verify(cb).isTrue(any());
    }
}