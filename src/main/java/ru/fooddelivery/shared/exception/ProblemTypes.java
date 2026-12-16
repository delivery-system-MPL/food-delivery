/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.shared.exception;

import java.net.URI;

/**
 * Stable RFC 9457 {@code type} URNs used across all error responses. The
 * rendered string values are a cross-service contract — the frontend keys its
 * i18n messages off them.
 */
public final class ProblemTypes {
    public static final URI VALIDATION_FAILED = URI.create("urn:food-delivery:validation-failed");
    public static final URI EMAIL_TAKEN = URI.create("urn:food-delivery:email-taken");
    public static final URI INVALID_CREDENTIALS = URI.create("urn:food-delivery:invalid-credentials");
    public static final URI ACCESS_DENIED = URI.create("urn:food-delivery:access-denied");

    public static final URI NOT_FOUND = URI.create("urn:food-delivery:not-found");
    public static final URI INVALID_REQUEST = URI.create("urn:food-delivery:invalid-request");
    public static final URI STATE_CONFLICT = URI.create("urn:food-delivery:state-conflict");
    public static final URI ABOUT_BLANK = URI.create("about:blank");

    private ProblemTypes() {
    }
}
