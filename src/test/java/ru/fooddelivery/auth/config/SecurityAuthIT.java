/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.config;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Locale;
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
class SecurityAuthIT {

    private static final String PASSWORD = "Password123!";

    private final MockMvc mockMvc;

    private final ObjectMapper objectMapper;

    private final JdbcTemplate jdbcTemplate;

    private void register(String email) throws Exception {
        mockMvc.perform(post("/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest(email, PASSWORD, "New User"))))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldReturn401_whenAccessingProtectedEndpointAnonymously() throws Exception {
        mockMvc.perform(get("/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(""));
    }

    @Test
    void shouldReturn201AndNormalizeEmail_whenRegistering() throws Exception {
        var email = "New." + UUID.randomUUID() + "@Example.com";

        mockMvc.perform(post("/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest(email, PASSWORD, "New User"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value(email.toLowerCase(Locale.ROOT)));
    }

    @Test
    void shouldReturn409_whenRegisteringDuplicateEmail() throws Exception {
        var email = "dup." + UUID.randomUUID() + "@example.com";
        var body = objectMapper.writeValueAsString(new RegisterRequest(email, PASSWORD, "New User"));

        mockMvc.perform(post("/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:food-delivery:email-taken"))
                .andExpect(jsonPath("$.title").value("Email Already Registered"));
    }

    @Test
    void shouldReturn401_whenLoggingInWithWrongPassword() throws Exception {
        var email = "badpw." + UUID.randomUUID() + "@example.com";
        register(email);

        mockMvc.perform(post("/auth/login")
                .with(csrf())
                .param("email", email)
                .param("password", "WrongPassword99"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Content-Type", startsWith("application/problem+json")))
                .andExpect(jsonPath("$.type").value("urn:food-delivery:invalid-credentials"))
                .andExpect(jsonPath("$.title").value("Invalid Credentials"))
                .andExpect(jsonPath("$.detail").value("Invalid credentials"));
    }

    @Test
    void shouldAuthorizeSession_whenLoggingInWithValidCredentials() throws Exception {
        jdbcTemplate.update("INSERT INTO roles (name) VALUES ('CUSTOMER') ON CONFLICT (name) DO NOTHING");
        var email = "login." + UUID.randomUUID() + "@example.com";
        register(email);
        jdbcTemplate.update("""
                INSERT INTO user_roles (user_id, role_id)
                SELECT u.id, r.id FROM users u CROSS JOIN roles r
                WHERE u.email = ? AND r.name = 'CUSTOMER'
                """, email);

        var loginResult = mockMvc.perform(post("/auth/login")
                .with(csrf())
                .param("email", email)
                .param("password", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.name").value("New User"))
                .andExpect(jsonPath("$.roles[0]").value("CUSTOMER"))
                .andReturn();

        var session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertNotNull(session);

        // /auth/me is intentionally unmapped: 404 here (anonymous gets 401) proves the
        // session authenticated. Update this assertion when a real /auth/me endpoint lands.
        mockMvc.perform(get("/auth/me").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn204_whenLoggingOut() throws Exception {
        var email = "logout." + UUID.randomUUID() + "@example.com";
        register(email);

        var loginResult = mockMvc.perform(post("/auth/login")
                .with(csrf())
                .param("email", email)
                .param("password", PASSWORD))
                .andExpect(status().isOk())
                .andReturn();

        var session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertNotNull(session);

        mockMvc.perform(post("/auth/logout")
                .with(csrf())
                .session(session))
                .andExpect(status().isNoContent());
    }
}
