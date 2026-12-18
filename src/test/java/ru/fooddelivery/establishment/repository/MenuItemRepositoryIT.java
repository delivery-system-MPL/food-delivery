/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.establishment.entity.Establishment;
import ru.fooddelivery.establishment.entity.MenuItem;
import ru.fooddelivery.establishment.spec.MenuItemSpecification;
import ru.fooddelivery.shared.entity.Address;
import ru.fooddelivery.shared.test.BaseJpaTest;

@RequiredArgsConstructor
class MenuItemRepositoryIT extends BaseJpaTest {

    private final TestEntityManager entityManager;
    private final EstablishmentRepository establishmentRepository;
    private final EstablishmentTypeRepository typeRepository;
    private final MenuItemRepository menuItemRepository;
    private final JdbcTemplate jdbcTemplate;

    private final Locale originalLocale = Locale.getDefault();

    @AfterEach
    void restoreLocale() {
        Locale.setDefault(originalLocale);
    }

    private Establishment establishment(String name) {
        Long addressId = jdbcTemplate.queryForObject(
                "INSERT INTO addresses (city, street, house) VALUES (?, 'Main St', '10') RETURNING id",
                Long.class, "Springfield-" + UUID.randomUUID());
        var establishment = new Establishment();
        establishment.setType(typeRepository.findByName("CAFE").orElseThrow());
        establishment.setName(name);
        establishment.setPhone("+1-555-0100");
        establishment.setAddress(entityManager.find(Address.class, addressId));
        return establishmentRepository.saveAndFlush(establishment);
    }

    private MenuItem menuItem(Establishment establishment, String name, String price, boolean available) {
        var menuItem = new MenuItem();
        menuItem.setEstablishment(establishment);
        menuItem.setName(name);
        menuItem.setPrice(new BigDecimal(price));
        menuItem.setAvailable(available);
        return menuItemRepository.saveAndFlush(menuItem);
    }

    private List<String> namesMatching(org.springframework.data.jpa.domain.Specification<MenuItem> spec) {
        Pageable pageable = PageRequest.of(0, 50);
        return menuItemRepository.findAll(spec, pageable).getContent().stream()
                .map(MenuItem::getName)
                .sorted()
                .toList();
    }

    @Test
    void shouldMatchCaseInsensitively_whenNameContains() {
        var establishment = establishment("spec-est-1");
        menuItem(establishment, "Big Burger", "9.99", true);
        menuItem(establishment, "Garden Salad", "5.99", true);

        assertEquals(List.of("Big Burger"), namesMatching(
                MenuItemSpecification.hasEstablishmentId(establishment.getId())
                        .and(MenuItemSpecification.nameContains("BURGER"))));
        assertEquals(List.of("Big Burger"), namesMatching(
                MenuItemSpecification.hasEstablishmentId(establishment.getId())
                        .and(MenuItemSpecification.nameContains("burger"))));
        assertTrue(namesMatching(
                MenuItemSpecification.hasEstablishmentId(establishment.getId())
                        .and(MenuItemSpecification.nameContains("no-such-name"))).isEmpty());
    }

    @Test
    void shouldTreatWildcardsLiterally_whenNameContainsPercentOrUnderscore() {
        var establishment = establishment("spec-est-2");
        menuItem(establishment, "100% Beef", "9.99", true);
        menuItem(establishment, "Pizza_", "8.99", true);
        menuItem(establishment, "Regular Pizza", "7.99", true);

        assertEquals(List.of("100% Beef"), namesMatching(
                MenuItemSpecification.hasEstablishmentId(establishment.getId())
                        .and(MenuItemSpecification.nameContains("%"))));
        assertEquals(List.of("Pizza_"), namesMatching(
                MenuItemSpecification.hasEstablishmentId(establishment.getId())
                        .and(MenuItemSpecification.nameContains("_"))));
    }

    @Test
    void shouldStayCaseInsensitive_whenDefaultLocaleIsTurkish() {
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        var establishment = establishment("spec-est-3");
        menuItem(establishment, "Pizza Margherita", "11.99", true);

        assertEquals(List.of("Pizza Margherita"), namesMatching(
                MenuItemSpecification.hasEstablishmentId(establishment.getId())
                        .and(MenuItemSpecification.nameContains("PIZZA"))));
    }

    @Test
    void shouldFilterByPriceRange_whenMinAndMaxGiven() {
        var establishment = establishment("spec-est-4");
        menuItem(establishment, "Cheap", "5.00", true);
        menuItem(establishment, "Middle", "10.00", true);
        menuItem(establishment, "Pricey", "15.00", true);

        assertEquals(List.of("Middle"), namesMatching(
                MenuItemSpecification.hasEstablishmentId(establishment.getId())
                        .and(MenuItemSpecification.hasMinPrice(new BigDecimal("6.00")))
                        .and(MenuItemSpecification.hasMaxPrice(new BigDecimal("14.00")))));
    }

    @Test
    void shouldExcludeUnavailable_whenIsAvailableApplied() {
        var establishment = establishment("spec-est-5");
        menuItem(establishment, "Available Item", "9.99", true);
        menuItem(establishment, "Hidden Item", "9.99", false);

        assertEquals(List.of("Available Item"), namesMatching(
                MenuItemSpecification.hasEstablishmentId(establishment.getId())
                        .and(MenuItemSpecification.isAvailable())));
    }

    @Test
    void shouldFilterByEstablishment_whenHasEstablishmentIdApplied() {
        var first = establishment("spec-est-6");
        var second = establishment("spec-est-7");
        menuItem(first, "First Item", "9.99", true);
        menuItem(second, "Second Item", "9.99", true);

        assertEquals(List.of("First Item"), namesMatching(MenuItemSpecification.hasEstablishmentId(first.getId())));
        assertEquals(List.of("Second Item"), namesMatching(MenuItemSpecification.hasEstablishmentId(second.getId())));
    }
}