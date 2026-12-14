/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import lombok.RequiredArgsConstructor;
import ru.fooddelivery.shared.config.TestcontainersConfig;

// Must not share a Spring context with tests using the csrf() MockMvc
// post-processor: that post-processor reflectively replaces the shared
// CsrfFilter's tokenRepository with a session-based test repository, after
// which no XSRF-TOKEN cookie is ever issued again. The distinct property
// below forces a fresh context with the pristine CookieCsrfTokenRepository.
@SpringBootTest(properties = "test.context.tag=xsrf-cookie")
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
@RequiredArgsConstructor
class SecurityXsrfCookieIT {

    private final MockMvc mockMvc;

    @Test
    void shouldIssueXsrfTokenCookieOnRootPath() throws Exception {
        var result = mockMvc.perform(get("/auth/me"))
                .andExpect(status().isUnauthorized())
                .andReturn();

        var setCookies = result.getResponse().getHeaders(HttpHeaders.SET_COOKIE);
        var xsrfCookies = setCookies == null
                ? List.<String>of()
                : setCookies.stream()
                        .filter(cookie -> cookie.startsWith("XSRF-TOKEN="))
                        .toList();
        assertEquals(1, xsrfCookies.size(), () -> "XSRF-TOKEN cookie missing from the 401 response: " + setCookies);
        assertTrue(xsrfCookies.getFirst().matches(".*Path=/([^a-z]|$)"),
                () -> "XSRF-TOKEN cookie must be issued with Path=/, got: " + xsrfCookies.getFirst());
    }
}
