/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.shared.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class PageResponseTest {

    @Test
    void shouldMapAllFields_whenFromPage() {
        var page = new PageImpl<>(List.of("a", "b"), PageRequest.of(1, 10), 25);

        var response = PageResponse.from(page, String::toUpperCase);

        assertThat(response.content()).containsExactly("A", "B");
        assertThat(response.page()).isEqualTo(1);
        assertThat(response.size()).isEqualTo(10);
        assertThat(response.totalElements()).isEqualTo(25);
        assertThat(response.totalPages()).isEqualTo(3);
    }

    @Test
    void shouldMapEmptyContent_whenPageIsEmpty() {
        var page = new PageImpl<>(List.<String>of(), PageRequest.of(0, 20), 0);

        var response = PageResponse.from(page, String::toUpperCase);

        assertThat(response.content()).isEmpty();
        assertThat(response.totalElements()).isZero();
        assertThat(response.totalPages()).isZero();
    }
}