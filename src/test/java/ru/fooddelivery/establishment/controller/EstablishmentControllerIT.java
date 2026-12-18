/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.controller;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.auth.config.SecurityFilterChainConfig;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.auth.mapper.UserMapperImpl;
import ru.fooddelivery.establishment.dto.EstablishmentRequest;
import ru.fooddelivery.establishment.dto.EstablishmentResponse;
import ru.fooddelivery.establishment.service.EstablishmentService;
import ru.fooddelivery.shared.dto.AddressDto;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(EstablishmentController.class)
@Import({SecurityFilterChainConfig.class, UserMapperImpl.class})
@RequiredArgsConstructor
class EstablishmentControllerIT {

    @MockitoBean
    private final EstablishmentService establishmentService;

    private final MockMvc mockMvc;

    private final ObjectMapper objectMapper;

    private static SecurityUser admin() {
        return new SecurityUser(1L, "admin@example.com", "Admin", null, null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    @Test
    void shouldReturn401_whenAnonymousListsEstablishments() throws Exception {
        mockMvc.perform(get("/establishments"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturn201_whenAdminCreatesEstablishment() throws Exception {
        var request = new EstablishmentRequest("CAFE", "Burger House", "desc",
                new AddressDto("Springfield", "Main St", "1"), "+1-555-0100");
        var expected = new EstablishmentResponse(1L, "CAFE", "Burger House", "desc", request.address(),
                "+1-555-0100");
        when(establishmentService.create(any(EstablishmentRequest.class))).thenReturn(expected);

        mockMvc.perform(post("/establishments")
                .with(csrf())
                .with(user(admin()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().json(objectMapper.writeValueAsString(expected), JsonCompareMode.STRICT));
    }

    @Test
    void shouldReturn400Validation_whenRequiredFieldsAreBlank() throws Exception {
        var request = new EstablishmentRequest("", "", null,
                new AddressDto("", "", ""), "");

        mockMvc.perform(post("/establishments")
                .with(csrf())
                .with(user(admin()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", startsWith("application/problem+json")))
                .andExpect(jsonPath("$.type").value("urn:food-delivery:validation-failed"))
                .andExpect(jsonPath("$.title").value("Validation Failed"))
                .andExpect(jsonPath("$.invalidParams").isArray());
    }

    @Test
    void shouldReturn404_whenEstablishmentIsMissing() throws Exception {
        when(establishmentService.getOne(404L)).thenAnswer(invocation -> {
            throw new ResourceNotFoundException("Establishment not found: 404");
        });

        mockMvc.perform(get("/establishments/404").with(user(admin())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("urn:food-delivery:not-found"));
    }
}