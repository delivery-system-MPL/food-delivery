/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.controller;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.auth.dto.RegisterRequest;
import ru.fooddelivery.shared.config.TestcontainersConfig;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
@RequiredArgsConstructor
class OrderPageCapIT {

    private static final String PASSWORD = "Password123!";
    private static final int SEEDED_ORDERS = 105;

    private final MockMvc mockMvc;

    private final ObjectMapper objectMapper;

    private final JdbcTemplate jdbcTemplate;

    private MockHttpSession login(String email) throws Exception {
        mockMvc.perform(post("/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest(email, PASSWORD, "Page Cap User"))))
                .andExpect(status().isCreated());
        var result = mockMvc.perform(post("/auth/login")
                .with(csrf())
                .param("email", email)
                .param("password", PASSWORD))
                .andExpect(status().isOk())
                .andReturn();
        var session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(session);
        return session;
    }

    @Test
    void shouldCapPageSize_whenRequestedSizeExceedsMaximum() throws Exception {
        var email = "pagecap." + UUID.randomUUID() + "@example.com";
        var session = login(email);
        Long userId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);

        Long addressId = jdbcTemplate.queryForObject(
                "INSERT INTO addresses (city, street, house) VALUES (?, 'Main St', '10') RETURNING id",
                Long.class, "Springfield-" + UUID.randomUUID());
        Long establishmentId = jdbcTemplate.queryForObject("""
                INSERT INTO establishments (type_id, name, description, address, phone, active)
                SELECT t.id, 'Page Cap Burger', 'seeded by IT', ?, '+1-555-0100', TRUE
                FROM establishment_types t WHERE t.name = 'CAFE'
                RETURNING id
                """, Long.class, addressId);
        jdbcTemplate.update("""
                INSERT INTO orders (customer_id, establishment_id, address_id, status, total_price)
                SELECT ?, ?, ?, 'CREATED', 1.00 FROM generate_series(1, ?)
                """, userId, establishmentId, addressId, SEEDED_ORDERS);

        mockMvc.perform(get("/orders")
                .param("page", "0")
                .param("size", "100000")
                .session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100))
                .andExpect(jsonPath("$.content.length()").value(100))
                .andExpect(jsonPath("$.totalElements").value(SEEDED_ORDERS));
    }
}