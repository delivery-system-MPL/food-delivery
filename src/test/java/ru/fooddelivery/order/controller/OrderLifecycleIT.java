/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.order.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.establishment.dto.EstablishmentRequest;
import ru.fooddelivery.establishment.dto.MenuItemRequest;
import ru.fooddelivery.order.dto.CreateOrderRequest;
import ru.fooddelivery.order.dto.OrderItemRequest;
import ru.fooddelivery.shared.config.TestcontainersConfig;
import ru.fooddelivery.shared.dto.AddressDto;
import ru.fooddelivery.shared.test.FlowTestSupport;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
@RequiredArgsConstructor
class OrderLifecycleIT {

    private final MockMvc mockMvc;

    private final ObjectMapper objectMapper;

    private final JdbcTemplate jdbcTemplate;

    private FlowTestSupport flow;

    @BeforeEach
    void setUpFlow() {
        flow = new FlowTestSupport(mockMvc, objectMapper, jdbcTemplate);
    }

    private void patchStatus(MockHttpSession session, long orderId, String next) throws Exception {
        mockMvc.perform(patch("/orders/" + orderId + "/status")
                .with(csrf())
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(flow.json(Map.of("status", next))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(next));
    }

    private FlowTestSupport.Actor registerWithRole(String prefix, String roleName) throws Exception {
        String email = flow.email(prefix);
        flow.register(email);
        flow.grantRole(email, roleName);
        return flow.login(email);
    }

    @Test
    void shouldWalkFullLifecycle_whenEveryActorActs() throws Exception {
        var admin = registerWithRole("lifecycle-admin", "ADMIN");
        String managerEmail = flow.email("lifecycle-manager");
        flow.register(managerEmail);

        String establishmentName = "Lifecycle Burger " + UUID.randomUUID();
        var establishmentRequest = new EstablishmentRequest("CAFE", establishmentName, "created via API",
                new AddressDto("Springfield-" + UUID.randomUUID(), "Main St", "12"), "+1-555-0199");
        mockMvc.perform(post("/establishments")
                .with(csrf())
                .session(admin.session())
                .contentType(MediaType.APPLICATION_JSON)
                .content(flow.json(establishmentRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("CAFE"));
        long establishmentId = jdbcTemplate.queryForObject("SELECT id FROM establishments WHERE name = ?",
                Long.class, establishmentName);

        mockMvc.perform(put("/establishments/" + establishmentId + "/admins/" + flow.userId(managerEmail))
                .with(csrf())
                .session(admin.session()))
                .andExpect(status().isNoContent());
        var manager = flow.login(managerEmail);

        String menuItemName = "Lifecycle Item " + UUID.randomUUID();
        mockMvc.perform(post("/establishments/" + establishmentId + "/menu")
                .with(csrf())
                .session(manager.session())
                .contentType(MediaType.APPLICATION_JSON)
                .content(flow.json(new MenuItemRequest(menuItemName, null, new BigDecimal("9.99"), null, null))))
                .andExpect(status().isCreated());
        long menuItemId = jdbcTemplate.queryForObject("SELECT id FROM menu_items WHERE name = ?",
                Long.class, menuItemName);

        var customer = flow.registerAndLogin("lifecycle-customer");
        mockMvc.perform(post("/orders")
                .with(csrf())
                .session(customer.session())
                .contentType(MediaType.APPLICATION_JSON)
                .content(flow.json(new CreateOrderRequest(establishmentId,
                        new AddressDto("Springfield", "Main St", "1"),
                        List.of(new OrderItemRequest(menuItemId, 2))))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalPrice").value(19.98))
                .andExpect(jsonPath("$.status").value("CREATED"));
        long orderId = jdbcTemplate.queryForObject(
                "SELECT id FROM orders WHERE customer_id = ? AND establishment_id = ?",
                Long.class, customer.userId(), establishmentId);

        patchStatus(manager.session(), orderId, "CONFIRMED");
        patchStatus(manager.session(), orderId, "PREPARING");
        patchStatus(manager.session(), orderId, "READY_FOR_PICKUP");

        var courier = registerWithRole("lifecycle-courier", "COURIER");
        mockMvc.perform(post("/courier/orders/" + orderId + "/accept")
                .with(csrf())
                .session(courier.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courierId").value(courier.userId()))
                .andExpect(jsonPath("$.status").value("READY_FOR_PICKUP"));

        patchStatus(courier.session(), orderId, "ON_THE_WAY");
        patchStatus(courier.session(), orderId, "DELIVERED");

        mockMvc.perform(get("/orders/" + orderId + "/history").session(customer.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$[0].status").value("CREATED"))
                .andExpect(jsonPath("$[0].changedBy").value(customer.userId()))
                .andExpect(jsonPath("$[1].status").value("CONFIRMED"))
                .andExpect(jsonPath("$[1].changedBy").value(manager.userId()))
                .andExpect(jsonPath("$[2].status").value("PREPARING"))
                .andExpect(jsonPath("$[3].status").value("READY_FOR_PICKUP"))
                .andExpect(jsonPath("$[4].status").value("ON_THE_WAY"))
                .andExpect(jsonPath("$[4].changedBy").value(courier.userId()))
                .andExpect(jsonPath("$[5].status").value("DELIVERED"));
    }

    @Test
    void shouldCancel_whenCustomerCancelsOwnCreatedOrder() throws Exception {
        var customer = flow.registerAndLogin("cancel-created");
        var seed = flow.seedEstablishment("Cancel Created Burger " + UUID.randomUUID());
        long orderId = flow.seedOrder(customer.userId(), seed, "CREATED", "10.00");

        patchStatus(customer.session(), orderId, "CANCELLED");
    }

    @Test
    void shouldCancel_whenManagerCancelsPreparingOrder() throws Exception {
        var seed = flow.seedEstablishment("Cancel Preparing Burger " + UUID.randomUUID());
        var customer = flow.registerAndLogin("cancel-customer");
        long orderId = flow.seedOrder(customer.userId(), seed, "PREPARING", "10.00");
        var manager = registerWithRole("cancel-manager", "ESTABLISHMENT_ADMIN");
        flow.addEstablishmentAdmin(seed.establishmentId(), manager.userId());

        patchStatus(manager.session(), orderId, "CANCELLED");
    }

    @Test
    void shouldReturn409_whenCancellingDeliveredOrder() throws Exception {
        var customer = flow.registerAndLogin("cancel-delivered");
        var seed = flow.seedEstablishment("Cancel Delivered Burger " + UUID.randomUUID());
        long orderId = flow.seedOrder(customer.userId(), seed, "DELIVERED", "10.00");

        mockMvc.perform(patch("/orders/" + orderId + "/status")
                .with(csrf())
                .session(customer.session())
                .contentType(MediaType.APPLICATION_JSON)
                .content(flow.json(Map.of("status", "CANCELLED"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:food-delivery:state-conflict"));
    }

    @Test
    void shouldReturn409_whenSecondCourierAcceptsSameOrder() throws Exception {
        var seed = flow.seedEstablishment("Double Accept Burger " + UUID.randomUUID());
        var customer = flow.registerAndLogin("accept-customer");
        long orderId = flow.seedOrder(customer.userId(), seed, "READY_FOR_PICKUP", "10.00");
        var first = registerWithRole("accept-first", "COURIER");
        var second = registerWithRole("accept-second", "COURIER");

        mockMvc.perform(post("/courier/orders/" + orderId + "/accept")
                .with(csrf())
                .session(first.session()))
                .andExpect(status().isOk());

        mockMvc.perform(post("/courier/orders/" + orderId + "/accept")
                .with(csrf())
                .session(second.session()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:food-delivery:state-conflict"));
    }

    @Test
    void shouldReturn403_whenStrangerViewsOrder() throws Exception {
        var owner = flow.registerAndLogin("view-owner");
        var stranger = flow.registerAndLogin("view-stranger");
        var seed = flow.seedEstablishment("View Burger " + UUID.randomUUID());
        long orderId = flow.seedOrder(owner.userId(), seed, "CREATED", "10.00");

        mockMvc.perform(get("/orders/" + orderId).session(stranger.session()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.type").value("urn:food-delivery:access-denied"));
    }

    @Test
    void shouldReturn403_whenNonManagerListsEstablishmentOrders() throws Exception {
        var customer = flow.registerAndLogin("list-customer");
        var seed = flow.seedEstablishment("List Burger " + UUID.randomUUID());

        mockMvc.perform(get("/establishments/" + seed.establishmentId() + "/orders").session(customer.session()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.type").value("urn:food-delivery:access-denied"));
    }

    @Test
    void shouldReturn403_whenNonCourierAcceptsOrder() throws Exception {
        var customer = flow.registerAndLogin("accept-gate");
        var seed = flow.seedEstablishment("Accept Gate Burger " + UUID.randomUUID());
        long orderId = flow.seedOrder(customer.userId(), seed, "READY_FOR_PICKUP", "10.00");

        mockMvc.perform(post("/courier/orders/" + orderId + "/accept")
                .with(csrf())
                .session(customer.session()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.type").value("urn:food-delivery:access-denied"));
    }
}