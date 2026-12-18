/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.controller;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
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
import ru.fooddelivery.order.dto.CreateOrderRequest;
import ru.fooddelivery.order.dto.OrderItemRequest;
import ru.fooddelivery.shared.config.TestcontainersConfig;
import ru.fooddelivery.shared.dto.AddressDto;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
@RequiredArgsConstructor
class OrderCreateAccessIT {

    private static final String PASSWORD = "Password123!";

    private final MockMvc mockMvc;

    private final ObjectMapper objectMapper;

    private final JdbcTemplate jdbcTemplate;

    private record SeededEstablishment(Long establishmentId, Long menuItemId, AddressDto address) {
    }

    private void register(String email) throws Exception {
        mockMvc.perform(post("/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest(email, PASSWORD, "New User"))))
                .andExpect(status().isCreated());
    }

    private MockHttpSession login(String email) throws Exception {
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

    private SeededEstablishment seedEstablishment() {
        var address = new AddressDto("Springfield-" + UUID.randomUUID(), "Main St", "10");
        jdbcTemplate.update("INSERT INTO addresses (city, street, house) VALUES (?, ?, ?)",
                address.city(), address.street(), address.house());
        Long establishmentId = jdbcTemplate.queryForObject("""
                INSERT INTO establishments (type_id, name, description, address, phone, active)
                SELECT t.id, 'Access Gate Burger', 'seeded by IT', a.id, '+1-555-0100', TRUE
                FROM establishment_types t JOIN addresses a ON a.city = ?
                WHERE t.name = 'CAFE'
                RETURNING id
                """, Long.class, address.city());
        Long menuItemId = jdbcTemplate.queryForObject("""
                INSERT INTO menu_items (establishment_id, name, description, price, image_url, available)
                VALUES (?, 'Access Gate Item', 'seeded by IT', 9.99, NULL, TRUE)
                RETURNING id
                """, Long.class, establishmentId);
        return new SeededEstablishment(establishmentId, menuItemId, address);
    }

    @Test
    void shouldReturn403_whenUserWithoutCustomerRoleCreatesOrder() throws Exception {
        var email = "nocustomer." + UUID.randomUUID() + "@example.com";
        register(email);
        jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = (SELECT id FROM users WHERE email = ?)", email);
        var session = login(email);

        var body = objectMapper.writeValueAsString(new CreateOrderRequest(
                1L, new AddressDto("Springfield", "Main St", "1"),
                List.of(new OrderItemRequest(1L, 1))));

        mockMvc.perform(post("/orders")
                .with(csrf())
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isForbidden())
                .andExpect(header().string("Content-Type", startsWith("application/problem+json")))
                .andExpect(jsonPath("$.type").value("urn:food-delivery:access-denied"))
                .andExpect(jsonPath("$.title").value("Access Denied"));
    }

    @Test
    void shouldReturn201_whenRegisteredCustomerCreatesOrder() throws Exception {
        var email = "customer." + UUID.randomUUID() + "@example.com";
        register(email);
        var session = login(email);
        var seeded = seedEstablishment();

        var body = objectMapper.writeValueAsString(new CreateOrderRequest(
                seeded.establishmentId(), seeded.address(),
                List.of(new OrderItemRequest(seeded.menuItemId(), 2))));

        mockMvc.perform(post("/orders")
                .with(csrf())
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.customerId").isNumber())
                .andExpect(jsonPath("$.establishmentId").isNumber())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.totalPrice").value(19.98));
    }
}