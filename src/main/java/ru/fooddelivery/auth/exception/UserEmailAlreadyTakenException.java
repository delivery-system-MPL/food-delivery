/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.auth.exception;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import ru.fooddelivery.shared.exception.ProblemTypes;

public class UserEmailAlreadyTakenException extends ErrorResponseException {

    public UserEmailAlreadyTakenException(String email) {
        this(email, null);
    }

    public UserEmailAlreadyTakenException(String email, @Nullable Throwable cause) {
        super(HttpStatus.CONFLICT, cause);

        setType(ProblemTypes.EMAIL_TAKEN);
        setDetail("Email \"" + email + "\" is already registered");
        setTitle("Email Already Registered");
        setInstance(ServletUriComponentsBuilder.fromCurrentRequest().build().toUri());
    }
}
