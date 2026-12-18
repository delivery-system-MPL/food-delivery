/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.shared.test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import ru.fooddelivery.auth.dto.RegisterRequest;
import tools.jackson.databind.ObjectMapper;

/**
 * Shared helpers for full-flow {@code @SpringBootTest} ITs: register/login via the real
 * security chain, role grants, and SQL seeding of establishments and orders. Instantiate
 * manually in tests (not a Spring bean): {@code new FlowTestSupport(mockMvc, objectMapper, jdbcTemplate)}.
 */
public class FlowTestSupport {

    private static final String PASSWORD = "Password123!";

    private final MockMvc mockMvc;

    private final ObjectMapper objectMapper;

    private final JdbcTemplate jdbcTemplate;

    public record Actor(MockHttpSession session, Long userId, String email) {
    }

    public record EstablishmentSeed(long establishmentId, long menuItemId, long addressId) {
    }

    public FlowTestSupport(MockMvc mockMvc, ObjectMapper objectMapper, JdbcTemplate jdbcTemplate) {
        this.mockMvc = mockMvc;
        this.objectMapper = objectMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    public String email(String prefix) {
        return prefix + "." + UUID.randomUUID() + "@example.com";
    }

    public Long userId(String email) {
        return jdbcTemplate.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
    }

    public void register(String email) throws Exception {
        mockMvc.perform(post("/auth/register")
                .with(csrf())
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest(email, PASSWORD, "Flow User"))))
                .andExpect(status().isCreated());
    }

    public Actor login(String email) throws Exception {
        var result = mockMvc.perform(post("/auth/login")
                .with(csrf())
                .param("email", email)
                .param("password", PASSWORD))
                .andExpect(status().isOk())
                .andReturn();
        var session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(session);
        return new Actor(session, userId(email), email);
    }

    public Actor registerAndLogin(String prefix) throws Exception {
        String email = email(prefix);
        register(email);
        return login(email);
    }

    public void grantRole(String email, String roleName) {
        jdbcTemplate.update("""
                INSERT INTO user_roles (user_id, role_id)
                SELECT u.id, r.id FROM users u JOIN roles r ON r.name = ?
                WHERE u.email = ? ON CONFLICT DO NOTHING
                """, roleName, email);
    }

    public EstablishmentSeed seedEstablishment(String name) {
        String city = "Springfield-" + UUID.randomUUID();
        Long addressId = jdbcTemplate.queryForObject(
                "INSERT INTO addresses (city, street, house) VALUES (?, 'Main St', '10') RETURNING id",
                Long.class, city);
        Long establishmentId = jdbcTemplate.queryForObject("""
                INSERT INTO establishments (type_id, name, description, address, phone, active)
                SELECT t.id, ?, 'seeded by IT', ?, '+1-555-0100', TRUE
                FROM establishment_types t WHERE t.name = 'CAFE'
                RETURNING id
                """, Long.class, name, addressId);
        Long menuItemId = jdbcTemplate.queryForObject("""
                INSERT INTO menu_items (establishment_id, name, description, price, image_url, available)
                VALUES (?, 'Flow Item', 'seeded by IT', 9.99, NULL, TRUE)
                RETURNING id
                """, Long.class, establishmentId);
        return new EstablishmentSeed(establishmentId, menuItemId, addressId);
    }

    public long seedOrder(long customerId, EstablishmentSeed seed, String status, String total) {
        Long id = jdbcTemplate.queryForObject("""
                INSERT INTO orders (customer_id, establishment_id, address_id, status, total_price)
                VALUES (?, ?, ?, ?, ?) RETURNING id
                """, Long.class, customerId, seed.establishmentId(), seed.addressId(), status, new BigDecimal(total));
        return id;
    }

    public void addEstablishmentAdmin(long establishmentId, long userId) {
        jdbcTemplate.update("""
                INSERT INTO establishment_admins (establishment_id, user_id)
                VALUES (?, ?) ON CONFLICT DO NOTHING
                """, establishmentId, userId);
    }

    public String json(Object value) {
        return objectMapper.writeValueAsString(value);
    }
}