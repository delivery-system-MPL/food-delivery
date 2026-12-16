/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.shared.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class StateConflictException extends ErrorResponseException {

    public StateConflictException(String detail) {
        super(HttpStatus.CONFLICT);
        setType(ProblemTypes.STATE_CONFLICT);
        setTitle("State Conflict");
        setDetail(detail);
    }
}
