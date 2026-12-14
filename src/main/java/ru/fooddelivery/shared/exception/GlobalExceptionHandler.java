/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.shared.exception;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String DEFAULT_REASON = "Invalid value";

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<Map<String, String>> invalidParams = new ArrayList<>();
        for (var error : ex.getBindingResult().getFieldErrors()) {
            invalidParams.add(invalidParam(error.getField(), error.getDefaultMessage()));
        }
        return validationProblem(ex, headers, status, invalidParams);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<Map<String, String>> invalidParams = new ArrayList<>();
        for (var result : ex.getParameterValidationResults()) {
            String paramName = result.getMethodParameter().getParameterName();
            for (var error : result.getResolvableErrors()) {
                invalidParams.add(
                        invalidParam(paramName != null ? paramName : "unknownParameter", error.getDefaultMessage()));
            }
        }
        return validationProblem(ex, headers, status, invalidParams);
    }

    private static Map<String, String> invalidParam(String name, String message) {
        return Map.of("name", name, "reason", message != null ? message : DEFAULT_REASON);
    }

    private ResponseEntity<Object> validationProblem(
            Throwable ex, HttpHeaders headers, HttpStatusCode status, List<Map<String, String>> invalidParams) {
        var errorResponse = ErrorResponse
                .builder(ex, status, "Validation constraints violated.")
                .type(ProblemTypes.VALIDATION_FAILED)
                .title("Validation Failed")
                .instance(ServletUriComponentsBuilder.fromCurrentRequest().build().toUri())
                .property("invalidParams", invalidParams)
                .headers(h -> h.addAll(headers))
                .build();

        return ResponseEntity.of(errorResponse.getBody()).build();
    }
}